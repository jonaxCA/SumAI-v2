package com.stan.sumai.ui

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.os.Bundle
import android.util.TypedValue
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.navigation.fragment.findNavController
import androidx.recyclerview.widget.LinearLayoutManager
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.snackbar.Snackbar
import com.stan.sumai.R
import com.stan.sumai.data.NoteEntity
import com.stan.sumai.data.OcrStatus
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

    companion object {
        // Tamaños base de tv_content y tv_summary en fragment_detail_note.xml.
        private const val CONTENT_TEXT_SP = 15f
        private const val SUMMARY_TEXT_SP = 14f
    }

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
        setupPages(noteId)
        applyFontScale()

        // Observa la nota en Room: el detalle se actualiza solo cuando el
        // OCR termina en segundo plano o cuando se guarda un resumen.
        viewModel.observeNote(noteId).observe(viewLifecycleOwner) { note ->
            note ?: return@observe  // borrada
            currentNote = note
            renderNote(note)
            viewModel.showSavedSummary(note)
        }

        binding.btnReread.setOnClickListener { currentNote?.let { askReread(it) } }

        observeSummaryState()
    }

    private fun setupPages(noteId: Long) {
        val pageAdapter = ScanPageAdapter { page -> showPage(page.imagePath, page.pageIndex + 1) }
        binding.recyclerPages.apply {
            layoutManager = LinearLayoutManager(requireContext(), LinearLayoutManager.HORIZONTAL, false)
            adapter = pageAdapter
        }
        viewModel.observePages(noteId).observe(viewLifecycleOwner) { pages ->
            val hasPages = pages.isNotEmpty()
            binding.tvPagesTitle.visibility  = if (hasPages) View.VISIBLE else View.GONE
            binding.recyclerPages.visibility = if (hasPages) View.VISIBLE else View.GONE
            binding.tvPagesTitle.text = getString(R.string.ocr_pages_title, pages.size)
            pageAdapter.submitList(pages)
        }
    }

    /** Muestra una página en grande para comparar con el texto reconocido. */
    private fun showPage(path: String, number: Int) {
        val maxSide = resources.displayMetrics.run { maxOf(widthPixels, heightPixels) }
        val image = ImageView(requireContext()).apply {
            adjustViewBounds = true
            contentDescription = getString(R.string.ocr_page_description, number)
            setImageBitmap(ScanPageAdapter.decodeSampled(path, maxSide))
        }
        MaterialAlertDialogBuilder(requireContext())
            .setView(image)
            .setPositiveButton(R.string.action_close, null)
            .show()
    }

    private fun askReread(note: NoteEntity) {
        showOcrModeDialog(requireContext()) { mode -> viewModel.rereadScan(note.id, mode) }
    }

    /** Banner de OCR: procesando, error o aviso de que Gemini no estuvo disponible. */
    private fun renderOcrState(note: NoteEntity) {
        val status = note.ocrStatus
        val message = when {
            status == null -> null
            note.isProcessingOcr -> listOfNotNull(getString(R.string.ocr_processing), note.ocrError)
                .joinToString("\n")
            status == OcrStatus.ERROR -> getString(R.string.ocr_error_title) + "\n" + note.ocrError.orEmpty()
            else -> note.ocrError  // DONE: solo si hay aviso
        }
        binding.ocrBanner.visibility   = if (message == null) View.GONE else View.VISIBLE
        binding.tvOcrStatus.text       = message.orEmpty()
        binding.progressOcr.visibility = if (note.isProcessingOcr) View.VISIBLE else View.GONE
        binding.btnReread.visibility   = if (note.isProcessingOcr) View.GONE else View.VISIBLE

        val menu = binding.toolbar.menu
        menu.findItem(R.id.action_reread)?.isVisible = status != null && !note.isProcessingOcr
        // Mientras se lee, el texto todavía no existe: ni editar ni resumir.
        menu.findItem(R.id.action_edit)?.isEnabled = !note.isProcessingOcr
        updateSummarizeEnabled()
    }

    private fun updateSummarizeEnabled() {
        val note = currentNote
        val ready = note != null && !note.isProcessingOcr && note.content.isNotBlank()
        val loading = viewModel.isLoading.value == true
        binding.btnSummarize.isEnabled  = ready && !loading
        binding.btnRegenerate.isEnabled = ready && !loading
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
                R.id.action_delete -> {
                    currentNote?.let { confirmDelete(it) }
                    true
                }
                R.id.action_reread -> {
                    currentNote?.let { askReread(it) }
                    true
                }
                else -> false
            }
        }
    }

    private fun confirmDelete(note: NoteEntity) {
        MaterialAlertDialogBuilder(requireContext())
            .setTitle(R.string.delete_title)
            .setMessage(getString(R.string.delete_message, note.title))
            .setPositiveButton(R.string.action_delete) { _, _ ->
                val appContext = requireContext().applicationContext
                viewModel.delete(note) {
                    Toast.makeText(appContext, R.string.note_deleted, Toast.LENGTH_SHORT).show()
                    if (_binding != null) findNavController().popBackStack()
                }
            }
            .setNegativeButton(R.string.action_cancel, null)
            .show()
    }

    /** Aplica el tamaño de letra elegido en Ajustes al apunte y al resumen. */
    private fun applyFontScale() {
        val prefs = requireContext()
            .getSharedPreferences(OnboardingFragment.PREFS_NAME, Context.MODE_PRIVATE)
        val scale = SettingsFragment.fontScale(prefs.getInt(SettingsFragment.KEY_FONT_SIZE, 1))
        binding.tvContent.setTextSize(TypedValue.COMPLEX_UNIT_SP, CONTENT_TEXT_SP * scale)
        binding.tvSummary.setTextSize(TypedValue.COMPLEX_UNIT_SP, SUMMARY_TEXT_SP * scale)
    }

    private fun renderNote(note: NoteEntity) {
        val sdf = SimpleDateFormat("dd 'de' MMMM, HH:mm", Locale("es", "MX"))
        binding.tvTitle.text   = note.title
        binding.tvContent.text = note.content
        binding.tvDate.text    = getString(R.string.created_at, sdf.format(Date(note.createdAt)))

        binding.btnSummarize.setOnClickListener {
            viewModel.generateSummary(note)
        }
        renderOcrState(note)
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
            updateSummarizeEnabled()
            if (loading) {
                binding.tvError.visibility = View.GONE
            }
        }

        viewModel.summary.observe(viewLifecycleOwner) { text ->
            val hasSummary = !text.isNullOrEmpty()
            binding.tvSummary.text                  = text.orEmpty()
            binding.tvSummary.visibility            = if (hasSummary) View.VISIBLE else View.GONE
            binding.tvSummaryPlaceholder.visibility = if (hasSummary) View.GONE else View.VISIBLE
            binding.btnSummarize.visibility         = if (hasSummary) View.GONE else View.VISIBLE
            binding.summaryActions.visibility       = if (hasSummary) View.VISIBLE else View.GONE
            if (hasSummary) binding.tvError.visibility = View.GONE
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
