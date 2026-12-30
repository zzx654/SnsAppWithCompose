package com.androiddev.snsappwithcompose.feature.userprofile

import com.androiddev.domain.model.ChatState
import com.androiddev.domain.model.User

data class UserProfileUiState (
    val user: User? = null,
   val chatState:ChatState = ChatState.NONE,
    val isFollowing: Boolean = false
)
val ChatState.buttonText: String
    get() = when (this) {
        ChatState.NONE -> "채팅 요청"
        ChatState.PENDING -> "요청됨"
        ChatState.ACCEPTED -> "채팅하기"
    }

val ChatState.isEnabled: Boolean
    get() = this != ChatState.PENDING