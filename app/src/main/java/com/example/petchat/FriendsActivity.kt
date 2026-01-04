package com.example.petchat

import android.content.Intent
import android.os.Bundle
import android.widget.Button
import android.widget.ListView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore

class FriendsActivity : AppCompatActivity() {

    // Firebase Authentication and Firestore instances
    private val auth = FirebaseAuth.getInstance()
    private val db = FirebaseFirestore.getInstance()

    // UI components
    private lateinit var listView: ListView                   // List view for displaying friends
    private lateinit var addFriendButton: Button             // Button to navigate to the Add Friend screen
    private lateinit var checkFriendRequestsButton: Button   // Button to view friend requests

    // Adapter and data for the friends list
    private lateinit var friendAdapter: FriendAdapter
    private val friendsList = mutableListOf<Friend>()        // List to store friends' information

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_friends)

        // Initialize UI components
        listView = findViewById(R.id.listView)
        addFriendButton = findViewById(R.id.addFriendButton)
        checkFriendRequestsButton = findViewById(R.id.checkFriendRequestsButton)

        // Initialize adapter for the list of friends
        friendAdapter = FriendAdapter(this, friendsList)
        listView.adapter = friendAdapter

        // Set up button click listeners
        addFriendButton.setOnClickListener {
            // Navigate to the SearchUserActivity to add a new friend
            val intent = Intent(this, SearchUserActivity::class.java)
            startActivity(intent)
        }

        checkFriendRequestsButton.setOnClickListener {
            // Navigate to the FriendRequestsActivity to view friend requests
            val intent = Intent(this, FriendRequestsActivity::class.java)
            startActivity(intent)
        }
    }

    override fun onResume() {
        super.onResume()
        // Reload friends list when the activity resumes
        loadFriends()
    }

    // Method to load the list of friends from Firestore
    fun loadFriends() {
        // Get the current user's ID
        val userId = auth.currentUser?.uid ?: return

        // Listen for updates in the "friends" subcollection where the status is "accepted"
        db.collection("users").document(userId).collection("friends")
            .whereEqualTo("status", "accepted")
            .addSnapshotListener { snapshots, e ->
                if (e != null) {
                    // Display an error if the listener fails
                    Toast.makeText(this, "Failed to listen for updates: ${e.message}", Toast.LENGTH_SHORT).show()
                    return@addSnapshotListener
                }

                if (snapshots != null) {
                    // Clear the current list to refresh with new data
                    friendsList.clear()

                    for (document in snapshots.documents) {
                        // Retrieve the username and ID of each friend
                        val username = document.getString("username") ?: "Unknown User"
                        val friendUserId = document.id

                        // Fetch additional friend details like the profile picture from the user's document
                        db.collection("users").document(friendUserId)
                            .get()
                            .addOnSuccessListener { userDoc ->
                                val profilePictureName = userDoc.getString("profilePictureName") ?: ""
                                val friend = Friend(username, profilePictureName)

                                // Add the friend to the list
                                friendsList.add(friend)

                                // Notify the adapter to update the ListView
                                friendAdapter.notifyDataSetChanged()
                            }
                            .addOnFailureListener {
                                // Show a message if there's an error loading friend's details
                                Toast.makeText(this, "Failed to load friend's profile picture", Toast.LENGTH_SHORT).show()
                            }
                    }
                }
            }
    }
}
