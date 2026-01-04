package com.example.petchat.chatScreen

import com.google.firebase.Timestamp

class Message {
    var senderId:String
    var sendingTime:Timestamp
    var content:String

    constructor() {
        senderId = ""
        sendingTime = Timestamp.now()
        content = ""
    }

    constructor(senderId:String, sendingTime:Timestamp, content:String) {
        this.senderId = senderId
        this.sendingTime = sendingTime
        this.content = content
    }
}