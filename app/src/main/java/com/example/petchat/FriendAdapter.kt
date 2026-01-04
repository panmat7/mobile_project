package com.example.petchat

import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.BaseAdapter
import android.widget.Button
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import com.example.petchat.chatScreen.db
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import java.security.MessageDigest

data class Friend(val username: String, val profilePictureName: String = "")

class FriendAdapter(private val context: Context, private val friends: List<Friend>) : BaseAdapter() {



    override fun getCount(): Int = friends.size

    override fun getItem(position: Int): Friend = friends[position]

    override fun getItemId(position: Int): Long = position.toLong()

    @SuppressLint("DiscouragedApi")
    override fun getView(position: Int, convertView: View?, parent: ViewGroup?): View {
        val view: View = convertView ?: LayoutInflater.from(context).inflate(R.layout.item_friend, parent, false)

        val friend = getItem(position)

        val usernameTextView = view.findViewById<TextView>(R.id.usernameTextView)
        val profilePictureImageView = view.findViewById<ImageView>(R.id.profilePictureImageView)
        val removeFriendButton = view.findViewById<Button>(R.id.removeFriendButton)

        usernameTextView.text = friend.username

        // Set click listener for Remove Friend button
        removeFriendButton.setOnClickListener {
            removeFriend(friend.username)
        }

        // Load profile picture logic
        if (friend.profilePictureName.isNotEmpty()) {
            val resId = context.resources.getIdentifier(friend.profilePictureName, "drawable", context.packageName)
            if (resId != 0) {
                profilePictureImageView.setImageResource(resId)
            } else {
                profilePictureImageView.setImageResource(R.drawable.ic_profile_placeholder)
            }
        } else {
            profilePictureImageView.setImageResource(R.drawable.ic_profile_placeholder)
        }

        return view
    }

    private fun removeFriend(friendUsername: String) {
        val currentUserId = FirebaseAuth.getInstance().currentUser?.uid ?: return
        val db = FirebaseFirestore.getInstance()

        // Retrieve the friend's user ID based on the username
        db.collection("users").whereEqualTo("username", friendUsername).get()
            .addOnSuccessListener { documents ->
                if (documents.isEmpty) {
                    Toast.makeText(context, "Friend not found", Toast.LENGTH_SHORT).show()
                    return@addOnSuccessListener
                }

                val friendUserId = documents.first().id // Get friend's userId

                // Fetch current user's username
                db.collection("users").document(currentUserId).get()
                    .addOnSuccessListener { currentUserDoc ->
                        val currentUsername = currentUserDoc.getString("username") ?: "Unknown User"

                        // Remove from current user's friends list
                        val currentUserDelete = db.collection("users").document(currentUserId)
                            .collection("friends").document(friendUserId).delete()

                        // Remove from friend's friends list
                        val friendUserDelete = db.collection("users").document(friendUserId)
                            .collection("friends").document(currentUserId).delete()

                        //Delete messages
                        db.collection("chats").document(
                            getChatId(currentUsername, friendUsername)
                        ).collection("msg").get()
                            .addOnSuccessListener { msgs ->
                                val batch = db.batch()

                                for(msg in msgs) {
                                    batch.delete(msg.reference)
                                }

                                batch.commit()
                                    .addOnFailureListener { e ->
                                        Log.d("FIRESTORE", "Could not delete messages")
                                    }
                            }

                        // Delete chat
                        val chatDelete = db.collection("chats").document(
                            getChatId(currentUsername, friendUsername)
                        ).delete()

                        // Wait for all deletions to complete
                        listOf(currentUserDelete, friendUserDelete, chatDelete).let { tasks ->
                            com.google.android.gms.tasks.Tasks.whenAll(tasks)
                                .addOnSuccessListener {
                                    Log.d("REMOVE_FRIEND", "Friend and chat removed successfully.")

                                    // Reload the whole activity to refresh the UI
                                    if (context is FriendsActivity) {
                                        // Close the current activity and restart it
                                        val intent = Intent(context, FriendsActivity::class.java)
                                        context.finish()  // Close the current activity
                                        context.startActivity(intent)  // Start the activity again
                                    }

                                    Toast.makeText(context, "Friend removed", Toast.LENGTH_SHORT).show()
                                }
                                .addOnFailureListener { e ->
                                    Log.d("REMOVE_FRIEND", "Error during deletion: $e")
                                    Toast.makeText(context, "Failed to remove friend", Toast.LENGTH_SHORT).show()
                                }
                        }
                    }
                    .addOnFailureListener {
                        Toast.makeText(context, "Failed to fetch current user's details", Toast.LENGTH_SHORT).show()
                    }
            }
            .addOnFailureListener {
                Toast.makeText(context, "Failed to find friend", Toast.LENGTH_SHORT).show()
            }
    }



    private fun getChatId(username1: String, username2: String): String {
        val sorted = listOf(username1, username2).sorted().joinToString("_")
        //generating hash
        val digest = MessageDigest.getInstance("MD5")
        val hash = digest.digest(sorted.toByteArray())
        val hashString = hash.joinToString("") { "%02x".format(it) }

        return hashString
    }


}
