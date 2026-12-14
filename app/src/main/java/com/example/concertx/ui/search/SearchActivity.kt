package com.example.concertx.ui.search

import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.isVisible
import androidx.core.widget.doAfterTextChanged
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.concertx.data.db.DatabaseHelper
import com.example.concertx.databinding.ActivitySearchBinding
import com.example.concertx.ui.adapter.ConcertAdapter
import com.example.concertx.utils.applyBottomBarInsets
import com.example.concertx.utils.applyTopBarInsets
import com.example.concertx.utils.openConcertDetail

class SearchActivity : AppCompatActivity() {

    private lateinit var binding: ActivitySearchBinding
    private lateinit var dbHelper: DatabaseHelper
    private lateinit var adapter: ConcertAdapter

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivitySearchBinding.inflate(layoutInflater)
        setContentView(binding.root)

        binding.toolbar.applyTopBarInsets()
        binding.rvSearchResults.applyBottomBarInsets()

        dbHelper = DatabaseHelper(this)

        binding.toolbar.setNavigationOnClickListener { finish() }

        adapter = ConcertAdapter(emptyList()) { concert ->
            openConcertDetail(concert.concertId)
        }

        binding.rvSearchResults.layoutManager = LinearLayoutManager(this)
        binding.rvSearchResults.adapter = adapter

        filterConcerts("")
        binding.etSearch.requestFocus()

        binding.etSearch.doAfterTextChanged { s ->
            filterConcerts(s?.toString().orEmpty())
        }
    }

    private fun filterConcerts(rawKeyword: String) {
        val keyword = rawKeyword.trim()
        val results = if (keyword.isEmpty()) {
            dbHelper.getAllConcerts()
        } else {
            dbHelper.searchConcerts(keyword)
        }

        binding.rvSearchResults.isVisible = results.isNotEmpty()
        binding.tvEmptyState.isVisible = results.isEmpty()
        adapter.updateData(results)
    }
}