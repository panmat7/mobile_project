package com.example.petchat

import android.content.Intent
import android.os.Bundle
import android.widget.*
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import com.google.firebase.auth.EmailAuthProvider
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore

class EditProfileActivity : AppCompatActivity() {

    // Firebase Authentication and Firestore database instances
    private val auth = FirebaseAuth.getInstance()
    private val db = FirebaseFirestore.getInstance()

    // UI components
    private lateinit var editUsernameEditText: EditText
    private lateinit var editPasswordEditText: EditText
    private lateinit var editProfilePictureImageView: ImageView
    private lateinit var changeProfilePictureButton: Button
    private lateinit var saveProfileChangesButton: Button
    private lateinit var logoutButton: Button

    // Predefined profile picture options
    private val presetImages = listOf(
        R.drawable.profile_image_1,
        R.drawable.profile_image_2,
        R.drawable.profile_image_3,
        R.drawable.profile_image_4,
        R.drawable.profile_image_5,
        R.drawable.profile_image_6,
        R.drawable.profile_image_7,
        R.drawable.profile_image_8,
        R.drawable.profile_image_9,
        R.drawable.profile_image_10
    )

    // Variable to hold the selected profile picture resource ID
    private var selectedImage: Int? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_edit_profile)

        // Initialize UI components
        editUsernameEditText = findViewById(R.id.editUsernameEditText)
        editPasswordEditText = findViewById(R.id.editPasswordEditText)
        editProfilePictureImageView = findViewById(R.id.editProfilePictureImageView)
        changeProfilePictureButton = findViewById(R.id.changeProfilePictureButton)
        saveProfileChangesButton = findViewById(R.id.saveProfileChangesButton)
        logoutButton = findViewById(R.id.logoutButton)

        // Load user profile data from Firestore
        loadProfileData()

        // Handle profile picture change button click
        changeProfilePictureButton.setOnClickListener {
            showImageSelectionDialog()
        }

        // Handle save button click to save profile changes
        saveProfileChangesButton.setOnClickListener {
            val username = editUsernameEditText.text.toString()
            val password = editPasswordEditText.text.toString()
            if (username.isNotEmpty() && password.isNotEmpty()) {
                verifyPasswordAndSaveChanges(username, password)
            } else {
                Toast.makeText(this, "Please enter username and password", Toast.LENGTH_SHORT).show()
            }
        }

        // Handle back button click to finish the activity
        findViewById<Button>(R.id.backButton).setOnClickListener {
            finish()
        }

        // Handle logout button click to sign out the user
        logoutButton.setOnClickListener {
            logout()
        }
    }

    // Load user profile data from Firestore
    private fun loadProfileData() {
        val userId = auth.currentUser?.uid
        if (userId != null) {
            db.collection("users").document(userId).get()
                .addOnSuccessListener { document ->
                    // Set username in the EditText field
                    editUsernameEditText.setText(document.getString("username") ?: "")
                    // Load profile picture if available
                    val profilePictureName = document.getString("profilePictureName")
                    profilePictureName?.let {
                        val resId = resources.getIdentifier(it, "drawable", packageName)
                        editProfilePictureImageView.setImageResource(resId)
                    }
                }
        }
    }

    // Show a dialog to select a profile picture
    private fun showImageSelectionDialog() {
        val dialogView = layoutInflater.inflate(R.layout.image_selection_dialog, null)
        val imageGrid: GridView = dialogView.findViewById(R.id.imageGrid)
        val adapter = ImageGridAdapter(this, presetImages)
        imageGrid.adapter = adapter

        // Create and show the selection dialog
        val dialog = AlertDialog.Builder(this)
            .setTitle("Select a Profile Picture")
            .setView(dialogView)
            .create()

        // Handle image selection
        imageGrid.setOnItemClickListener { _, _, position, _ ->
            selectedImage = presetImages[position]
            editProfilePictureImageView.setImageResource(selectedImage!!)
            dialog.dismiss()
        }

        dialog.show()
    }

    // Verify the user's password before saving changes
    private fun verifyPasswordAndSaveChanges(username: String, password: String) {
        val user = auth.currentUser
        if (user != null && user.email != null) {
            val credential = EmailAuthProvider.getCredential(user.email!!, password)
            // Reauthenticate the user
            user.reauthenticate(credential)
                .addOnCompleteListener { task ->
                    if (task.isSuccessful) {
                        // Check if the username is available before saving
                        checkUsernameAvailabilityAndSave(username)
                    } else {
                        Toast.makeText(this, "Incorrect password", Toast.LENGTH_SHORT).show()
                    }
                }
        }
    }

    // Check if the new username is available and save the changes
    private fun checkUsernameAvailabilityAndSave(username: String) {
        val userId = auth.currentUser?.uid
        if (userId != null) {
            db.collection("users").document(userId).get()
                .addOnSuccessListener { document ->
                    val currentUsername = document.getString("username")
                    if (username == currentUsername) {
                        // Username hasn't changed, save directly
                        saveProfileChanges(username)
                    } else {
                        // Check if the new username already exists
                        db.collection("users").whereEqualTo("username", username).get()
                            .addOnSuccessListener { querySnapshot ->
                                if (querySnapshot.isEmpty) {
                                    saveProfileChanges(username)
                                } else {
                                    Toast.makeText(this, "Username already taken.", Toast.LENGTH_SHORT).show()
                                }
                            }
                    }
                }
        }
    }

    // Save the updated profile data to Firestore
    private fun saveProfileChanges(username: String) {
        val profilePictureName = selectedImage?.let { "profile_image_${presetImages.indexOf(it) + 1}" }
        updateFirestore(username, profilePictureName)
    }

    // Update the user's data in Firestore
    private fun updateFirestore(username: String, profilePictureName: String?) {
        val userId = auth.currentUser?.uid
        if (userId != null) {
            val updates = mutableMapOf<String, Any>("username" to username)
            profilePictureName?.let { updates["profilePictureName"] = it }
            db.collection("users").document(userId).update(updates)
                .addOnSuccessListener {
                    Toast.makeText(this, "Profile updated successfully.", Toast.LENGTH_SHORT).show()
                    finish()
                }
        }
    }

    // Log the user out and redirect to the login activity
    private fun logout() {
        auth.signOut()
        val intent = Intent(this, LoginActivity::class.java)
        intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        startActivity(intent)
        finish()
    }
}
