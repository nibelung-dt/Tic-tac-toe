package com.tarasov.tic_tac_toe.data.remote

import com.tarasov.tic_tac_toe.data.ApiResult
import com.tarasov.tic_tac_toe.data.Invite
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.POST

interface InvitesApi {

    @POST("/invites")
    suspend fun sendInvite(@Body targetUserId: Long): Invite

    @POST("/invites/{inviteId}/accept")
    suspend fun acceptInvite(@Body inviteId: Long): Invite

    @POST("/invites/{inviteId}/decline")
    suspend fun declineToGame(@Body inviteId: Long)

    @GET("/invites/pending")
    suspend fun getPendingInvites(): List<Invite>
}