package com.tarasov.tic_tac_toe.data

import java.util.UUID

interface LobbyRepository {
    suspend fun getUsers(): ApiResult<List<User>>
    suspend fun getActiveUsers(): ApiResult<List<User>>

    suspend fun sendInvite(targetUserId: Long): ApiResult<Invite>
    suspend fun acceptInvite(inviteId: UUID): ApiResult<Invite>
    suspend fun declineToGame(inviteId: UUID): ApiResult<Unit>
    suspend fun getPendingInvites(): ApiResult<List<Invite>>
}
