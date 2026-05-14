package com.stan.sumai.ui

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.navigation.fragment.findNavController
import com.google.android.material.snackbar.Snackbar
import com.stan.sumai.R
import com.stan.sumai.data.NoteEntity
import com.stan.sumai.databinding.FragmentDetailNoteBinding
import com.stan.sumai.viewmodel.NoteViewModel
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class DetailNoteFragment : Fragment() {

    private var _binding: FragmentDetailNoteBinding? = null
    private val binding get() = _binding!!

    private val viewModel: NoteViewModel by viewModels()

    private var currentNote: NoteEntity? = null

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentDetailNoteBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        val noteId = arguments?.getLong("noteId") ?: run {
            findNavController().popBackStack()
            return
        }

        setupToolbar()
        setupSummaryActions()

        viewModel.loadNoteById(noteId)
        viewModel.selectedNote.observe(viewLifecycleOwner) { note ->
            note ?: return@observe
            currentNote = note
            renderNote(note)
        }

        observeSummaryState()
    }

    private fun setupToolbar() {
        binding.toolbar.setNavigationOnClickListener {
            findNavController().popBackStack()
        }
        binding.toolbar.setOnMenuItemClickListener { item ->
            when (item.itemId) {
                R.id.action_edit -> {
                    // Navega a EditNoteFragment pasando el id de la nota actual.
                    // Si la nota aún no cargó, no hacemos nada (botón sin efecto).
                    currentNote?.let { note ->
                        val bundle = Bundle().apply { putLong("noteId", note.id) }
                        findNavController().navigate(R.id.action_detail_to_edit, bundle)
                    }
                    true
                }
                else -> false
            }
        }
    }

    private fun renderNote(note: NoteEntity) {
        val sdf = SimpleDateFormat("dd 'de' MMMM, HH:mm", Locale("es", "MX"))
        binding.tvTitle.text   = note.title
        binding.tvContent.text = note.content
        binding.tvDate.text    = getString(R.string.created_at, sdf.format(Date(note.createdAt)))

        binding.btnSummarize.setOnClickListener {
            viewModel.generateSummary(note)
        }
    }

    private fun setupSummaryActions() {
        binding.btnCopy.setOnClickListener {
            val text = binding.tvSummary.text?.toString().orEmpty()
            if (text.isNotEmpty()) {
                val clipboard = requireContext()
                    .getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                clipboard.setPrimaryClip(ClipData.newPlainText("Resumen SumAI", text))
                Snackbar.make(binding.root, R.string.copied_to_clipboard, Snackbar.LENGTH_SHORT).show()
            }
        }
        binding.btnRegenerate.setOnClickListener {
            currentNote?.let { viewModel.generateSummary(it) }
        }
    }

    private fun observeSummaryState() {
        viewModel.isLoading.observe(viewLifecycleOwner) { loading ->
            binding.progressSummary.visibility = if (loading) View.VISIBLE else View.GONE
            binding.btnSummarize.isEnabled  = !loading
            binding.btnRegenerate.isEnabled = !loading
            if (loading) {
                binding.tvError.visibility = View.GONE
            }
        }

        viewModel.summary.observe(viewLifecycleOwner) { text ->
            if (!text.isNullOrEmpty()) {
                binding.tvSummary.text                  = text
                binding.tvSummary.visibility            = View.VISIBLE
                binding.tvSummaryPlaceholder.visibility = View.GONE
                binding.btnSummarize.visibility         = View.GONE
                binding.summaryActions.visibility       = View.VISIBLE
                binding.tvError.visibility              = View.GONE
            }
        }

        viewModel.errorMessage.observe(viewLifecycleOwner) { msg ->
            if (!msg.isNullOrEmpty()) {
                binding.tvError.text       = msg
                binding.tvError.visibility = View.VISIBLE
            }
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
