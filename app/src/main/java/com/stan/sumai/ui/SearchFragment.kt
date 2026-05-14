package com.stan.sumai.ui

import android.content.Context
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.InputMethodManager
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.navigation.fragment.findNavController
import androidx.recyclerview.widget.LinearLayoutManager
import com.stan.sumai.R
import com.stan.sumai.data.NoteEntity
import com.stan.sumai.databinding.FragmentSearchBinding
import com.stan.sumai.viewmodel.NoteViewModel


class SearchFragment : Fragment() {

    private var _binding: FragmentSearchBinding? = null
    private val binding get() = _binding!!

    private val viewModel: NoteViewModel by viewModels()
    private lateinit var adapter: NoteAdapter

    private var allNotes: List<NoteEntity> = emptyList()

    private var currentQuery: String = ""

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentSearchBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        setupRecyclerView()
        setupSearchInput()
        setupTopBarActions()
        observeNotes()

        // Auto-focus + abrir teclado al entrar
        binding.etSearch.requestFocus()
        showKeyboard()
    }

    private fun setupRecyclerView() {
        adapter = NoteAdapter { note ->
            hideKeyboard()
            val bundle = Bundle().apply { putLong("noteId", note.id) }
            findNavController().navigate(R.id.action_search_to_detail, bundle)
        }
        binding.recyclerResults.apply {
            layoutManager = LinearLayoutManager(requireContext())
            adapter = this@SearchFragment.adapter
        }
    }

    private fun setupSearchInput() {
        binding.etSearch.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun afterTextChanged(s: Editable?) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                currentQuery = s?.toString()?.trim().orEmpty()
                binding.ibClear.visibility = if (currentQuery.isEmpty()) View.GONE else View.VISIBLE
                applyFilter()
            }
        })

        binding.etSearch.setOnEditorActionListener { _, actionId, _ ->
            if (actionId == EditorInfo.IME_ACTION_SEARCH) {
                hideKeyboard()
                true
            } else false
        }
    }

    private fun setupTopBarActions() {
        binding.ibBack.setOnClickListener {
            hideKeyboard()
            findNavController().popBackStack()
        }
        binding.ibClear.setOnClickListener {
            binding.etSearch.text.clear()
            binding.etSearch.requestFocus()
            showKeyboard()
        }
    }

    // ── Observer de la fuente de datos ───────────────────────────────────────
    private fun observeNotes() {
        viewModel.allNotes.observe(viewLifecycleOwner) { notes ->
            allNotes = notes ?: emptyList()
            applyFilter() // re-filtrar cuando llegan cambios desde Room
        }
    }

    // ── Lógica de filtrado y render de estados ───────────────────────────────
    private fun applyFilter() {
        if (currentQuery.isEmpty()) {
            renderInitialState()
            return
        }

        val results = allNotes.filter { note ->
            note.title.contains(currentQuery, ignoreCase = true) ||
            note.content.contains(currentQuery, ignoreCase = true)
        }

        if (results.isEmpty()) {
            renderEmptyState()
        } else {
            renderResults(results)
        }
    }

    private fun renderInitialState() {
        binding.stateInitial.visibility    = View.VISIBLE
        binding.stateEmpty.visibility      = View.GONE
        binding.recyclerResults.visibility = View.GONE
        binding.tvResultCount.visibility   = View.GONE
    }

    private fun renderEmptyState() {
        binding.stateInitial.visibility    = View.GONE
        binding.stateEmpty.visibility      = View.VISIBLE
        binding.recyclerResults.visibility = View.GONE
        binding.tvResultCount.visibility   = View.GONE
        binding.tvEmptySubtitle.text = getString(R.string.search_empty_subtitle, currentQuery)
    }

    private fun renderResults(results: List<NoteEntity>) {
        binding.stateInitial.visibility    = View.GONE
        binding.stateEmpty.visibility      = View.GONE
        binding.recyclerResults.visibility = View.VISIBLE
        binding.tvResultCount.visibility   = View.VISIBLE
        binding.tvResultCount.text = resources.getQuantityString(
            R.plurals.search_result_count, results.size, results.size
        )
        adapter.submitList(results)
    }

    private fun showKeyboard() {
        val imm = requireContext()
            .getSystemService(Context.INPUT_METHOD_SERVICE) as InputMethodManager
        imm.showSoftInput(binding.etSearch, InputMethodManager.SHOW_IMPLICIT)
    }

    private fun hideKeyboard() {
        val imm = requireContext()
            .getSystemService(Context.INPUT_METHOD_SERVICE) as InputMethodManager
        imm.hideSoftInputFromWindow(binding.root.windowToken, 0)
    }

    override fun onDestroyView() {
        hideKeyboard()
        super.onDestroyView()
        _binding = null
    }
}
