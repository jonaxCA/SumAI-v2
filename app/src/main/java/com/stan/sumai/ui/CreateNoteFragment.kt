package com.stan.sumai.ui

import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.navigation.fragment.findNavController
import com.stan.sumai.R
import com.stan.sumai.data.NoteEntity
import com.stan.sumai.databinding.FragmentCreateNoteBinding
import com.stan.sumai.viewmodel.NoteViewModel

class CreateNoteFragment : Fragment() {

    private var _binding: FragmentCreateNoteBinding? = null
    private val binding get() = _binding!!

    private val viewModel: NoteViewModel by viewModels()

    companion object {
        // Mínimo razonable para que tenga sentido pedir un resumen a Gemini.
        // Va parejo con el helper "Mínimo 50 caracteres" del layout.
        private const val MIN_CONTENT_LENGTH = 50
    }

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentCreateNoteBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        // Navegación: tres caminos para regresar sin guardar
        binding.toolbar.setNavigationOnClickListener { findNavController().popBackStack() }
        binding.btnCancel.setOnClickListener         { findNavController().popBackStack() }

        binding.btnSave.setOnClickListener { saveNote() }

        setupCharCounter()
    }

    /** Contador en vivo del contenido — sincroniza tv_char_count con el largo del texto. */
    private fun setupCharCounter() {
        binding.etContent.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun afterTextChanged(s: Editable?) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                binding.tvCharCount.text = (s?.length ?: 0).toString()
            }
        })
    }

    private fun saveNote() {
        val title   = binding.etTitle.text?.toString()?.trim().orEmpty()
        val content = binding.etContent.text?.toString()?.trim().orEmpty()

        // Limpia errores anteriores antes de validar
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

        viewModel.insert(NoteEntity(title = title, content = content))
        findNavController().popBackStack()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
