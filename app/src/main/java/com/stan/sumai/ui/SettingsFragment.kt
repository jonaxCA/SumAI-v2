package com.stan.sumai.ui

import android.content.Context
import android.content.SharedPreferences
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.navigation.fragment.findNavController
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.stan.sumai.BuildConfig
import com.stan.sumai.R
import com.stan.sumai.databinding.FragmentSettingsBinding

/**
 * Pantalla de Ajustes.
 *
 * Razón de existir: dar al usuario control sobre cómo lee sus apuntes
 * (tamaño de letra) y cómo se generan los resúmenes (longitud), además
 * de un lugar para información legal y de la app.
 *
 * Estado guardado en SharedPreferences "sumai_prefs" — las otras pantallas
 * lo leen al renderizar sus contenidos.
 */
class SettingsFragment : Fragment() {

    private var _binding: FragmentSettingsBinding? = null
    private val binding get() = _binding!!

    private lateinit var prefs: SharedPreferences

    companion object {
        const val KEY_FONT_SIZE       = "font_size"        // 0=peq, 1=med, 2=grande
        const val KEY_SUMMARY_LENGTH  = "summary_length"   // 0=corto, 1=med, 2=largo

        /** Factor que DetailNoteFragment aplica al texto del apunte y del resumen. */
        fun fontScale(index: Int): Float = when (index) {
            0    -> 0.87f
            2    -> 1.2f
            else -> 1f
        }
    }

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentSettingsBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        prefs = requireContext()
            .getSharedPreferences(OnboardingFragment.PREFS_NAME, Context.MODE_PRIVATE)

        binding.toolbar.setNavigationOnClickListener {
            findNavController().popBackStack()
        }

        renderCurrentValues()
        wireRows()
    }

    // ── Render del estado actual ──────────────────────────────────────────────
    private fun renderCurrentValues() {
        val fontSize = prefs.getInt(KEY_FONT_SIZE, 1)        // default = mediano
        val sumLen   = prefs.getInt(KEY_SUMMARY_LENGTH, 1)   // default = medio

        binding.tvFontSizeValue.text      = getString(fontSizeLabels()[fontSize])
        binding.tvSummaryLengthValue.text = getString(summaryLengthLabels()[sumLen])

        binding.tvVersionValue.text = BuildConfig.VERSION_NAME
    }

    // ── Click listeners de cada fila ──────────────────────────────────────────
    private fun wireRows() {
        binding.rowFontSize.setOnClickListener {
            showSingleChoice(
                titleRes  = R.string.dialog_font_size_title,
                optionRes = fontSizeLabels(),
                key       = KEY_FONT_SIZE,
                onChosen  = { renderCurrentValues() }
            )
        }
        binding.rowSummaryLength.setOnClickListener {
            showSingleChoice(
                titleRes  = R.string.dialog_summary_length_title,
                optionRes = summaryLengthLabels(),
                key       = KEY_SUMMARY_LENGTH,
                onChosen  = { renderCurrentValues() }
            )
        }
        binding.rowPrivacy.setOnClickListener {
            MaterialAlertDialogBuilder(requireContext())
                .setTitle(R.string.settings_privacy)
                .setMessage("SumAI guarda tus apuntes localmente en tu dispositivo. El contenido se envía a Google Gemini únicamente al solicitar un resumen, conforme a sus términos de uso.")
                .setPositiveButton(R.string.action_close, null)
                .show()
        }
        binding.rowAbout.setOnClickListener {
            MaterialAlertDialogBuilder(requireContext())
                .setTitle(R.string.settings_about)
                .setMessage(R.string.about_message)
                .setPositiveButton(R.string.action_close, null)
                .show()
        }
        // row_version no hace nada al tocar — es informativa
    }

    /**
     * Diálogo de opción única que persiste el índice elegido en SharedPreferences.
     */
    private fun showSingleChoice(
        titleRes: Int,
        optionRes: IntArray,
        key: String,
        onChosen: () -> Unit
    ) {
        val current = prefs.getInt(key, 1)
        val options = optionRes.map { getString(it) }.toTypedArray()

        MaterialAlertDialogBuilder(requireContext())
            .setTitle(titleRes)
            .setSingleChoiceItems(options, current) { dialog, which ->
                prefs.edit().putInt(key, which).apply()
                onChosen()
                dialog.dismiss()
            }
            .setNegativeButton(R.string.action_cancel, null)
            .show()
    }

    private fun fontSizeLabels() = intArrayOf(
        R.string.font_size_small,
        R.string.font_size_medium,
        R.string.font_size_large
    )

    private fun summaryLengthLabels() = intArrayOf(
        R.string.summary_length_short,
        R.string.summary_length_medium,
        R.string.summary_length_long
    )

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
