package com.example.petchat

import android.content.Intent
import android.os.Bundle
import android.util.Log
import android.widget.Button
import android.widget.EditText
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.example.petchat.homeScreen.HomeActivity
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore

class SignupActivity : AppCompatActivity() {

    private lateinit var auth: FirebaseAuth // Firebase Authentication instance for user sign-up
    private val db = FirebaseFirestore.getInstance() // Firestore database instance

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_signup)

        auth = FirebaseAuth.getInstance()

        val emailEditText = findViewById<EditText>(R.id.emailEditText) // EditText for email input
        val passwordEditText = findViewById<EditText>(R.id.passwordEditText) // EditText for password input
        val usernameEditText = findViewById<EditText>(R.id.usernameEditText) // EditText for username input
        val signupButton = findViewById<Button>(R.id.signupButton) // Button to trigger sign-up process

        signupButton.setOnClickListener {
            // Get values from input fields
            val email = emailEditText.text.toString()
            val password = passwordEditText.text.toString()
            val username = usernameEditText.text.toString()

            // Check if all fields are filled
            if (email.isNotEmpty() && password.isNotEmpty() && username.isNotEmpty()) {
                checkUsernameUniqueAndCreateUser(username, email, password) // Check if username is unique and then create user
            } else {
                Toast.makeText(this, "Please fill in all fields", Toast.LENGTH_SHORT).show() // Show error message if fields are empty
            }
        }
    }

    // Checks if the provided username is unique in Firestore before creating the user
    private fun checkUsernameUniqueAndCreateUser(username: String, email: String, password: String) {
        db.collection("users").whereEqualTo("username", username).get() // Query Firestore for existing usernames
            .addOnSuccessListener { documents ->
                if (documents.isEmpty) {
                    // If username is unique, proceed to create user
                    createUser(username, email, password)
                } else {
                    Toast.makeText(this, "Username already taken. Please choose another.", Toast.LENGTH_SHORT).show() // Show error if username exists
                }
            }
            .addOnFailureListener { e ->
                Log.w("Signup", "Error checking username", e) // Log failure if querying username fails
            }
    }

    // Creates the user with the provided email, password, and username
    private fun createUser(username: String, email: String, password: String) {
        auth.createUserWithEmailAndPassword(email, password) // Create user with Firebase Authentication
            .addOnCompleteListener(this) { task ->
                if (task.isSuccessful) {
                    val userId = auth.currentUser?.uid // Get the newly created user's ID
                    if (userId != null) {
                        // Save the user's profile information in Firestore
                        val user = hashMapOf(
                            "username" to username,
                            "email" to email,
                            "friends" to emptyList<String>()  // Initialize with an empty friend list
                        )
                        db.collection("users").document(userId).set(user) // Save the user document in Firestore
                            .addOnSuccessListener {
                                Log.d("Signup", "User profile created in Firestore")
                                // Redirect to HomeActivity upon successful sign-up
                                val intent = Intent(this, HomeActivity::class.java)
                                intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
                                startActivity(intent)
                                finish() // Close the sign-up screen
                            }
                            .addOnFailureListener { e ->
                                Log.w("Signup", "Error saving user profile", e) // Log failure if saving user data fails
                            }
                    }
                } else {
                    Log.w("Signup", "createUserWithEmail:failure", task.exception)
                    Toast.makeText(this, "Sign-up failed: ${task.exception?.message}", Toast.LENGTH_SHORT).show() // Show error message if sign-up fails
                }
            }
    }
}
