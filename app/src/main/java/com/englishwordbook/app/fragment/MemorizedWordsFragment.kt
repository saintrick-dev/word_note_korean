package com.englishwordbook.app.fragment

import android.app.AlertDialog
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.englishwordbook.app.R
import com.englishwordbook.app.adapter.MemorizedWordAdapter
import com.englishwordbook.app.database.MemorizedWordEntity
import com.englishwordbook.app.viewmodel.WordViewModel
import com.englishwordbook.app.viewmodel.WordViewModelFactory
import com.google.android.material.button.MaterialButton
import kotlinx.coroutines.launch

class MemorizedWordsFragment : Fragment() {

    private lateinit var recyclerView: RecyclerView
    private lateinit var sortAlphabeticalButton: MaterialButton
    private lateinit var sortDateButton: MaterialButton
    private lateinit var emptyText: TextView
    private lateinit var adapter: MemorizedWordAdapter
    private val viewModel: WordViewModel by viewModels(
        ownerProducer = { requireActivity() },
        factoryProducer = { 
            WordViewModelFactory(requireActivity().application) 
        }
    )

    private var isAlphabeticalSort = true

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        return inflater.inflate(R.layout.fragment_memorized_words, container, false)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        recyclerView = view.findViewById(R.id.recycler_view_memorized)
        sortAlphabeticalButton = view.findViewById(R.id.button_sort_alphabetical)
        sortDateButton = view.findViewById(R.id.button_sort_date)
        emptyText = view.findViewById(R.id.text_empty)

        recyclerView.layoutManager = LinearLayoutManager(requireContext())

        sortAlphabeticalButton.setOnClickListener {
            isAlphabeticalSort = true
            updateSortButtons()
            observeWords()
        }

        sortDateButton.setOnClickListener {
            isAlphabeticalSort = false
            updateSortButtons()
            observeWords()
        }

        updateSortButtons()
        observeWords()
    }

    private fun updateSortButtons() {
        sortAlphabeticalButton.isSelected = isAlphabeticalSort
        sortDateButton.isSelected = !isAlphabeticalSort
    }

    private fun observeWords() {
        viewLifecycleOwner.lifecycleScope.launch {
            if (isAlphabeticalSort) {
                viewModel.memorizedWordsAlphabetically.collect { words ->
                    updateRecyclerView(words)
                }
            } else {
                viewModel.memorizedWordsByDate.collect { words ->
                    updateRecyclerView(words)
                }
            }
        }
    }

    private fun updateRecyclerView(words: List<MemorizedWordEntity>) {
        if (words.isEmpty()) {
            recyclerView.visibility = View.GONE
            emptyText.visibility = View.VISIBLE
        } else {
            recyclerView.visibility = View.VISIBLE
            emptyText.visibility = View.GONE
            adapter = MemorizedWordAdapter(words)
            recyclerView.adapter = adapter
        }
    }

}

