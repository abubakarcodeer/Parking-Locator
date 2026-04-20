package com.example.parkinglocator

import android.content.Intent
import android.os.Bundle
import android.widget.TextView
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.viewpager2.widget.ViewPager2
import com.google.android.material.button.MaterialButton
import com.google.android.material.tabs.TabLayoutMediator
import androidx.core.content.edit
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import kotlin.collections.plusAssign
import kotlin.text.compareTo

/**
 * OnboardingActivity: Guides new users through the app's key features
 * using a sliding ViewPager2 interface.
 */
class OnboardingActivity : AppCompatActivity() {

    private lateinit var viewPager: ViewPager2
    private lateinit var btnNext: MaterialButton
    private lateinit var tvSkip: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val sharedPref = getSharedPreferences("app_prefs", MODE_PRIVATE)
        if (sharedPref.getBoolean("onboarding_completed", false)) {
            startActivity(Intent(this, MainActivity::class.java))
            finish()
            return
        }
        enableEdgeToEdge()
        setContentView(R.layout.activity_onboarding)
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        bottomNavigationTransparent()

        viewPager = findViewById(R.id.viewPager)
        btnNext = findViewById(R.id.btn_next)
        tvSkip = findViewById(R.id.tv_skip)

        // Define the content for each onboarding slide
        val onboardingItems = listOf(
            OnboardingItem(
                getString(R.string.onboarding_title_1),
                getString(R.string.onboarding_desc_1),
                R.drawable.ic_location
            ),
            OnboardingItem(
                getString(R.string.onboarding_title_2),
                getString(R.string.onboarding_desc_2),
                R.drawable.ic_car
            ),
            OnboardingItem(
                getString(R.string.onboarding_title_3),
                getString(R.string.onboarding_desc_3),
                R.drawable.ic_bike
            )
        )

        // Set up the adapter for the ViewPager
        val adapter = OnboardingAdapter(onboardingItems)
        viewPager.adapter = adapter

        // Connect TabLayout with ViewPager2 to show progress dots
        val tabLayout = findViewById<com.google.android.material.tabs.TabLayout>(R.id.tabLayout)
        TabLayoutMediator(tabLayout, viewPager) { _, _ -> }.attach()

        // Update button text when navigating through pages
        viewPager.registerOnPageChangeCallback(object : ViewPager2.OnPageChangeCallback() {
            override fun onPageSelected(position: Int) {
                super.onPageSelected(position)
                if (position == onboardingItems.size - 1) {
                    btnNext.text = getString(R.string.get_started) // Final slide
                } else {
                    btnNext.text = getString(R.string.next)
                }
            }
        })

        // Handle 'Next' button clicks
        btnNext.setOnClickListener {
            if (viewPager.currentItem + 1 < onboardingItems.size) {
                viewPager.currentItem += 1
            } else {
                completeOnboarding()
            }
        }

        tvSkip.setOnClickListener {
            startActivity(Intent(this, MainActivity::class.java))
        }
    }

    /**
     * Marks onboarding as complete in SharedPreferences and launches the main map screen.
     */
    private fun completeOnboarding() {
        getSharedPreferences("app_prefs", MODE_PRIVATE).edit {
            putBoolean("onboarding_completed", true)
        }
        startActivity(Intent(this, MainActivity::class.java))
        finish()
    }

    /**
     * Configures the window for a modern, transparent system bar look.
     */
    private fun bottomNavigationTransparent(){
        WindowCompat.setDecorFitsSystemWindows(window, false)
        val controller = WindowInsetsControllerCompat(window, window.decorView)
        controller.isAppearanceLightNavigationBars = false  // White icons for dark theme
        controller.isAppearanceLightStatusBars = false
    }
}










