package com.androiddev.domain.model

data class User(
    val userId: Long,
    val nickname: String,
    val gender: String,
    val profileImage: String?,
    val following: Int,
    val followerCount: Int,
    val postCount: Int? = null,
    val chatStatus: ChatState
) {
    fun toggleFollow(isFollowed: Boolean): User {
        val newCount = if (isFollowed) followerCount + 1 else (followerCount - 1).coerceAtLeast(0)

        return copy(
            following = if (isFollowed) 1 else 0,
            followerCount = newCount
        )

    }
}
enum class ChatState {
    NONE,
    PENDING,
    ACCEPTED;

    companion object {
        fun from(value: String?): ChatState =
            entries.find { it.name.equals(value, ignoreCase = true) } ?: NONE
    }
}