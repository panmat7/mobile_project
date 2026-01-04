package com.example.petchat

import android.content.Intent
import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.util.Log
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import com.example.petchat.homeScreen.HomeActivity
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.messaging.FirebaseMessaging

class MainActivity : AppCompatActivity() {

    private var permissionGranted = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        // Ask for notification permission on Android 13+
        askNotificationPermission()

        // Wait until notification permission is granted or denied before navigating
        if (permissionGranted) {
            checkUserAuthentication()

        }
    }

    // Function to check user authentication and load data
    private fun checkUserAuthentication() {
        val auth = FirebaseAuth.getInstance()

        // If the user is logged in, fetch their data
        Handler(Looper.getMainLooper()).postDelayed({
            if (auth.currentUser != null) {
                loadUserDataAndNavigate(auth.currentUser!!.uid)
            } else {
                // User is not logged in, navigate to LoginActivity immediately
                navigateToLogin()
            }
        }, 500)
    }

    // Function to load user data (example from Firestore)
    private fun loadUserDataAndNavigate(userId: String) {
        val db = FirebaseFirestore.getInstance()

        db.collection("users").document(userId).get()
            .addOnSuccessListener { document ->
                if (document != null) {
                    Log.d("MainActivity", "User data loaded: ${document.data}")

                    // Retrieve and save FCM token
                    saveFCMToken()

                    // Navigate to HomeActivity
                    val homeIntent = Intent(this, HomeActivity::class.java)
                    startActivity(homeIntent)
                    finish() // Close MainActivity
                } else {
                    Log.d("MainActivity", "No such document")
                    navigateToLogin()
                }
            }
            .addOnFailureListener { exception ->
                Log.e("MainActivity", "Error getting user data", exception)
                navigateToLogin()
            }
    }

    // Function to navigate to LoginActivity
    private fun navigateToLogin() {
        val loginIntent = Intent(this, LoginActivity::class.java)
        startActivity(loginIntent)
        finish() // Close MainActivity
    }

    private val requestPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        if (isGranted) {
            Log.d("FCM", "Notification permission granted.")
            permissionGranted = true
            checkUserAuthentication() // Proceed to check authentication after permission is granted
        } else {
            Log.d("FCM", "Notification permission denied.")
            permissionGranted = false
            navigateToLogin() // If permission is denied, navigate to login or handle appropriately
        }
    }

    private fun askNotificationPermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) !=
                PackageManager.PERMISSION_GRANTED
            ) {
                requestPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            } else {
                permissionGranted = true
                checkUserAuthentication() // Proceed if permission is already granted
            }
        } else {
            permissionGranted = true
            checkUserAuthentication() // Proceed if running on an older Android version (no permission needed)
        }
    }

    private fun saveFCMToken() {
        FirebaseMessaging.getInstance().token.addOnCompleteListener { task ->
            if (task.isSuccessful) {
                val token = task.result
                Log.d("FCM", "FCM Token: $token")
                val userId = FirebaseAuth.getInstance().currentUser?.uid
                if (userId != null) {
                    val db = FirebaseFirestore.getInstance()
                    val userRef = db.collection("users").document(userId)
                    userRef.update("fcmToken", token)
                        .addOnSuccessListener {
                            Log.d("FCM", "FCM token saved successfully.")
                        }
                        .addOnFailureListener { e ->
                            Log.w("FCM", "Error saving FCM token", e)
                        }
                }
            } else {
                Log.w("FCM", "Fetching FCM token failed", task.exception)
            }
        }
    }
}
