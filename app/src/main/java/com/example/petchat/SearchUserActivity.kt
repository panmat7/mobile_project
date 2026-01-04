package com.example.petchat

import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.widget.EditText
import android.widget.ListView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore

class SearchUserActivity : AppCompatActivity() {

    // Firebase instances for authentication and Firestore
    private val auth = FirebaseAuth.getInstance()
    private val db = FirebaseFirestore.getInstance()

    // UI components
    private lateinit var searchEditText: EditText
    private lateinit var listView: ListView

    // Adapter for displaying users
    private lateinit var searchUserAdapter: SearchUserAdapter
    private val userList = mutableListOf<User>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_search_user)

        // Initialize UI components
        searchEditText = findViewById(R.id.searchEditText)
        listView = findViewById(R.id.listView)

        // Set up the adapter for the user list
        searchUserAdapter = SearchUserAdapter(this, userList)
        listView.adapter = searchUserAdapter

        // Add a text watcher to the search input
        searchEditText.addTextChangedListener(object : TextWatcher {
            override fun afterTextChanged(s: Editable?) {}

            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}

            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                searchUsers(s.toString()) // Search for users whenever the text changes
            }
        })
    }

    // Function to search for users in Firestore
    private fun searchUsers(query: String) {
        if (query.isEmpty()) {
            // Clear the list if the search query is empty
            userList.clear()
            searchUserAdapter.notifyDataSetChanged()
            return
        }

        val currentUserId = auth.currentUser?.uid ?: return // Get the current user's ID

        // Query Firestore for users matching the search term
        db.collection("users")
            .whereGreaterThanOrEqualTo("username", query) // Match usernames that start with the query
            .whereLessThanOrEqualTo("username", query + '\uf8ff') // Include all strings starting with the query
            .get()
            .addOnSuccessListener { documents ->
                userList.clear() // Clear the current list to reload

                // Iterate through the results
                for (document in documents) {
                    val userId = document.id
                    val username = document.getString("username") ?: "Unknown User"

                    // Exclude the current user from the results
                    if (userId != currentUserId) {
                        val profilePictureName = document.getString("profilePictureName") ?: ""
                        val user = User(userId, username, profilePictureName)
                        userList.add(user) // Add the user to the list
                    }
                }

                // Notify the adapter of data changes
                searchUserAdapter.notifyDataSetChanged()
            }
            .addOnFailureListener { e ->
                // Show an error message if the query fails
                Toast.makeText(this, "Error searching: ${e.message}", Toast.LENGTH_SHORT).show()
            }
    }
}
