package com.example.petchat

import android.content.Context
import android.view.View
import android.view.ViewGroup
import android.widget.BaseAdapter
import android.widget.ImageView

// Custom adapter for displaying a grid of images (for example, gallery or profile pictures)
class ImageGridAdapter(private val context: Context, private val images: List<Int>) : BaseAdapter() {

    // Returns the number of items in the list
    override fun getCount(): Int = images.size

    // Returns the image at the specified position
    override fun getItem(position: Int): Any = images[position]

    // Returns the ID of the item at the specified position
    override fun getItemId(position: Int): Long = position.toLong()

    // Creates or reuses an ImageView for displaying the image at the given position
    override fun getView(position: Int, convertView: View?, parent: ViewGroup?): View {
        // Reuse an existing ImageView or create a new one if necessary
        val imageView: ImageView = convertView as? ImageView
            ?: ImageView(context).apply {
                layoutParams = ViewGroup.LayoutParams(200, 200) // Set size for the image
                scaleType = ImageView.ScaleType.CENTER_CROP // Scale the image to fill the space
            }

        imageView.setImageResource(images[position]) // Set the image resource
        return imageView // Return the ImageView to be displayed in the grid
    }
}
