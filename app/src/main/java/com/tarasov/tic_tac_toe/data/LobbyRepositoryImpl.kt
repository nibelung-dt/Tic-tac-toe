package com.tarasov.tic_tac_toe.data

import com.tarasov.tic_tac_toe.data.remote.InviteRequest
import com.tarasov.tic_tac_toe.data.remote.InvitesApi
import com.tarasov.tic_tac_toe.data.remote.LobbyApi
import java.util.UUID

class LobbyRepositoryImpl(
    private val lobbyApi: LobbyApi,
    private val invitesApi: InvitesApi,
) : LobbyRepository {

    override suspend fun getUsers(): ApiResult<List<User>> =
        safeApiCall { lobbyApi.getUsers() }

    override suspend fun getActiveUsers(): ApiResult<List<User>> =
        safeApiCall { lobbyApi.getActiveUsers() }

    override suspend fun sendInvite(targetUserId: Long): ApiResult<Invite> =
        safeApiCall {
            invitesApi.sendInvite(InviteRequest(targetUserId = targetUserId))
        }

    override suspend fun acceptInvite(inviteId: UUID): ApiResult<Invite> =
        safeApiCall { invitesApi.acceptInvite(inviteId) }

    /**
     * Бэкенд отвечает `Invite`, но экрану для отклонения достаточно факта успеха.
     */
    override suspend fun declineToGame(inviteId: UUID): ApiResult<Unit> =
        safeApiCall { invitesApi.declineInvite(inviteId) }.map { Unit } //TODO возможно, нужно использовать Invite от сервера

    override suspend fun getPendingInvites(): ApiResult<List<Invite>> =
        safeApiCall { invitesApi.getPendingInvites() }
}
