package com.androiddev.snsappwithcompose.feature.chat

enum class ChatState(
    val buttonText: String,
    val isEnabled: Boolean
) {
    NONE(buttonText = "채팅 요청", isEnabled = true),
    PENDING(buttonText = "요청됨", isEnabled = false), // 취소 기능을 넣을 거면 true
    ACCEPTED(buttonText = "채팅하기", isEnabled = true);

    companion object {
        // 서버에서 내려온 문자열("NONE", "PENDING", "ACCEPTED")을 안전하게 변환
        fun from(value: String?): ChatState {
            return entries.find { it.name.equals(value, ignoreCase = true) } ?: NONE
        }
    }
}