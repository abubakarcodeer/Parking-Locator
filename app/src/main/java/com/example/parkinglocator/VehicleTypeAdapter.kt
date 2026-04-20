package com.example.parkinglocator

import android.content.Context
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ArrayAdapter
import android.widget.ImageView
import android.widget.TextView

/**
 * Custom adapter for the Spinner to show vehicle types with their respective icons.
 * This implements the Glassmorphism theme in the vehicle selection dropdown.
 */
class VehicleTypeAdapter(
    context: Context,
    private val vehicleTypes: Array<String>,
    private val icons: Array<Int>
) : ArrayAdapter<String>(context, R.layout.spinner_item, vehicleTypes) {

    /**
     * Handles the view shown in the Spinner when collapsed.
     */
    override fun getView(position: Int, convertView: View?, parent: ViewGroup): View {
        return createViewFromResource(position, convertView, parent)
    }

    /**
     * Handles the view for each item shown in the Spinner dropdown list.
     */
    override fun getDropDownView(position: Int, convertView: View?, parent: ViewGroup): View {
        return createViewFromResource(position, convertView, parent).apply {
            // Apply the dark semi-transparent glass surface to dropdown items
            setBackgroundColor(context.getColor(R.color.surfaceGlass))
        }
    }

    /**
     * Logic to inflate and populate the custom spinner layout.
     */
    private fun createViewFromResource(position: Int, convertView: View?, parent: ViewGroup): View {
        val view = convertView ?: LayoutInflater.from(context)
            .inflate(R.layout.spinner_item, parent, false)

        val icon = view.findViewById<ImageView>(R.id.iv_spinner_icon)
        val text = view.findViewById<TextView>(R.id.tv_spinner_text)

        // Populate with the vehicle type's icon and label
        icon.setImageResource(icons[position])
        text.text = vehicleTypes[position]

        return view
    }
}
