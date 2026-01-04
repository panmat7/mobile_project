package com.example.petchat

import android.os.Bundle
import android.util.Log
import android.widget.ListView
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.Timestamp
import java.security.MessageDigest

class FriendRequestsActivity : AppCompatActivity() {
    // Firebase authentication and database instances
    private val auth = FirebaseAuth.getInstance()
    private val db = FirebaseFirestore.getInstance()

    // UI components
    private lateinit var listView: ListView
    private lateinit var noRequestsTextView: TextView
    private lateinit var friendRequestsAdapter: FriendRequestsAdapter
    private val friendRequestsList = mutableListOf<FriendRequest>() // List to hold friend requests

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_friend_requests)

        // Initialize UI components
        listView = findViewById(R.id.listView)
        noRequestsTextView = findViewById(R.id.noRequestsTextView)

        // Set up adapter for friend requests list
        friendRequestsAdapter = FriendRequestsAdapter(this, friendRequestsList) { request, isAccepted ->
            handleFriendRequest(request, isAccepted) // Handle accept/reject actions
        }
        listView.adapter = friendRequestsAdapter

        // Load friend requests from the database
        loadFriendRequests()
    }

    // Loads friend requests for the current user from Firestore
    private fun loadFriendRequests() {
        val currentUserId = auth.currentUser?.uid ?: return

        db.collection("users").document(currentUserId).collection("friend_requests").get()
            .addOnSuccessListener { documents ->
                friendRequestsList.clear()
                for (document in documents) {
                    val senderId = document.getString("senderId") ?: continue
                    db.collection("users").document(senderId).get()
                        .addOnSuccessListener { senderDoc ->
                            val senderUsername = senderDoc.getString("username") ?: "Unknown User"
                            val senderProfilePicture = senderDoc.getString("profilePictureName") ?: ""

                            // Add sender details to the friend requests list
                            friendRequestsList.add(FriendRequest(senderId, senderUsername, senderProfilePicture))
                            friendRequestsAdapter.notifyDataSetChanged()
                            updateNoRequestsMessage()
                        }
                        .addOnFailureListener {
                            Toast.makeText(this, "Failed to load sender's details", Toast.LENGTH_SHORT).show()
                        }
                }
                updateNoRequestsMessage()
            }
            .addOnFailureListener {
                Toast.makeText(this, "Failed to load friend requests", Toast.LENGTH_SHORT).show()
            }
    }

    // Handles accepting or rejecting a friend request
    private fun handleFriendRequest(request: FriendRequest, isAccepted: Boolean) {
        val currentUserId = auth.currentUser?.uid ?: return

        if (isAccepted) {
            // Fetch current user's details
            db.collection("users").document(currentUserId).get()
                .addOnSuccessListener { currentUserDoc ->
                    val currentUsername = currentUserDoc.getString("username") ?: "Unknown User"

                    // Add friend relationship for both users
                    val friendData = mapOf("status" to "accepted", "username" to request.username)
                    db.collection("users").document(currentUserId).collection("friends")
                        .document(request.userId).set(friendData)

                    val currentUserData = mapOf("status" to "accepted", "username" to currentUsername)
                    db.collection("users").document(request.userId).collection("friends")
                        .document(currentUserId).set(currentUserData)

                    // Initialize a chat between the two users
                    initializeChat(currentUsername, request.username)

                    // Remove the friend request after accepting
                    db.collection("users").document(currentUserId).collection("friend_requests")
                        .document(request.userId).delete()
                        .addOnSuccessListener {
                            friendRequestsList.remove(request)
                            friendRequestsAdapter.notifyDataSetChanged()
                            Toast.makeText(this, "Friend request accepted and chat initialized!", Toast.LENGTH_SHORT).show()
                            updateNoRequestsMessage()
                        }
                        .addOnFailureListener {
                            Toast.makeText(this, "Failed to remove friend request", Toast.LENGTH_SHORT).show()
                        }
                }
                .addOnFailureListener {
                    Toast.makeText(this, "Failed to fetch current user's details", Toast.LENGTH_SHORT).show()
                }
        } else {
            // Reject the friend request by removing it from Firestore
            db.collection("users").document(currentUserId).collection("friend_requests")
                .document(request.userId).delete()
                .addOnSuccessListener {
                    friendRequestsList.remove(request)
                    friendRequestsAdapter.notifyDataSetChanged()
                    Toast.makeText(this, "Friend request rejected!", Toast.LENGTH_SHORT).show()
                    updateNoRequestsMessage()
                }
                .addOnFailureListener {
                    Toast.makeText(this, "Failed to remove friend request", Toast.LENGTH_SHORT).show()
                }
        }
    }

    // Updates the visibility of the "no requests" message based on the list size
    private fun updateNoRequestsMessage() {
        if (friendRequestsList.isEmpty()) {
            noRequestsTextView.visibility = TextView.VISIBLE
        } else {
            noRequestsTextView.visibility = TextView.GONE
        }
    }

    // Utility method to generate a unique chat ID for two users
    private fun getChatId(username1: String, username2: String): String {
        val sorted = listOf(username1, username2).sorted().joinToString("_")
        // Generate MD5 hash of the concatenated usernames
        val digest = MessageDigest.getInstance("MD5")
        val hash = digest.digest(sorted.toByteArray())
        val hashString = hash.joinToString("") { "%02x".format(it) }

        return hashString
    }

    // Initializes a chat document in Firestore between two users
    private fun initializeChat(username1: String, username2: String) {
        val id = getChatId(username1, username2)
        Log.d("CHAT_ID_INIT", "Generated chat ID during initialization: $id")
        Log.d("DEBUG_CHAT_ID", "Initializing Chat ID: username1=$username1, username2=$username2")

        // Create the chat document with default values
        val chatInitData = hashMapOf(
            "petName" to "Garry",
            "petType" to "cat",
            "petXp" to 0,
            "lastPet" to Timestamp.now(),
            "lastMessageTime" to Timestamp.now(),
            "users" to listOf(username1, username2)
        )

        db.collection("chats").document(id).set(chatInitData)
            .addOnFailureListener { e ->
                Toast.makeText(this, "Error initializing chat: $e", Toast.LENGTH_SHORT).show()
            }

        // Add an initial message in the chat
        db.collection("chats").document(id).collection("msg")
            .add(hashMapOf(
                "senderId" to "",
                "sendingTime" to Timestamp.now(),
                "content" to "This is the start of our chat"
            ))
    }
}
