package com.example.petchat

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import com.example.petchat.chatScreen.ChatScreen

class ChatActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        //get the extras from the clicked home item and start a chat screen with the corresponding chat
        setContent {
            val user1 = intent.getStringExtra("user1")!!
            val user2 = intent.getStringExtra("user2")!!

            val chat = ChatScreen(user1, user2)
            chat.ChatScreenUI(this)

        }
    }
}