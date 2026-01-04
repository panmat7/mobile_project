package com.example.petchat

import android.annotation.SuppressLint
import android.content.Intent
import android.os.Bundle
import android.widget.Button
import android.widget.ImageButton
import android.widget.ImageView
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.squareup.picasso.Picasso

class ProfileActivity : AppCompatActivity() {

    private val auth = FirebaseAuth.getInstance()
    private val db = FirebaseFirestore.getInstance()

    private lateinit var usernameTextView: TextView
    private lateinit var profilePictureImageView: ImageView
    private lateinit var editProfileButton: Button
    private lateinit var friendsButton: Button

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_profile)

        // Initialize UI components
        usernameTextView = findViewById(R.id.usernameTextView)
        profilePictureImageView = findViewById(R.id.profilePictureImageView)
        editProfileButton = findViewById(R.id.editProfileButton)
        friendsButton = findViewById(R.id.friendsButton)

        // Load the user data initially
        loadProfileData()

        // Navigate to EditProfileActivity
        editProfileButton.setOnClickListener {
            val intent = Intent(this, EditProfileActivity::class.java)
            startActivity(intent)
        }

        friendsButton.setOnClickListener {
            val intent = Intent(this, FriendsActivity::class.java)  // Start FriendsActivity
            startActivity(intent)
        }

        val notBtn = findViewById<ImageButton>(R.id.notButton)
        notBtn.setOnClickListener {
            val notIntent = Intent(this, NotActivity::class.java)
            startActivity(notIntent)
            finish()
        }

        val homeBtn = findViewById<ImageButton>(R.id.homeButton)
        homeBtn.setOnClickListener {
            finish()
        }
    }

    override fun onResume() {
        super.onResume()
        // Refresh profile data when returning to ProfileActivity
        loadProfileData()
    }

    @SuppressLint("DiscouragedApi")
    private fun loadProfileData() {
        val userId = auth.currentUser?.uid
        if (userId != null) {
            db.collection("users").document(userId).get()
                .addOnSuccessListener { document ->
                    val username = document.getString("username")
                    val profilePictureName = document.getString("profilePictureName")

                    // Update UI with the fetched data
                    usernameTextView.text = username
                    if (!profilePictureName.isNullOrEmpty()) {
                        val resId = resources.getIdentifier(profilePictureName, "drawable", packageName)
                        if (resId != 0) {
                            profilePictureImageView.setImageResource(resId)
                        } else {
                            profilePictureImageView.setImageResource(R.drawable.ic_profile_placeholder) // Default image
                        }
                    } else {
                        profilePictureImageView.setImageResource(R.drawable.ic_profile_placeholder) // Default image
                    }
                }
        }
    }


}
