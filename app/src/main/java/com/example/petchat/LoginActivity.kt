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

class LoginActivity : AppCompatActivity() {

    private lateinit var auth: FirebaseAuth  // Firebase Authentication instance
    private val db = FirebaseFirestore.getInstance()  // Firestore instance

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_login)

        // Initialize Firebase Auth
        auth = FirebaseAuth.getInstance()

        // Find the views from the layout
        val emailEditText = findViewById<EditText>(R.id.emailEditText) // Input field for email or username
        val passwordEditText = findViewById<EditText>(R.id.passwordEditText) // Input field for password
        val loginButton = findViewById<Button>(R.id.loginButton) // Button to log in
        val signupButton = findViewById<Button>(R.id.signupButton) // Button to navigate to sign-up screen

        // Set up the login button click listener
        loginButton.setOnClickListener {
            val identifier = emailEditText.text.toString()
            val password = passwordEditText.text.toString()

            if (identifier.isNotEmpty() && password.isNotEmpty()) {
                loginUser(identifier, password) // Authenticate the user
            } else {
                // Show a message if fields are empty
                Toast.makeText(this, "Please enter email and password", Toast.LENGTH_SHORT).show()
            }
        }

        // Set up the sign-up button click listener
        signupButton.setOnClickListener {
            // Navigate to SignupActivity
            val intent = Intent(this, SignupActivity::class.java)
            startActivity(intent)
        }
    }

    // Function to log in the user
    private fun loginUser(identifier: String, password: String) {
        if (identifier.contains("@")) {
            // Identifier is an email
            auth.signInWithEmailAndPassword(identifier, password)
                .addOnCompleteListener(this) { task ->
                    if (task.isSuccessful) {
                        goToHomePage() // Navigate to the home screen on successful login
                    } else {
                        displayLoginError(task.exception) // Show error message on failure
                    }
                }
        } else {
            // Identifier is a username
            db.collection("users").whereEqualTo("username", identifier).get()
                .addOnSuccessListener { documents ->
                    if (!documents.isEmpty) {
                        // Retrieve the email associated with the username
                        val email = documents.documents[0].getString("email")
                        if (email != null) {
                            auth.signInWithEmailAndPassword(email, password)
                                .addOnCompleteListener(this) { task ->
                                    if (task.isSuccessful) {
                                        goToHomePage()
                                    } else {
                                        displayLoginError(task.exception)
                                    }
                                }
                        } else {
                            Toast.makeText(this, "Error retrieving email", Toast.LENGTH_SHORT).show()
                        }
                    } else {
                        Toast.makeText(this, "Username not found", Toast.LENGTH_SHORT).show()
                    }
                }
                .addOnFailureListener { e ->
                    // Log and show an error message if querying fails
                    Log.w("Login", "Error querying username", e)
                }
        }
    }

    // Function to navigate to the home page
    private fun goToHomePage() {
        val intent = Intent(this, HomeActivity::class.java)
        intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK // Clear back stack
        startActivity(intent)
        finish() // End the current activity
    }

    // Function to display login errors
    private fun displayLoginError(exception: Exception?) {
        Log.w("Login", "signInWithEmail:failure", exception) // Log the error
        Toast.makeText(this, "Authentication failed: ${exception?.message}", Toast.LENGTH_SHORT).show()
    }
}
