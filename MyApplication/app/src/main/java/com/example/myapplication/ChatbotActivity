package com.example.myapplication

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.myapplication.ui.theme.MyApplicationTheme
import com.example.myapplication.ui.theme.Purple40

class ChatbotActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        setContent {
            MyApplicationTheme {
                ChatbotScreen()
            }
        }
    }
}

@Composable
fun ChatbotScreen() {

    var message by remember { mutableStateOf("") }

    val messages = remember {
        mutableStateListOf(
            ChatMessage(
                message = "Hello! I'm your UM Weather Assistant. How can I help you today?",
                isUser = false
            )
        )
    }

    fun sendMessage() {
        if (message.isNotBlank()) {

            val userMessage = message.trim()

            messages.add(
                ChatMessage(
                    message = userMessage,
                    isUser = true
                )
            )

            message = ""

            // Temporary AI response
            val aiResponse = getAIResponse(userMessage)

            messages.add(
                ChatMessage(
                    message = aiResponse,
                    isUser = false
                )
            )
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFFFAFAFA))
            .padding(16.dp)
    ) {

        // Header
        Text(
            text = "AI Assistant",
            fontSize = 24.sp,
            fontWeight = FontWeight.Bold,
            color = Color(0xFF111111)
        )

        Text(
            text = "Your personal campus weather assistant",
            fontSize = 12.sp,
            color = Color.Gray
        )

        Spacer(modifier = Modifier.height(16.dp))

        // Chat messages
        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {

            items(messages) { chatMessage ->

                ChatBubble(chatMessage)
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Message input
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Color.White,
                    RoundedCornerShape(30.dp)
                )
                .padding(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {

            BasicTextField(
                value = message,
                onValueChange = { message = it },
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 12.dp),
                singleLine = true,
                textStyle = TextStyle(
                    fontSize = 14.sp,
                    color = Color.Black
                ),
                decorationBox = { innerTextField ->

                    Box {
                        if (message.isEmpty()) {
                            Text(
                                text = "Ask me anything...",
                                color = Color.Gray,
                                fontSize = 14.sp
                            )
                        }

                        innerTextField()
                    }
                }
            )

            Button(
                onClick = { sendMessage() },
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color.Black
                ),
                shape = RoundedCornerShape(50.dp),
                contentPadding = PaddingValues(12.dp)
            ) {
                Text(
                    text = "➤",
                    color = Color.White
                )
            }
        }
    }
}

// Chat message bubble
@Composable
fun ChatBubble(chatMessage: ChatMessage) {

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = if (chatMessage.isUser) {
            Arrangement.End
        } else {
            Arrangement.Start
        }
    ) {

        Box(
            modifier = Modifier
                .widthIn(max = 280.dp)
                .background(
                    color = if (chatMessage.isUser) {
                        Purple40.copy(alpha = 0.15f)
                    } else {
                        Color.White
                    },
                    shape = RoundedCornerShape(18.dp)
                )
                .padding(14.dp)
        ) {

            Text(
                text = chatMessage.message,
                fontSize = 14.sp,
                color = Color(0xFF222222)
            )
        }
    }
}

// Temporary response function
fun getAIResponse(question: String): String {

    return when {

        question.contains("rain", ignoreCase = true) ||
        question.contains("umbrella", ignoreCase = true) -> {
            "I can help you check the rain conditions around UM. Please connect the weather service to get current forecasts."
        }

        question.contains("flood", ignoreCase = true) -> {
            "I can help you identify flood-related concerns around campus. Current flood information is not connected yet."
        }

        question.contains("route", ignoreCase = true) -> {
            "I can help you find a suitable route to your lecture hall. Campus map and location services are not connected yet."
        }

        question.contains("haze", ignoreCase = true) -> {
            "I can help you check haze conditions and air quality around UM. Live API data is not connected yet."
        }

        else -> {
            "Thanks for your question! I'm your UM Weather Assistant. Weather, timetable and campus information will be integrated soon."
        }
    }
}
