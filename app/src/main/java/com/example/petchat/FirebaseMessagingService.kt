package com.example.petchat

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.graphics.BitmapFactory
import android.util.Log
import androidx.core.app.NotificationCompat
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage

class FirebaseMessagingService : FirebaseMessagingService() {

    override fun onMessageReceived(remoteMessage: RemoteMessage) {
        super.onMessageReceived(remoteMessage)

        Log.d("FCM", "Message from: ${remoteMessage.from}")
        remoteMessage.notification?.let {
            val title = it.title ?: "PetChat"
            val body = it.body ?: "Message Received"
            Log.d("FCM", "Notification Payload - Title: $title, Body: $body")
            showNotification(title, body)
        }

        if (remoteMessage.data.isNotEmpty()) {
            Log.d("FCM", "Data Payload: ${remoteMessage.data}")
        }
    }

    override fun onNewToken(token: String) {
        super.onNewToken(token)
        Log.d("FCM", "New token: $token")

        val userId = FirebaseAuth.getInstance().currentUser?.uid
        if (userId != null) {
            // Get the Firestore instance
            val db = FirebaseFirestore.getInstance()

            // Reference to the user's document in the 'users' collection
            val userRef = db.collection("users").document(userId)

            // Save or update the token in the 'fcmToken' field
            userRef.update("fcmToken", token)
                .addOnSuccessListener {
                    Log.d("FCM", "FCM token updated in Firestore")
                }
                .addOnFailureListener { e ->
                    Log.w("FCM", "Error updating FCM token", e)
                }
        }
    }

    private fun showNotification(title: String, message: String) {
        val channelId = "default_channel"
        val notificationManager =
            getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

        // Create a notification channel (API 26+)
        val channel = NotificationChannel(
            channelId,
            "Default Channel",
            NotificationManager.IMPORTANCE_HIGH
        )
        notificationManager.createNotificationChannel(channel)

        val intent = Intent(this, MainActivity::class.java)
        intent.flags = Intent.FLAG_ACTIVITY_CLEAR_TOP
        val pendingIntent = PendingIntent.getActivity(
            this, 0, intent,
            PendingIntent.FLAG_ONE_SHOT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(this, channelId)
            .setContentTitle(title)
            .setContentText(message)
            .setSmallIcon(R.drawable.pet_chat_logo)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .setLargeIcon(BitmapFactory.decodeResource(resources, R.drawable.pet_chat_logo))
            .build()

        notificationManager.notify(0, notification)
    }

}
