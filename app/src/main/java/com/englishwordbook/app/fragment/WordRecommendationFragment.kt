package com.englishwordbook.app.fragment

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ProgressBar
import android.widget.TextView
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.englishwordbook.app.R
import com.englishwordbook.app.adapter.WordAdapter
import com.englishwordbook.app.viewmodel.WordViewModel
import com.englishwordbook.app.viewmodel.WordViewModelFactory
class WordRecommendationFragment : Fragment() {

    private lateinit var recyclerView: RecyclerView
    private lateinit var progressBar: ProgressBar
    private lateinit var errorText: TextView
    private lateinit var adapter: WordAdapter
    private val viewModel: WordViewModel by viewModels(
        ownerProducer = { requireActivity() },
        factoryProducer = { 
            WordViewModelFactory(requireActivity().application) 
        }
    )

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        return inflater.inflate(R.layout.fragment_word_recommendation, container, false)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        recyclerView = view.findViewById(R.id.recycler_view_words)
        progressBar = view.findViewById(R.id.progress_bar)
        errorText = view.findViewById(R.id.text_error)

        adapter = WordAdapter(emptyList()) { word ->
            viewModel.saveMemorizedWord(word)
        }

        recyclerView.layoutManager = LinearLayoutManager(requireContext())
        recyclerView.adapter = adapter

        viewModel.recommendedWords.observe(viewLifecycleOwner) { words ->
            adapter = WordAdapter(words) { word ->
                viewModel.saveMemorizedWord(word)
            }
            recyclerView.adapter = adapter
            if (words.isNotEmpty()) {
                progressBar.visibility = View.GONE
                errorText.visibility = View.GONE
                recyclerView.visibility = View.VISIBLE
            }
        }

        viewModel.isLoading.observe(viewLifecycleOwner) { isLoading ->
            progressBar.visibility = if (isLoading) View.VISIBLE else View.GONE
            if (isLoading) {
                recyclerView.visibility = View.GONE
                errorText.visibility = View.GONE
            }
        }

        viewModel.error.observe(viewLifecycleOwner) { error ->
            if (error != null) {
                errorText.text = error
                errorText.visibility = View.VISIBLE
                progressBar.visibility = View.GONE
                recyclerView.visibility = View.GONE
            } else {
                errorText.visibility = View.GONE
            }
        }

        if (viewModel.recommendedWords.value == null || viewModel.recommendedWords.value?.isEmpty() == true) {
            viewModel.loadRecommendedWords()
        }
    }
}

