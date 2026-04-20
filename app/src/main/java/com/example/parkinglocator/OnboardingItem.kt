package com.example.parkinglocator

/**
 * Data model for an individual slide in the onboarding flow.
 */
data class OnboardingItem(
    val title: String,      // Heading text
    val description: String, // Supporting details
    val imageRes: Int       // Vector drawable resource ID
)
