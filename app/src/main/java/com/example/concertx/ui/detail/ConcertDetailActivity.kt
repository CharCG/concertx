package com.example.concertx.ui.detail

import android.os.Bundle
import android.view.MotionEvent
import androidx.appcompat.app.AppCompatActivity
import androidx.core.widget.doAfterTextChanged
import com.example.concertx.R
import com.example.concertx.data.db.DatabaseHelper
import com.example.concertx.data.model.Concert
import com.example.concertx.databinding.ActivityConcertDetailBinding
import com.example.concertx.utils.SessionManager
import com.example.concertx.utils.applyBottomBarInsets
import com.example.concertx.utils.applyTopBarInsets
import com.example.concertx.utils.loadPoster
import com.example.concertx.utils.toast
import com.google.android.gms.maps.CameraUpdateFactory
import com.google.android.gms.maps.GoogleMap
import com.google.android.gms.maps.OnMapReadyCallback
import com.google.android.gms.maps.SupportMapFragment
import com.google.android.gms.maps.model.LatLng
import com.google.android.gms.maps.model.MarkerOptions
import java.text.NumberFormat
import java.util.Locale

class ConcertDetailActivity : AppCompatActivity(), OnMapReadyCallback {

    companion object {
        const val EXTRA_CONCERT_ID = "extra_concert_id"

        private val currencyFormatter = NumberFormat.getCurrencyInstance(Locale.forLanguageTag("id-ID")).apply {
            maximumFractionDigits = 0
        }
    }

    private lateinit var binding: ActivityConcertDetailBinding
    private lateinit var dbHelper: DatabaseHelper
    private lateinit var sessionManager: SessionManager

    private var concertId: Int = -1
    private var currentConcert: Concert? = null
    private var googleMap: GoogleMap? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityConcertDetailBinding.inflate(layoutInflater)
        setContentView(binding.root)

        binding.toolbar.applyTopBarInsets()
        binding.nestedScrollView.applyBottomBarInsets()

        dbHelper = DatabaseHelper(this)
        sessionManager = SessionManager(this)
        concertId = intent.getIntExtra(EXTRA_CONCERT_ID, -1)

        binding.toolbar.setNavigationOnClickListener { finish() }

        val mapFragment = supportFragmentManager.findFragmentById(R.id.mapFragment) as? SupportMapFragment
        mapFragment?.getMapAsync(this)

        binding.mapTouchOverlay.setOnTouchListener { view, event ->
            when (event.actionMasked) {
                MotionEvent.ACTION_DOWN, MotionEvent.ACTION_MOVE -> {
                    binding.nestedScrollView.requestDisallowInterceptTouchEvent(true)
                }
                MotionEvent.ACTION_UP -> {
                    binding.nestedScrollView.requestDisallowInterceptTouchEvent(false)
                    view.performClick()
                }
                MotionEvent.ACTION_CANCEL -> {
                    binding.nestedScrollView.requestDisallowInterceptTouchEvent(false)
                }
            }
            false
        }

        loadConcertData()

        binding.etQuantity.doAfterTextChanged { s ->
            val qty = s?.toString()?.trim()?.toIntOrNull()
            binding.btnBuy.isEnabled = qty != null && qty > 0
        }

        binding.btnBuy.setOnClickListener { handleBuyTicket() }
    }

    private fun loadConcertData() {
        val concert = dbHelper.getConcertById(concertId)
        if (concert == null) {
            toast("Concert not found")
            finish()
            return
        }
        currentConcert = concert

        with(binding) {
            tvTitle.text = concert.title
            tvArtist.text = concert.artist
            tvVenueCity.text = "${concert.venue}, ${concert.city}"
            tvDate.text = concert.date
            tvPrice.text = currencyFormatter.format(concert.price)
            tvStock.text = if (concert.stock > 0) "Available Stock: ${concert.stock}" else "Out of Stock"
            tvDescription.text = concert.description
            ivPoster.loadPoster(concert.image)
        }

        updateMapMarker()
    }

    private fun handleBuyTicket() {
        val concert = currentConcert ?: return
        val rawQty = binding.etQuantity.text?.toString()?.trim().orEmpty()

        if (rawQty.isEmpty()) {
            toast("Quantity must be filled")
            return
        }

        val quantity = rawQty.toIntOrNull()
        if (quantity == null || quantity <= 0) {
            toast("Quantity must be a number greater than 0")
            return
        }

        if (quantity > concert.stock) {
            toast("Quantity exceeds available stock (${concert.stock})")
            return
        }

        val userId = sessionManager.getLoggedInUserId()
        if (dbHelper.buyTicket(userId, concert.concertId, quantity)) {
            toast("Ticket purchased successfully!")
            binding.etQuantity.text?.clear()
            loadConcertData()
        } else {
            toast("Failed to purchase ticket")
        }
    }

    override fun onMapReady(map: GoogleMap) {
        googleMap = map
        updateMapMarker()
    }

    private fun updateMapMarker() {
        val map = googleMap ?: return
        val concert = currentConcert ?: return

        val venueLatLng = LatLng(concert.latitude, concert.longitude)
        map.clear()
        map.addMarker(
            MarkerOptions()
                .position(venueLatLng)
                .title(concert.venue)
        )
        map.moveCamera(CameraUpdateFactory.newLatLngZoom(venueLatLng, 15f))
    }
}