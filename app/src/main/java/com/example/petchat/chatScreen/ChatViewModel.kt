package com.example.petchat.chatScreen

import android.icu.util.Calendar
import java.util.concurrent.TimeUnit
import android.util.Log
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.toObject
import kotlinx.coroutines.tasks.await
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.ListenerRegistration
import com.google.firebase.firestore.Query
import kotlinx.coroutines.launch
import java.security.MessageDigest

//Firestore
val db by lazy {
    FirebaseFirestore.getInstance()
}

//Handling chat's and pet logic communication with firestore
class ChatViewModel: ViewModel() {
    //For message handling
    private val _messages = mutableStateOf<List<Message>>(emptyList())
    private var lastMessageSnapshot: DocumentSnapshot? = null
    private var loadMore = true
    private var lastMessageTime: Timestamp? = null
    val messages: State<List<Message>> = _messages
    var msgListener: ListenerRegistration? = null

    //Hash of chat
    private var hash = ""
    //Username of currently logged in user
    var username = ""

    //Pet information
    val petXp = mutableLongStateOf(0.toLong())
    val petName = mutableStateOf("")
    val petType = mutableStateOf("")
    var lastPet = mutableStateOf(Timestamp.now())
    var petListener: ListenerRegistration? = null
    var petTypes = mutableStateListOf<String>()

    //Gets more messages from firestore
    fun getMessages(limit: Int) {
        //Load more is sat to false when we reach the last message, in order to not send unnecessary requests
        if(!loadMore) {
            return
        }

        viewModelScope.launch {
            val msgs = mutableListOf<Message>()
            try {
                var query = db.collection("chats").document(hash).collection("msg")
                    .orderBy("sendingTime", Query.Direction.DESCENDING)
                    .limit(limit.toLong())

                //If we have a snapshot, load from it to avoid getting too much data
                if(lastMessageSnapshot != null) {
                    query = query.startAfter(lastMessageSnapshot)
                }

                val snapshot = query.get().await()

                if(!snapshot.isEmpty) {
                    //This means that we reached the end and should not continue getting messages
                    if(lastMessageSnapshot == snapshot.documents[snapshot.size() - 1]) {
                        loadMore = false
                    }

                    lastMessageSnapshot = snapshot.documents[snapshot.size() - 1]
                    snapshot.documents.map {
                        val message = it.toObject<Message>()
                        if (message != null) {
                            msgs.add(message)
                        }
                    }
                }
            }
            catch(e: FirebaseFirestoreException) {
                Log.d("CHAT", "Error getting messages: $e")
            }

            _messages.value = (_messages.value + msgs).sortedBy { it.sendingTime }

            //Setting up listener
            //Need to create a new listener each time so that it ends at the correct message
            if(msgListener != null) {
                msgListener?.remove()
            }
            if(lastMessageSnapshot != null) {
                startMsgListening()
            }
        }
    }

    //Creating chat listener that will update with new messages
    private fun startMsgListening() {
        val docRef = db.collection("chats").document(hash).collection("msg")
            .orderBy("sendingTime", Query.Direction.ASCENDING) //Ordering
            .endAt(lastMessageSnapshot) //Getting up to message that we are scrolled up to

        msgListener = docRef.addSnapshotListener { value, e ->
                if(e != null) {
                    Log.e("FIRESTORE", "Message listener error", e)
                    return@addSnapshotListener
                }

                if(value != null && !value.isEmpty) {
                    val items = mutableListOf<Message>()
                    value.documents.forEach {
                        items.add(it.toObject<Message>()!!)
                    }

                    _messages.value = items
                }
            }
    }

    //Setting pet related variables
    fun getPet() {
        viewModelScope.launch {
            val doc = db.collection("chats").document(hash).get().await()
            doc.getString("petName")?.let { petName.value = it }
            doc.getString("petType")?.let { petType.value = it }
            doc.getLong("petXp")?.let { petXp.longValue = it }
            doc.getTimestamp("lastPet")?.let { lastPet.value = it }
            doc.getTimestamp("lastMessageTime")?.let { lastMessageTime = it }

            //From general data get all pet types
            val doc2 = db.collection("resources").document("chat").get().await()
            if(doc2.exists()) {
                val fetched = doc2.get("pets") as? List<String> ?: emptyList()
                petTypes.addAll(fetched)
            }

            //Starting listener
            if(petListener == null) {
                startPetListening()
            }
        }
    }

    //Creates a listener for main chat collection that will update pet info
    private fun startPetListening() {
        db.collection("chats").document(hash)
            .addSnapshotListener { value, e ->
                if(e != null) {
                    Log.e("FIRESTORE", "Pet listener error", e)
                    return@addSnapshotListener
                }

                if(value != null && value.exists()) {
                    value.getString("petName")?.let { petName.value = it }
                    value.getString("petType")?.let { petType.value = it }
                    value.getLong("petXp")?.let { petXp.longValue = it }
                }
            }
    }

    //Sends a message to the database
    fun sendMessage(content: String) {
        if(content == "") {
            return
        }

        val msg = Message(username, Timestamp.now(), content)

        db.collection("chats").document(hash).collection("msg")
            .add(msg)

        lastMessageTime?.let {
            //If not the first message today - only 15 XP for it
            if(isToday(lastMessageTime!!)) {
                updatePetXp(15)
            } else { //First message of the day provides 100 xp
                updatePetXp(100)
                updateMsgTime() //We are only interested in day so we need to update this only once a day
            }
        }
    }

    private fun updatePetXp(value: Long) {
        val docRef = db.collection("chats").document(hash)

        docRef.update(
            "petXp", FieldValue.increment(value)
        )
    }

    fun updateLastPet() {
        if(!overTenMinutesSince()) { //Preventing spam to firestore
            return
        }

        handleDegradation()

        lastPet.value = Timestamp.now()

        db.collection("chats").document(hash)
            .update("lastPet", lastPet.value)
            .addOnFailureListener { e ->
                Log.d("FIRESTORE", "Error updating lastPet: $e")
            }
    }

    private fun handleDegradation() {
        val sinceLast = getDaysSincePet()

        //If only a day inactivity - we return
        if(sinceLast <= 1) {
            return
        }

        //Otherwise we subtract 100XP for each day inactive
        val xpToSubract = 100 * (sinceLast - 1)

        if((petXp.longValue - xpToSubract) > 0) {
            petXp.longValue -= xpToSubract
        } else {
            petXp.longValue = 0
        }

        db.collection("chats").document(hash)
            .update("petXp", petXp.longValue)
            .addOnFailureListener { e ->
                Log.d("FIRESTORE", "Error updating lastPet: $e")
            }
    }

    private fun updateMsgTime() {
        lastMessageTime = Timestamp.now()

        db.collection("chats").document(hash)
            .update("lastMessageTime", lastMessageTime)
            .addOnFailureListener { e ->
                Log.d("FIRESTORE", "Error updating lastPet: $e")
            }
    }

    //Sets a new petname and sends it to firestore
    fun setNewName(newName: String) {
        if(newName == petName.value) {
            return
        }

        petName.value = newName

        db.collection("chats").document(hash)
            .update("petName", petName.value)
            .addOnFailureListener { e ->
                Log.d("FIRESTORE", "Error updating petName: $e")
            }
    }

    //Sets a new pettype and sends it to firestore
    fun setNewType(newType: String) {
        if(newType == "" || newType == petType.value || !petTypes.contains(newType)) {
            return
        }

        petType.value = newType
        db.collection("chats").document(hash)
            .update("petType", petType.value)
            .addOnFailureListener { e ->
                Log.d("FIRESTORE", "Error updating petType: $e")
            }
    }

    //Checks if 10 minutes have passed since lastPet
    private fun overTenMinutesSince(): Boolean {
        val currentTime = System.currentTimeMillis()
        val lastPetTime = lastPet.value.toDate().time

        //10 min in milliseconds
        val tenMinutesInMillis = 10 * 60 * 1000

        return (currentTime - lastPetTime) >= tenMinutesInMillis
    }

    private fun getDaysSincePet(): Long {
        val currentTime = System.currentTimeMillis()
        val lastPetTime = lastPet.value.toDate().time

        // Calculate the difference in milliseconds
        val diffInMillis = currentTime - lastPetTime

        // Convert milliseconds to days
        return TimeUnit.MILLISECONDS.toDays(diffInMillis)
    }

    fun setHashValue(sender: String, receiver: String) {
        Log.d("S", sender)
        Log.d("R", receiver)
        this.hash = getChatId(sender, receiver)
    }

    fun setSender(username: String) {
        this.username = username
    }

    private fun getChatId(username1: String, username2: String): String {
        val sorted = listOf(username1, username2).sorted().joinToString("_")
        //generating hash
        val digest = MessageDigest.getInstance("MD5")
        val hash = digest.digest(sorted.toByteArray())
        val hashString = hash.joinToString("") { "%02x".format(it) }

        return hashString
    }

    //Checks if a timestamp is from today
    private fun isToday(timestamp: Timestamp): Boolean {
        val start = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis

        val end = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 23)
            set(Calendar.MINUTE, 59)
            set(Calendar.SECOND, 59)
            set(Calendar.MILLISECOND, 999)
        }.timeInMillis

        val timestampMillis = timestamp.toDate().time

        return timestampMillis in start..end
    }
}


