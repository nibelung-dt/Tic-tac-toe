package com.tarasov.tic_tac_toe.data


interface LobbyRepository {
    suspend fun getUsers(): ApiResult<List<User>>
    suspend fun getActiveUsers(): ApiResult<List<User>>

    suspend fun sendInvite(targetUserId: Long): ApiResult<Invite>
    suspend fun acceptInvite(inviteId: Long): ApiResult<Invite>
    suspend fun declineToGame(inviteId: Long): ApiResult<Unit>
    suspend fun getPendingInvites(): ApiResult<List<Invite>>
}