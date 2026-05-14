package com.stan.sumai.ui

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import com.stan.sumai.databinding.ItemOnboardingPageBinding

/**
 * Fragment hijo del Onboarding.
 *
 * Tres campos en argumentos: drawable de ilustración, string del título,
 * string de la descripción. Todos como resource IDs para evitar acoplar
 * el fragment a strings concretos.
 */
class OnboardingPageFragment : Fragment() {

    private var _binding: ItemOnboardingPageBinding? = null
    private val binding get() = _binding!!

    companion object {
        private const val ARG_ILLUSTRATION = "illustration"
        private const val ARG_TITLE        = "title"
        private const val ARG_DESCRIPTION  = "description"

        fun newInstance(page: OnboardingPagerAdapter.OnboardingPage): OnboardingPageFragment =
            OnboardingPageFragment().apply {
                arguments = Bundle().apply {
                    putInt(ARG_ILLUSTRATION, page.illustrationRes)
                    putInt(ARG_TITLE,        page.titleRes)
                    putInt(ARG_DESCRIPTION,  page.descriptionRes)
                }
            }
    }

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = ItemOnboardingPageBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        arguments?.let { args ->
            binding.ivIllustration.setImageResource(args.getInt(ARG_ILLUSTRATION))
            binding.tvTitle.setText(args.getInt(ARG_TITLE))
            binding.tvDescription.setText(args.getInt(ARG_DESCRIPTION))
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
