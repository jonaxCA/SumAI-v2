package com.stan.sumai.ui

import android.content.Context
import android.os.Bundle
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.navigation.fragment.NavHostFragment
import com.stan.sumai.R
import com.stan.sumai.databinding.ActivityMainBinding


class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        ViewCompat.setOnApplyWindowInsetsListener(binding.root) { v, insets ->
            val bars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(bars.left, bars.top, bars.right, bars.bottom)
            insets
        }

        configureStartDestination()
    }


    private fun configureStartDestination() {
        val prefs = getSharedPreferences(OnboardingFragment.PREFS_NAME, Context.MODE_PRIVATE)
        val onboardingDone = prefs.getBoolean(OnboardingFragment.KEY_ONBOARDING_DONE, false)

        if (onboardingDone) {
            val navHost = supportFragmentManager
                .findFragmentById(R.id.nav_host_fragment) as NavHostFragment
            val graph = navHost.navController.navInflater.inflate(R.navigation.nav_graph)
            graph.setStartDestination(R.id.listNotesFragment)
            navHost.navController.graph = graph
        }
    }
}
