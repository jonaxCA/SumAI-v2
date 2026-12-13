package com.stan.sumai.ui

import android.app.Activity
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.navigation.fragment.findNavController
import androidx.recyclerview.widget.LinearLayoutManager
import com.google.android.material.snackbar.Snackbar
import com.google.mlkit.vision.documentscanner.GmsDocumentScannerOptions
import com.google.mlkit.vision.documentscanner.GmsDocumentScanning
import com.google.mlkit.vision.documentscanner.GmsDocumentScanningResult
import com.stan.sumai.R
import com.stan.sumai.databinding.FragmentListNotesBinding
import com.stan.sumai.viewmodel.NoteViewModel
import java.util.Calendar

class ListNotesFragment : Fragment() {

    companion object {
        /** Máximo de páginas por escaneo (una nota). */
        private const val MAX_PAGES = 20
    }

    private var _binding: FragmentListNotesBinding? = null
    private val binding get() = _binding!!

    private val viewModel: NoteViewModel by viewModels()
    private lateinit var adapter: NoteAdapter

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentListNotesBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        applyGreeting()
        setupRecyclerView()
        observeNotes()

        binding.fabNewNote.setOnClickListener {
            findNavController().navigate(R.id.action_list_to_create)
        }

        binding.fabScan.setOnClickListener { openScanner() }

        binding.ibSettings.setOnClickListener {
            findNavController().navigate(R.id.action_list_to_settings)
        }

        binding.searchBar.setOnClickListener {
            findNavController().navigate(R.id.action_list_to_search)
        }
    }

    // ── Escaneo ───────────────────────────────────────────────────────────────

    /**
     * Escáner de documentos de ML Kit (Google Play services): recorta,
     * corrige la perspectiva y permite varias páginas o importar de la
     * galería. No necesita permiso de cámara en la app.
     */
    private val scanner by lazy {
        GmsDocumentScanning.getClient(
            GmsDocumentScannerOptions.Builder()
                .setScannerMode(GmsDocumentScannerOptions.SCANNER_MODE_FULL)
                .setGalleryImportAllowed(true)
                .setPageLimit(MAX_PAGES)
                .setResultFormats(GmsDocumentScannerOptions.RESULT_FORMAT_JPEG)
                .build()
        )
    }

    private val scanLauncher = registerForActivityResult(
        ActivityResultContracts.StartIntentSenderForResult()
    ) { result ->
        if (result.resultCode != Activity.RESULT_OK) return@registerForActivityResult
        val pages = GmsDocumentScanningResult.fromActivityResultIntent(result.data)
            ?.pages?.map { it.imageUri }.orEmpty()
        if (pages.isEmpty()) return@registerForActivityResult

        showOcrModeDialog(requireContext()) { mode ->
            viewModel.startScan(pages, mode) { outcome ->
                val root = _binding?.root ?: return@startScan
                outcome
                    .onSuccess { Snackbar.make(root, R.string.scan_queued, Snackbar.LENGTH_LONG).show() }
                    .onFailure {
                        Snackbar.make(root, getString(R.string.scan_failed, it.message), Snackbar.LENGTH_LONG).show()
                    }
            }
        }
    }

    private fun openScanner() {
        scanner.getStartScanIntent(requireActivity())
            .addOnSuccessListener { sender ->
                scanLauncher.launch(IntentSenderRequest.Builder(sender).build())
            }
            .addOnFailureListener { e ->
                val root = _binding?.root ?: return@addOnFailureListener
                Snackbar.make(root, getString(R.string.scan_unavailable, e.message), Snackbar.LENGTH_LONG).show()
            }
    }

    private fun applyGreeting() {
        val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
        binding.tvGreeting.text = getString(
            when (hour) {
                in 5..11  -> R.string.greeting_morning
                in 12..18 -> R.string.greeting_afternoon
                else      -> R.string.greeting_evening
            }
        )
    }

    private fun setupRecyclerView() {
        adapter = NoteAdapter { note ->
            val bundle = Bundle().apply { putLong("noteId", note.id) }
            findNavController().navigate(R.id.action_list_to_detail, bundle)
        }
        binding.recyclerNotes.apply {
            layoutManager = LinearLayoutManager(requireContext())
            adapter = this@ListNotesFragment.adapter
            isNestedScrollingEnabled = false
        }
    }

    private fun observeNotes() {
        viewModel.allNotes.observe(viewLifecycleOwner) { notes ->
            adapter.submitList(notes)
            val isEmpty = notes.isNullOrEmpty()
            binding.emptyState.visibility    = if (isEmpty) View.VISIBLE else View.GONE
            binding.recyclerNotes.visibility = if (isEmpty) View.GONE   else View.VISIBLE
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
