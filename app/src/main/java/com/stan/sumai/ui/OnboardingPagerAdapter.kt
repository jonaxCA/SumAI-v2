package com.stan.sumai.ui

import androidx.fragment.app.Fragment
import androidx.viewpager2.adapter.FragmentStateAdapter
import com.stan.sumai.R

/**
 * Adapter del ViewPager2 del Onboarding.
 *
 * Tres páginas estáticas — cada una se construye con una ilustración,
 * un título y una descripción que se pasan a OnboardingPageFragment.
 */
class OnboardingPagerAdapter(parent: Fragment) : FragmentStateAdapter(parent) {

    private val pages = listOf(
        OnboardingPage(R.drawable.ic_onboarding_save,  R.string.onboarding_title_1, R.string.onboarding_desc_1),
        OnboardingPage(R.drawable.ic_onboarding_ai,    R.string.onboarding_title_2, R.string.onboarding_desc_2),
        OnboardingPage(R.drawable.ic_onboarding_start, R.string.onboarding_title_3, R.string.onboarding_desc_3)
    )

    override fun getItemCount(): Int = pages.size

    override fun createFragment(position: Int): Fragment =
        OnboardingPageFragment.newInstance(pages[position])

    data class OnboardingPage(
        val illustrationRes: Int,
        val titleRes: Int,
        val descriptionRes: Int
    )
}
