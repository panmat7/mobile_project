package com.example.petchat

import android.annotation.SuppressLint
import android.content.Context
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.BaseAdapter
import android.widget.Button
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.squareup.picasso.Picasso

// Data class representing a user with relevant details
data class User(val userId: String, val username: String, val profilePictureUrl: String)

// Custom adapter for displaying a list of users in a ListView or GridView
class SearchUserAdapter(private val context: Context, private val users: List<User>) : BaseAdapter() {
    private val auth = FirebaseAuth.getInstance() // Firebase authentication instance
    private val db = FirebaseFirestore.getInstance() // Firestore database instance

    // Returns the number of users in the list
    override fun getCount(): Int = users.size

    // Returns the user at the given position
    override fun getItem(position: Int): User = users[position]

    // Returns the ID of the item at the given position
    override fun getItemId(position: Int): Long = position.toLong()

    // Creates or reuses a view for each user in the list
    @SuppressLint("DiscouragedApi") // Suppresses warnings for dynamically accessing resources
    override fun getView(position: Int, convertView: View?, parent: ViewGroup?): View {
        // Inflate a new view if no reusable one exists
        val view: View = convertView ?: LayoutInflater.from(context).inflate(R.layout.item_user, parent, false)

        // Retrieve user data for the current position
        val user = getItem(position)
        val usernameTextView = view.findViewById<TextView>(R.id.usernameTextView)
        val profilePictureImageView = view.findViewById<ImageView>(R.id.profilePictureImageView)
        val addFriendButton = view.findViewById<Button>(R.id.addFriendButton)

        // Set the username and profile picture
        usernameTextView.text = user.username
        if (user.profilePictureUrl.isNotEmpty()) {
            val resId = context.resources.getIdentifier(user.profilePictureUrl, "drawable", context.packageName)
            if (resId != 0) {
                profilePictureImageView.setImageResource(resId)
            } else {
                profilePictureImageView.setImageResource(R.drawable.ic_profile_placeholder) // Default image
            }
        }

        // Check the friend request status and update the button accordingly
        checkRequestStatus(user.userId, addFriendButton)

        // Set up the button click listener for sending friend requests
        addFriendButton.setOnClickListener {
            sendFriendRequest(user.userId, user.username, addFriendButton)
        }

        return view
    }

    // Checks if the current user has already sent or received a friend request
    private fun checkRequestStatus(receiverId: String, button: Button) {
        val currentUser = auth.currentUser ?: return
        val senderId = currentUser.uid

        // First, check if the users are already friends
        db.collection("users").document(senderId).collection("friends")
            .document(receiverId)
            .get()
            .addOnSuccessListener { doc ->
                if (doc.exists() && doc.getString("status") == "accepted") {
                    // If they are friends, disable the button
                    button.text = "Friends"
                    button.isEnabled = false
                } else {
                    // If not, check for pending friend requests
                    checkFriendRequestStatus(senderId, receiverId, button)
                }
            }
            .addOnFailureListener {
                // Default to "Send Request" if there's an error
                button.text = "Send Request"
                button.isEnabled = true
            }
    }

    // Checks the status of a pending friend request
    private fun checkFriendRequestStatus(senderId: String, receiverId: String, button: Button) {
        db.collection("users").document(senderId).collection("friend_requests")
            .document(receiverId)
            .get()
            .addOnSuccessListener { requestSentDoc ->
                if (requestSentDoc.exists() && requestSentDoc.getString("status") == "pending") {
                    button.text = "Request Sent"
                    button.isEnabled = false
                } else {
                    // If no outgoing request, check if the receiver has sent one
                    db.collection("users").document(receiverId).collection("friend_requests")
                        .document(senderId)
                        .get()
                        .addOnSuccessListener { requestReceivedDoc ->
                            if (requestReceivedDoc.exists() && requestReceivedDoc.getString("status") == "pending") {
                                button.text = "Request Sent"
                                button.isEnabled = false
                            } else {
                                button.text = "Send Request"
                                button.isEnabled = true
                            }
                        }
                        .addOnFailureListener {
                            button.text = "Send Request"
                            button.isEnabled = true
                        }
                }
            }
            .addOnFailureListener {
                button.text = "Send Request"
                button.isEnabled = true
            }
    }

    // Sends a friend request to another user
    private fun sendFriendRequest(receiverId: String, receiverUsername: String, button: Button) {
        val currentUser = auth.currentUser ?: return
        val senderId = currentUser.uid

        // Fetch the sender's username for the friend request
        db.collection("users").document(senderId).get()
            .addOnSuccessListener { document ->
                val senderUsername = document.getString("username") ?: "Unknown Sender" // Use a default if username is missing

                val request = mapOf(
                    "senderId" to senderId,
                    "senderUsername" to senderUsername,
                    "receiverId" to receiverId,
                    "receiverUsername" to receiverUsername,
                    "status" to "pending"
                )

                // Add the friend request to the receiver's Firestore subcollection
                db.collection("users").document(receiverId).collection("friend_requests").document(senderId)
                    .set(request)
                    .addOnSuccessListener {
                        button.text = "Request Sent"
                        button.isEnabled = false
                        Toast.makeText(context, "Friend request sent!", Toast.LENGTH_SHORT).show()
                    }
                    .addOnFailureListener {
                        Toast.makeText(context, "Failed to send request", Toast.LENGTH_SHORT).show()
                    }
            }
    }
}
