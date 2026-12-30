package com.androiddev.data.remote.api.chat

import com.androiddev.data.remote.BaseApiResponse
import com.androiddev.data.remote.dto.ChatRequestResultDto
import com.androiddev.data.remote.dto.ChatRequestsCountDto
import com.androiddev.data.remote.dto.ChatRequestsDto
import com.androiddev.data.remote.dto.NotificationsDto
import com.androiddev.domain.use_case.chat.GetChatRequests
import retrofit2.Response
import retrofit2.http.Field
import retrofit2.http.FormUrlEncoded
import retrofit2.http.POST

interface ChatApi {

    @POST("chat/getChatRequestsCount")
    suspend fun getChatRequestsCount(
    ): Response<BaseApiResponse<ChatRequestsCountDto>>

    @FormUrlEncoded
    @POST("chat/createChatRequest")
    suspend fun createChatRequest(
        @Field("targetuserid") targetuserid: Long,
        @Field("postid") postid: Long?,
        @Field("commentid") commentid: Long?
    ): Response<BaseApiResponse<ChatRequestResultDto>>

    @FormUrlEncoded
    @POST("chat/getChatRequests")
    suspend fun getChatRequests(
        @Field("chatrequestid")chatrequestid: Long?,
        @Field("chatrequestdate")chatrequestdate : String?
    ):Response<BaseApiResponse<ChatRequestsDto>>


}