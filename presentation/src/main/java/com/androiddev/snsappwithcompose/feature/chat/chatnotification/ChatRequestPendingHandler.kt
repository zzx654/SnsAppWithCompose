package com.androiddev.snsappwithcompose.feature.chat.chatnotification


import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.androiddev.snsappwithcompose.feature.chat.ChatViewModel

@Composable
fun ChatRequestPendingHandler(
    chatViewModel: ChatViewModel,
    isSignedIn: Boolean,
    isHomeReady: Boolean
) {
    val pending by chatViewModel.chatRequestPendingExist.collectAsStateWithLifecycle()

    LaunchedEffect(pending, isSignedIn, isHomeReady) {
        if(!pending) return@LaunchedEffect
        if (!isSignedIn) return@LaunchedEffect

        if(isHomeReady) {
            chatViewModel.consumeChatRequestPending()
        }
    }
}