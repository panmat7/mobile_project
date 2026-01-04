package com.example.petchat

import android.content.Context
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.BaseAdapter
import android.widget.Button
import android.widget.ImageView
import android.widget.TextView

// Data class representing a friend request
data class FriendRequest(
    val userId: String,              // Unique ID of the user sending the friend request
    val username: String,            // Username of the sender
    val profilePictureName: String   // Name of the profile picture resource
)

// Adapter for displaying a list of friend requests
class FriendRequestsAdapter(
    private val context: Context,                        // Context for inflating views
    private val requests: List<FriendRequest>,           // List of friend requests to display
    private val onActionClick: (FriendRequest, Boolean) -> Unit // Callback for handling accept/reject actions
) : BaseAdapter() {

    // Returns the number of items in the list
    override fun getCount(): Int = requests.size

    // Returns the friend request at a specific position
    override fun getItem(position: Int): FriendRequest = requests[position]

    // Returns the ID of the item at a specific position (uses position as ID)
    override fun getItemId(position: Int): Long = position.toLong()

    // Creates or reuses a view for each friend request in the list
    override fun getView(position: Int, convertView: View?, parent: ViewGroup?): View {
        // Inflate a new view if one isn't being reused
        val view = convertView ?: LayoutInflater.from(context).inflate(R.layout.item_friend_request, parent, false)

        // Retrieve the current friend request
        val request = getItem(position)

        // Initialize UI components in the view
        val usernameTextView = view.findViewById<TextView>(R.id.usernameTextView)       // Username display
        val profilePictureImageView = view.findViewById<ImageView>(R.id.profilePictureImageView) // Profile picture display
        val acceptButton = view.findViewById<Button>(R.id.acceptButton)                // Accept button
        val rejectButton = view.findViewById<Button>(R.id.rejectButton)                // Reject button

        // Set the username text
        usernameTextView.text = request.username

        // Load the profile picture from drawable resources using the resource name
        if (request.profilePictureName.isNotEmpty()) {
            val resId = context.resources.getIdentifier(request.profilePictureName, "drawable", context.packageName)
            if (resId != 0) {
                profilePictureImageView.setImageResource(resId) // Set image if the resource exists
            } else {
                profilePictureImageView.setImageResource(R.drawable.ic_profile_placeholder) // Placeholder for missing resource
            }
        } else {
            profilePictureImageView.setImageResource(R.drawable.ic_profile_placeholder) // Default placeholder if no picture name provided
        }

        // Set click listeners for the Accept and Reject buttons
        acceptButton.setOnClickListener { onActionClick(request, true) }  // Handle accept action
        rejectButton.setOnClickListener { onActionClick(request, false) } // Handle reject action

        return view
    }
}
