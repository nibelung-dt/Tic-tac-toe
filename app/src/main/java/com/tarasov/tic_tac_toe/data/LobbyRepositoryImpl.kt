package com.tarasov.tic_tac_toe.data

import com.tarasov.tic_tac_toe.data.remote.InvitesApi
import com.tarasov.tic_tac_toe.data.remote.LobbyApi

class LobbyRepositoryImpl(
    private val lobbyApi: LobbyApi,
    private val invitesApi: InvitesApi
) : LobbyRepository {
    override suspend fun getUsers(): ApiResult<List<User>> =
        safeApiCall { lobbyApi.getUsers() }

    override suspend fun getActiveUsers(): ApiResult<List<User>> =
        safeApiCall { lobbyApi.getActiveUsers() }

    override suspend fun sendInvite(targetUserId: Long): ApiResult<Invite> = {
        safeApiCall { invitesApi.sendInvite(targetUserId) }
    }

    override suspend fun acceptInvite(inviteId: Long): ApiResult<Invite> =
        safeApiCall { invitesApi.acceptInvite(inviteId) }

    override suspend fun declineToGame(inviteId: Long): ApiResult<Unit> =
        safeApiCall { invitesApi.declineToGame(inviteId) }

    override suspend fun getPendingInvites(): ApiResult<List<Invite>> = {
        safeApiCall { invitesApi.getPendingInvites() }
    }
}