package com.example.petchat.chatScreen

import android.app.Activity
import android.icu.text.SimpleDateFormat
import android.util.Log
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Send
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.Scaffold
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.AbsoluteAlignment
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.painter.BitmapPainter
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.colorResource
import androidx.compose.ui.res.imageResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.sp
import com.example.petchat.ChatActivity
import com.example.petchat.R
import com.google.firebase.Timestamp
import java.util.concurrent.TimeUnit
import kotlin.math.floor
import kotlin.math.round
import kotlin.math.sqrt


class ChatScreen(sender: String, private val receiver: String, private val chatViewModel: ChatViewModel = ChatViewModel()) {
    //Initializing viewmodel values
    init {
        chatViewModel.setSender(sender)
        chatViewModel.setHashValue(sender, receiver)
        chatViewModel.getPet()
    }

    @Composable
    fun ChatScreenUI(chatActivity: ChatActivity) {
        //Removing listeners upon disposing
        DisposableEffect(Unit) {
            onDispose {
                chatViewModel.msgListener?.remove()
                chatViewModel.petListener?.remove()
            }
        }

        Scaffold {
                innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(colorResource(R.color.background))
            ) {
                Column(
                    modifier = Modifier
                        .padding(innerPadding)
                        .padding(WindowInsets.statusBars.asPaddingValues())
                        .fillMaxSize()
                        .background(colorResource(R.color.background))
                ) {
                    TopBar(chatViewModel, receiver, chatActivity)
                    Messages(
                        chatViewModel,
                        Modifier
                            .weight(1f)
                            .padding(8.dp)
                            .fillMaxSize(),
                    )
                    InputField(chatViewModel)
                }
            }
        }
    }
}

@Composable
fun TopBar(chatViewModel: ChatViewModel, name: String, chatActivity: ChatActivity) {
    var barSize by remember { mutableStateOf(90.dp) }
    var showPet by remember { mutableStateOf(false) }

    val xp by chatViewModel.petXp

    val context = LocalContext.current //Used when closing

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(barSize)
            .background(colorResource(R.color.bar))
    ) {
        Column {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                //Return button
                Button(
                    colors = ButtonDefaults.buttonColors(containerColor = colorResource(R.color.button)),
                    onClick = {chatActivity.finish()}) {
                    Icon(
                        imageVector = Icons.Filled.ArrowBack,
                        contentDescription = "Go back icon",
                        tint = Color.White
                    )
                }
                //Chatter name
                Text(
                    text = name,
                    fontSize = 30.sp,
                    fontFamily = FontFamily.Monospace,
                    textAlign = TextAlign.Center,
                    color = colorResource(R.color.text),
                )
                //Pet level
                Text(
                    text = (calculateLevel(xp)).toString(),
                    fontSize = 30.sp,
                    fontFamily = FontFamily.Monospace,
                    textAlign = TextAlign.Center,
                    color = colorResource(R.color.text),
                )
            }

            //Drawing pet menu if the bar is expanded
            if(showPet) {
                Column(
                    modifier = Modifier.fillMaxSize(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Spacer(modifier = Modifier.height(10.dp))

                    Box {
                        PetWindow(chatViewModel, calculateLevel(xp))
                        CircularProgressIndicator(
                            progress = (calculateLevelProgress(xp) / 100).toFloat(),
                            modifier = Modifier
                                .size(300.dp)
                                .align(Alignment.Center)
                        )
                    }


                    Spacer(modifier = Modifier.height(10.dp))
                }

            }
        }

        //Show pet button
        Button(
            onClick = {
                //Changing box height
                barSize = if (barSize == 90.dp) 440.dp else 90.dp
                showPet = !showPet
            },
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.BottomCenter)
                .height(24.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = Color.Transparent,
                contentColor = Color.DarkGray,
                disabledContentColor = Color.Gray,
                disabledContainerColor = Color.Transparent
            ),
            contentPadding = PaddingValues(0.dp)
        ) {
            Icon(
                imageVector = if(!showPet) Icons.Filled.KeyboardArrowDown else Icons.Filled.KeyboardArrowUp,
                contentDescription = "Open pet menu",
                tint = Color.LightGray,
                modifier = Modifier.height(24.dp)
            )
        }
    }
}


@Composable
fun PetWindow(chatViewModel: ChatViewModel, level: Int) {
    val petType by chatViewModel.petType
    val petName by chatViewModel.petName
    val lastPet by chatViewModel.lastPet

    var drawResPet: Int

    var changeName by remember { mutableStateOf(false) }
    var changeType by remember { mutableStateOf(false) }

    //Choosing which pet to draw
    if(petType != "") {
        drawResPet = when {
            level == 0 -> R.drawable.stage0
            level < 7 -> {
                val name = petType.lowercase() + "_stage1"
                Log.d("d", name)
                val context = LocalContext.current
                context.resources.getIdentifier(
                    name,
                    "drawable",
                    context.packageName
                )
            }
            else -> {
                val name = petType.lowercase() + "_stage2"
                Log.d("d", name)
                val context = LocalContext.current
                context.resources.getIdentifier(
                    name,
                    "drawable",
                    context.packageName
                )
            }
        }
    } else { //Defaulting to egg
        drawResPet = R.drawable.stage0
    }

    Column(
        modifier = Modifier
            .height(400.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        //Name
        Text(
            text = petName,
            textAlign = TextAlign.Center,
            fontSize = 20.sp,
            color = colorResource(R.color.text),
            modifier = Modifier.clickable {
                changeName = true
            }
        )
        //Pet image
        val colorMatrix = ColorMatrix()

        //If not pet in over a day, make the pet look slightly darker
        if(daysSince(lastPet) >= 1) {
            colorMatrix.apply {
                setToScale(0.8f, 0.8f, 0.8f, 1f)
            }
        }
        //Double effect for longer inactivity
        if(daysSince(lastPet) >= 5) {
            colorMatrix.apply {
                setToScale(0.8f, 0.8f, 0.8f, 1f)
            }
        }

        //Petting animation
        var shake by remember { mutableStateOf(false) }
        val shakeAnimation by animateFloatAsState(
            targetValue = if (shake) 10f else 0f,
            animationSpec = tween(
                durationMillis = 100,
                easing = FastOutSlowInEasing
            ), label = "Pet shake animation"
        )

        if(changeName) {
            ChangePetName(chatViewModel) { changeName = false }
        }

        if(changeType) {
            ChangePetType(chatViewModel) { changeType = false }
        }

        //Using a bitmappainter + filterquality for sharper pixel art
        val bitmap = ImageBitmap.imageResource(drawResPet)

        Image(
            painter = BitmapPainter(bitmap, filterQuality = FilterQuality.None),
            contentDescription = "Chat pet",
            colorFilter = ColorFilter.colorMatrix(colorMatrix),
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(Unit) {
                    detectTapGestures(
                        onPress = {
                            //Start and stop animation
                            shake = true
                            kotlinx.coroutines.delay(110)
                            shake = false
                            chatViewModel.updateLastPet()
                        },
                        onLongPress = { //Showing th dialogue box
                            changeType = true
                        }
                    )
                }
                .graphicsLayer(
                    translationX = shakeAnimation
                )
        )
    }
}

@Composable
fun ChangePetName(chatViewModel: ChatViewModel, onDismiss: () -> Unit) {
    var newName by remember { mutableStateOf("") }

    //Creating a dialogue box
    AlertDialog(
        containerColor = colorResource(R.color.bar),
        onDismissRequest = { onDismiss() },
        title = { Text("Change pet name") },
        text = {
            Column {
                Text(
                    text = "Enter new name, which must be at least 3 letter in length",
                    color = colorResource(R.color.text)
                )
                Spacer(modifier = Modifier.height(6.dp))
                TextField(
                    value = newName,
                    onValueChange = { newName = it },
                    placeholder = { Text("Type here") },
                    singleLine = true,
                )
            }
        },
        confirmButton = {
            Button(
                colors = ButtonDefaults.buttonColors(containerColor = colorResource(R.color.button)),
                onClick = {
                    chatViewModel.setNewName(newName)
                    onDismiss()
                },
                enabled = newName.length >= 3
            ) {
                Text(text = "Confirm", color = colorResource(R.color.text))
            }
        },
        dismissButton = {
            Button (
                colors = ButtonDefaults.buttonColors(containerColor = colorResource(R.color.button)),
                onClick = { onDismiss() }
            ) {
                Text(text = "Cancel", color = colorResource(R.color.text))
            }
        }
    )
}

@Composable
fun ChangePetType(chatViewModel: ChatViewModel, onDismiss: () -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    var selected by remember { mutableStateOf(chatViewModel.petType.value) }

    //Creating a dialogue box
    AlertDialog(
        containerColor = colorResource(R.color.bar),
        onDismissRequest = { onDismiss() },
        title = { Text("Change pet type") },
        text = {
            Column () {
                Text(
                    text = "Choose one of the following",
                    color = colorResource(R.color.text)
                )
                Box {
                    Button(onClick = { expanded = !expanded }) {
                        Text(selected)
                    }
                    //Drawing all pet types options
                    DropdownMenu(
                        expanded = expanded,
                        onDismissRequest = { expanded = false }
                    ) {
                        chatViewModel.petTypes.forEach { type ->
                            DropdownMenuItem(
                                text = { Text(type) },
                                onClick = {
                                    selected = type
                                    expanded = false
                                }
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                colors = ButtonDefaults.buttonColors(containerColor = colorResource(R.color.button)),
                onClick = {
                    chatViewModel.setNewType(selected)
                    onDismiss()
                },
                enabled = selected != chatViewModel.petType.value
            ) {
                Text(text = "Confirm", color = colorResource(R.color.text))
            }
        },
        dismissButton = {
            Button (
                colors = ButtonDefaults.buttonColors(containerColor = colorResource(R.color.button)),
                onClick = { onDismiss() }
            ) {
                Text(text = "Cancel", color = colorResource(R.color.text))
            }
        }
    )
}

@Composable
fun Messages(chatViewModel: ChatViewModel, modifier: Modifier) {
    //Scroll state
    val scrollState = rememberLazyListState()
    val isAtTop = !scrollState.canScrollBackward

    //Messages
    val messages by chatViewModel.messages
    val limit = 20 //How many messages to get from the database at a time

    // Scroll to the bottom when new messages are added
    LaunchedEffect(messages.size) {
        if (messages.isNotEmpty()) {
            scrollState.animateScrollToItem(messages.size - 1)
        }
    }

    val username = chatViewModel.username

    var isFetching = false

    //If reached top we get more messages
    LaunchedEffect(isAtTop) {
        if(isAtTop && !isFetching) {
            isFetching = true //Ensuring that messages are not fetched two times
            chatViewModel.getMessages(limit)
            isFetching = false
        }
    }

    LazyColumn(
        state = scrollState,
        modifier = modifier
    ) {
        items(messages) { message ->
            if (message.senderId != username) {
                // Align messages sent to the user to left
                Row( //Wrapping into row to set arrangement
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Start
                ) {
                    MessageBox(
                        message.content,
                        message.sendingTime,
                        Modifier
                            .padding(end = 16.dp)
                            .clip(
                                RoundedCornerShape(
                                    topStart = 12.dp,
                                    topEnd = 12.dp,
                                    bottomEnd = 12.dp
                                )
                            ),
                        true
                    )
                }
            } else {
                // Align messages from others to the end (right)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    MessageBox(
                        message.content,
                        message.sendingTime,
                        Modifier
                            .padding(start = 16.dp)
                            .clip(
                                RoundedCornerShape(
                                    topStart = 12.dp,
                                    topEnd = 12.dp,
                                    bottomStart = 12.dp
                                )
                            ),
                        false
                    )
                }
            }
            Spacer(modifier = Modifier.height(5.dp))
        }
    }
}

@Composable
fun MessageBox(content: String, timeSent: Timestamp, modifier: Modifier, left: Boolean) {
    var viewDate by remember { mutableStateOf(false) }
    //Setting absolute alignment so that messages keep to their side no matter what
    Column(horizontalAlignment = if(left) AbsoluteAlignment.Left else AbsoluteAlignment.Right) {
        Box(
            modifier = modifier
                .background(Color(red = 69, green = 69, blue = 112))
                .padding(8.dp)
                .clickable { viewDate = !viewDate }
        ) {
            Text(text = content, color = colorResource(R.color.text), fontSize = 16.sp)
        }
        //Viewing the sending date of the message
        if(viewDate) {
            Box(modifier = Modifier.padding(start = 8.dp)) {
                Text(text = toDateString(timeSent), color = Color.Gray, fontSize = 11.sp)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun InputField(chatViewModel: ChatViewModel, modifier: Modifier = Modifier) {
    var userInput by remember { mutableStateOf("") } //Listening to use input
    val containerColor = colorResource(R.color.bar)
    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(64.dp)
            .background(containerColor)
            .padding(8.dp)
    ) {
        TextField(
            value = userInput,
            onValueChange = { newInput ->
                userInput = newInput
            },
            label = {
                if(userInput == "") {
                    Text("Write something!")
                }
            },
            modifier = Modifier
                .fillMaxHeight()
                .weight(1f),
            colors = TextFieldDefaults.colors(
                focusedTextColor = Color.White,
                focusedContainerColor = containerColor,
                unfocusedContainerColor = containerColor,
                disabledContainerColor = containerColor,
            )
        )
        //Send button
        Button(
            onClick = {
                chatViewModel.sendMessage(userInput)
                userInput = ""
            },
            colors = ButtonDefaults.buttonColors(containerColor = colorResource(R.color.button)),
            modifier = Modifier.fillMaxHeight()
        ) {
            Icon(
                imageVector = Icons.Filled.Send,
                contentDescription = "Send",
                tint = Color.White,
            )
        }
    }
}


//Calculates the current pet level based on XP
fun calculateLevel(xp:Long): Int {
    return floor(sqrt(xp / 100.0)).toInt()
}

//Calulates the progess twords the next level
fun calculateLevelProgress(xp: Long): Double {
    val current = calculateLevel(xp)
    val currentLevelXpReq = (100 * current * current)
    val nextLevelXpReq = (100 * (current + 1) * (current + 1))

    val progress = (xp - currentLevelXpReq).toDouble() / (nextLevelXpReq - currentLevelXpReq) * 100
    return round(progress)
}

//Calculates the amount of days since a firestore timestamp
fun daysSince(timestamp: Timestamp): Int {
    val now = System.currentTimeMillis()
    val since = now - timestamp.toDate().time
    return TimeUnit.MILLISECONDS.toDays(since).toInt()
}

//Converts timestamp to formated date string
fun toDateString(timestamp: Timestamp): String {
    val date = timestamp.toDate()
    val format = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", java.util.Locale.getDefault())

    return format.format(date)
}