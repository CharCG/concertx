package com.example.concertx.ui.main

import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.view.isVisible
import androidx.fragment.app.Fragment
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.concertx.data.db.DatabaseHelper
import com.example.concertx.data.network.ConcertApiHelper
import com.example.concertx.databinding.FragmentHomeBinding
import com.example.concertx.ui.adapter.ConcertAdapter
import com.example.concertx.ui.search.SearchActivity
import com.example.concertx.utils.applyTopBarInsets
import com.example.concertx.utils.openConcertDetail
import com.example.concertx.utils.toast

class HomeFragment : Fragment() {

    private var _binding: FragmentHomeBinding? = null
    private val binding get() = _binding!!

    private lateinit var dbHelper: DatabaseHelper
    private lateinit var apiHelper: ConcertApiHelper
    private lateinit var adapter: ConcertAdapter

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentHomeBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        binding.toolbar.applyTopBarInsets()

        dbHelper = DatabaseHelper(requireContext())
        apiHelper = ConcertApiHelper(requireContext())

        adapter = ConcertAdapter(emptyList()) { concert ->
            requireContext().openConcertDetail(concert.concertId)
        }

        binding.rvConcerts.layoutManager = LinearLayoutManager(requireContext())
        binding.rvConcerts.adapter = adapter

        binding.ivSearch.setOnClickListener {
            startActivity(Intent(requireContext(), SearchActivity::class.java))
        }
        binding.btnRetry.setOnClickListener { loadConcerts() }

        loadConcerts()
    }

    private fun loadConcerts() {
        val cached = dbHelper.getAllConcerts()
        if (cached.isNotEmpty()) {
            adapter.updateData(cached)
            return
        }

        binding.btnRetry.isVisible = false
        binding.progressBar.isVisible = true
        apiHelper.fetchAndCacheConcerts(
            dbHelper = dbHelper,
            onSuccess = { concerts ->
                _binding?.let {
                    it.progressBar.isVisible = false
                    adapter.updateData(concerts)
                }
            },
            onError = { errorMsg ->
                _binding?.let {
                    it.progressBar.isVisible = false
                    it.btnRetry.isVisible = true
                    requireContext().toast(errorMsg)
                }
            }
        )
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}