package com.muteeb.Listen

import Network.RetrofitClient
import android.os.Bundle
import android.transition.TransitionManager
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.widget.SearchView
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import com.muteeb.Listen.databinding.ActivityOnlineMusicBinding
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch


class OnlineMusicActivity : AppCompatActivity() {

    private lateinit var binding: ActivityOnlineMusicBinding
    private lateinit var adapter: OnlineMusicAdapter
    private var searchJob: Job? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        binding = ActivityOnlineMusicBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setupRecyclerView()
        setupSearchView()
        
        binding.backBtnOnline.setOnClickListener {
            finish()
        }

        loadOnlineSongs()
    }

    private fun setupRecyclerView() {
        adapter = OnlineMusicAdapter(arrayListOf())

        binding.onlineMusicRV.layoutManager = LinearLayoutManager(this)
        binding.onlineMusicRV.adapter = adapter
    }

    private fun setupSearchView() {
        binding.searchViewOnline.setOnSearchClickListener {
            TransitionManager.beginDelayedTransition(binding.root as ViewGroup)
            binding.onlineTitle.visibility = View.GONE
            binding.onlineBadge.visibility = View.GONE
        }

        binding.searchViewOnline.setOnCloseListener {
            TransitionManager.beginDelayedTransition(binding.root as ViewGroup)
            binding.onlineTitle.visibility = View.VISIBLE
            binding.onlineBadge.visibility = View.VISIBLE
            false
        }

        binding.searchViewOnline.setOnQueryTextListener(object : SearchView.OnQueryTextListener {
            override fun onQueryTextSubmit(query: String?): Boolean {
                if (!query.isNullOrEmpty()) {
                    loadOnlineSongs(query)
                }
                return true
            }

            override fun onQueryTextChange(newText: String?): Boolean {
                searchJob?.cancel()
                searchJob = lifecycleScope.launch {
                    delay(600) // Debounce for 600ms
                    if (!newText.isNullOrEmpty()) {
                        loadOnlineSongs(newText)
                    } else if (newText == "") {
                        loadOnlineSongs() // Reload top tracks if search is cleared
                    }
                }
                return true
            }
        })
    }

    private fun loadOnlineSongs(query: String? = null) {
        binding.progressBar.visibility = View.VISIBLE

        lifecycleScope.launch {
            try {
                // We use both namesearch and search for maximum flexibility
                // and order by relevance so the best matches come first
                val response = RetrofitClient.api.getTracks(
                    clientId = "1fbc4eed",
                    nameSearch = query, 
                    search = query,
                    order = "relevance"
                )

                binding.progressBar.visibility = View.GONE

                if (response.results.isEmpty()) {
                    Toast.makeText(
                        this@OnlineMusicActivity,
                        "No songs found for \"$query\"",
                        Toast.LENGTH_SHORT
                    ).show()
                } else {
                    // Client-side filtering to ensure results actually match the query
                    // This handles the "random results" issue
                    val filteredResults = if (query.isNullOrBlank()) {
                        response.results
                    } else {
                        val lowerQuery = query.lowercase().trim()
                        response.results.filter { 
                            it.name.lowercase().contains(lowerQuery) || 
                            it.artist_name.lowercase().contains(lowerQuery)
                        }
                    }
                    
                    if (filteredResults.isEmpty() && !query.isNullOrBlank()) {
                         // Fallback to raw results if filtering is too strict, 
                         // but usually API results are good enough
                         adapter.setSongs(response.results)
                    } else {
                         adapter.setSongs(filteredResults)
                    }
                }

            } catch (e: Exception) {
                binding.progressBar.visibility = View.GONE

                Toast.makeText(
                    this@OnlineMusicActivity,
                    "Error loading music",
                    Toast.LENGTH_LONG
                ).show()
            }
        }
    }
}
