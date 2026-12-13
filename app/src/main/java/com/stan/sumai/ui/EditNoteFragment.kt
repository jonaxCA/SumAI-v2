package com.stan.sumai.ui

import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.activity.addCallback
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.navigation.fragment.findNavController
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.stan.sumai.R
import com.stan.sumai.data.NoteEntity
import com.stan.sumai.databinding.FragmentEditNoteBinding
import com.stan.sumai.viewmodel.NoteViewModel

/**
 * EditNoteFragment.
 *
 * Razón de existir: hasta ahora un apunte solo podía leerse o borrarse.
 * Si el estudiante notaba un error de tipeo o quería extender el contenido,
 * debía recrear todo desde cero, perdiendo el resumen ya generado.
 *
 * Esta pantalla reutiliza el patrón visual de CreateNoteFragment pero:
 *   • Pre-llena los campos con la nota existente
 *   • Preserva id y createdAt al guardar (no se mueve la fecha)
 *   • Pide confirmación si hay cambios sin guardar al intentar salir
 */
class EditNoteFragment : Fragment() {

    private var _binding: FragmentEditNoteBinding? = null
    private val binding get() = _binding!!

    private val viewModel: NoteViewModel by viewModels()

    private var noteId: Long = -1L

    // Cache de la nota original — sirve para tres cosas:
    //   1. Saber si hay cambios sin guardar (comparar contra current)
    //   2. Preservar createdAt al hacer copy()
    //   3. Evitar reescribir campos si el observer se dispara dos veces
    private var originalNote: NoteEntity? = null

    companion object {
        private const val MIN_CONTENT_LENGTH = 50
    }

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentEditNoteBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        noteId = arguments?.getLong("noteId") ?: run {
            findNavController().popBackStack()
            return
        }

        binding.toolbar.setNavigationOnClickListener { confirmDiscardIfDirty() }
        binding.btnCancel.setOnClickListener         { confirmDiscardIfDirty() }
        binding.btnSave.setOnClickListener           { saveChanges() }

        // Botón físico de atrás también pasa por la confirmación
        requireActivity().onBackPressedDispatcher.addCallback(viewLifecycleOwner) {
            confirmDiscardIfDirty()
        }

        setupCharCounter()
        loadNote()
    }

    // ── Carga inicial ─────────────────────────────────────────────────────────
    private fun loadNote() {
        viewModel.loadNoteById(noteId)
        viewModel.selectedNote.observe(viewLifecycleOwner) { note ->
            note ?: return@observe
            // Solo poblar la primera vez. Si el observer se vuelve a disparar
            // (ej. configuration change), no sobrescribimos los cambios del usuario.
            if (originalNote == null) {
                originalNote = note
                binding.etTitle.setText(note.title)
                binding.etContent.setText(note.content)
                binding.tvCharCount.text = note.content.length.toString()
                binding.etContent.setSelection(note.content.length) // cursor al final
            }
        }
    }

    // ── Contador de caracteres en vivo ───────────────────────────────────────
    private fun setupCharCounter() {
        binding.etContent.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun afterTextChanged(s: Editable?) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                binding.tvCharCount.text = (s?.length ?: 0).toString()
            }
        })
    }

    // ── Guardar cambios ──────────────────────────────────────────────────────
    private fun saveChanges() {
        val original = originalNote ?: return  // aún no cargó, ignora

        val title   = binding.etTitle.text?.toString()?.trim().orEmpty()
        val content = binding.etContent.text?.toString()?.trim().orEmpty()

        binding.tilTitle.error   = null
        binding.tilContent.error = null

        if (title.isEmpty()) {
            binding.tilTitle.error = getString(R.string.error_title_empty)
            binding.etTitle.requestFocus()
            return
        }
        if (content.length < MIN_CONTENT_LENGTH) {
            binding.tilContent.error = getString(R.string.error_content_short)
            binding.etContent.requestFocus()
            return
        }

        // copy() preserva id, createdAt y cualquier otro campo futuro.
        // Si construyéramos NoteEntity(...) manualmente, perderíamos createdAt.
        // El resumen se conserva si solo cambió el título; si cambió el
        // contenido ya no corresponde y se borra para no mostrar uno viejo.
        val updated = original.copy(
            title   = title,
            content = content,
            summary = if (content == original.content) original.summary else null
        )
        viewModel.update(updated)
        findNavController().popBackStack()
    }

    // ── Detección de cambios sin guardar ─────────────────────────────────────
    private fun isDirty(): Boolean {
        val original = originalNote ?: return false
        val currentTitle   = binding.etTitle.text?.toString()?.trim().orEmpty()
        val currentContent = binding.etContent.text?.toString()?.trim().orEmpty()
        return currentTitle != original.title || currentContent != original.content
    }

    private fun confirmDiscardIfDirty() {
        if (!isDirty()) {
            findNavController().popBackStack()
            return
        }
        MaterialAlertDialogBuilder(requireContext())
            .setTitle(R.string.discard_title)
            .setMessage(R.string.discard_message)
            .setPositiveButton(R.string.discard_confirm) { _, _ ->
                findNavController().popBackStack()
            }
            .setNegativeButton(R.string.action_cancel, null)
            .show()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
