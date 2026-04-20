package com.example.parkinglocator

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView

/**
 * Adapter for rendering the slide items in the onboarding ViewPager2.
 */
class OnboardingAdapter(private val items: List<OnboardingItem>) :
    RecyclerView.Adapter<OnboardingAdapter.OnboardingViewHolder>() {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): OnboardingViewHolder {
        // Inflate the layout for each onboarding slide
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_onboarding, parent, false)
        return OnboardingViewHolder(view)
    }

    override fun onBindViewHolder(holder: OnboardingViewHolder, position: Int) {
        // Map data from the item list to the view holder
        holder.bind(items[position])
    }

    override fun getItemCount(): Int = items.size

    /**
     * ViewHolder holds references to the UI components for each slide.
     */
    class OnboardingViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        private val ivOnboarding: ImageView = view.findViewById(R.id.iv_onboarding)
        private val tvTitle: TextView = view.findViewById(R.id.tv_title)
        private val tvDescription: TextView = view.findViewById(R.id.tv_description)

        /**
         * Binds the specific OnboardingItem data to the view.
         */
        fun bind(item: OnboardingItem) {
            ivOnboarding.setImageResource(item.imageRes)
            tvTitle.text = item.title
            tvDescription.text = item.description
        }
    }
}
