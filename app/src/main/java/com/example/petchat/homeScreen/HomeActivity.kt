package com.example.petchat.homeScreen

import android.annotation.SuppressLint
import android.content.Intent
import android.os.Bundle
import android.util.Log
import android.widget.ImageButton
import androidx.activity.ComponentActivity
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.petchat.ChatActivity
import com.example.petchat.NotActivity
import com.example.petchat.ProfileActivity
import com.example.petchat.R
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.DocumentChange
import com.google.firebase.firestore.EventListener
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.QuerySnapshot
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await

class HomeActivity : ComponentActivity() {

    private lateinit var recyclerView: RecyclerView
    private lateinit var chatList: ArrayList<HomeItem>
    private lateinit var homeAdapter: HomeAdapter
    private val db = FirebaseFirestore.getInstance()
    private val auth = FirebaseAuth.getInstance()
    private val currentUid = auth.currentUser?.uid
    private var currentUsn : String = ""


    override fun onCreate(savedInstanceState: Bundle?) {
        //get the name of the current user
        lifecycleScope.launch  {
            currentUsn = getUsername()
        }

        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_home)

        recyclerView = findViewById(R.id.chatlist)

        setActionBar(findViewById(R.id.topbar))

        //create layoutmanager for the recyclerview
        recyclerView.layoutManager = LinearLayoutManager(this)

        chatList = arrayListOf()

        //create homeadapter for the recyclerview
        homeAdapter = HomeAdapter(chatList, this)
        recyclerView.adapter = homeAdapter


        //define on click function for recycler view items:
        //start chat activity with usernames as extras
        homeAdapter.onItemClick = {
            if(it.thisUser != null && it.thatUser != null) {
                val chatIntent = Intent(this, ChatActivity::class.java)
                chatIntent.putExtra("user1", it.thisUser)
                chatIntent.putExtra("user2", it.thatUser)
                startActivity(chatIntent)
            }
        }

        //profile page nav button -> start profile activity
        val profileBtn = findViewById<ImageButton>(R.id.profileButton)
        profileBtn.setOnClickListener {
            val profileIntent = Intent(this, ProfileActivity::class.java)
            startActivity(profileIntent)
        }

        //notification page nav button -> start notifications activity
        val notBtn = findViewById<ImageButton>(R.id.notButton)
        notBtn.setOnClickListener {
            val notIntent = Intent(this, NotActivity::class.java)
            startActivity(notIntent)
        }

        eventChangeListener()
    }

    // Listener that listens to changes in the database
    private fun eventChangeListener(){
        if(currentUid != null) {
            db.collection("users").document(currentUid).collection("friends")
                .whereEqualTo("status", "accepted")
                .addSnapshotListener(object: EventListener<QuerySnapshot>{

                    //When something happens:
                    @SuppressLint("NotifyDataSetChanged")
                    override fun onEvent(
                        value: QuerySnapshot?,
                        error: FirebaseFirestoreException?

                    ) {

                        if(error != null){
                            Log.e("firestore error", error.message.toString())
                            return
                        }

                        //for every change in the database:
                        for (dc: DocumentChange in value?.documentChanges!!) {

                            //if a document is added, add homeitem object to chatlist
                            if (dc.type == DocumentChange.Type.ADDED) {

                                val name = dc.document.getString("username")
                                val pfp = dc.document.getString("profilePictureName")

                                //check that the user's name and profile picture exists
                                //if the profile picture does not, set it to the placeholder
                                if (name != null) {
                                    if (pfp != null) {
                                        chatList.add(HomeItem(currentUsn, pfp, name))
                                    } else {
                                        chatList.add(
                                            HomeItem(
                                                currentUsn,
                                                "ic_profile_placeholder",
                                                name
                                            )
                                        )
                                    }
                                }

                                //if a document is removed, find the user in the list and remove it
                            } else if (dc.type == DocumentChange.Type.REMOVED) {
                                val deletedUser = dc.document.getString("username")
                                chatList.forEach { user ->
                                    if (user.thatUser == deletedUser) {
                                        chatList.remove(user)
                                    }
                                }

                                //if a document is modified, update the modified user
                            } else if (dc.type == DocumentChange.Type.MODIFIED) {
                                val modifiedUsn = dc.document.getString("username")
                                val modifiedPfp = dc.document.getString("profilePictureName")
                                chatList.forEach { user ->
                                    if (user.thatUser == modifiedUsn) {
                                        user.thatUser = modifiedUsn
                                        user.profilePictureName = modifiedPfp
                                    }
                                }
                            }
                        }
                        homeAdapter.notifyDataSetChanged()
                    }
                })
        }
    }

    //use the auth user id to get the name of the user
    private suspend fun getUsername(): String {
        if (currentUid != null) {
            val doc = db.collection("users").document(currentUid).get().await()
            doc.getString("username")?.let { return it }
        }

        return ""
    }

    }


