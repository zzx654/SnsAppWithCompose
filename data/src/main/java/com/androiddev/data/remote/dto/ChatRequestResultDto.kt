package com.androiddev.data.remote.dto

data class ChatRequestResultDto(
    val exist: Boolean
)
fun ChatRequestResultDto.toDomain():Boolean {
    return exist
}