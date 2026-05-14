package com.stan.sumai.ui

import android.content.Context
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.navigation.fragment.findNavController
import androidx.viewpager2.widget.ViewPager2
import com.google.android.material.tabs.TabLayoutMediator
import com.stan.sumai.R
import com.stan.sumai.databinding.FragmentOnboardingBinding

/**
 * Pantalla de bienvenida (3 pasos).
 *
 * Razón de existir: el primer launch dejaba al usuario en una lista vacía sin
 * contexto. Aquí explicamos qué hace la app antes de pedir su primera acción.
 *
 * Se muestra una sola vez. La preferencia "onboarding_done" en
 * SharedPreferences controla el bypass automático que hace MainActivity.
 */
class OnboardingFragment : Fragment() {

    private var _binding: FragmentOnboardingBinding? = null
    private val binding get() = _binding!!

    companion object {
        const val PREFS_NAME = "sumai_prefs"
        const val KEY_ONBOARDING_DONE = "onboarding_done"
        private const val LAST_PAGE = 2 // índice 0-based, 3 páginas
    }

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentOnboardingBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        setupPager()
        binding.btnSkip.setOnClickListener { finishOnboarding() }
        binding.btnNext.setOnClickListener {
            val current = binding.viewPager.currentItem
            if (current < LAST_PAGE) {
                binding.viewPager.currentItem = current + 1
            } else {
                finishOnboarding()
            }
        }
    }

    private fun setupPager() {
        binding.viewPager.adapter = OnboardingPagerAdapter(this)

        // Conecta el TabLayout (dots) con el ViewPager2
        TabLayoutMediator(binding.tabIndicator, binding.viewPager) { _, _ -> }.attach()

        // Actualiza texto del botón y oculta "Saltar" en la última página
        binding.viewPager.registerOnPageChangeCallback(object : ViewPager2.OnPageChangeCallback() {
            override fun onPageSelected(position: Int) {
                val isLast = position == LAST_PAGE
                binding.btnNext.setText(
                    if (isLast) R.string.onboarding_start else R.string.onboarding_next
                )
                binding.btnSkip.visibility = if (isLast) View.INVISIBLE else View.VISIBLE
            }
        })
    }

    private fun finishOnboarding() {
        requireContext()
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(KEY_ONBOARDING_DONE, true)
            .apply()
        findNavController().navigate(R.id.action_onboarding_to_list)
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
