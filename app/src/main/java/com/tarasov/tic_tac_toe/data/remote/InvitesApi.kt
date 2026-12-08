package com.tarasov.tic_tac_toe.data.remote

import com.tarasov.tic_tac_toe.data.Invite
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.Path
import java.util.UUID

/**
 * Тело `POST /api/invites`.
 *
 * Бэкенд ждёт объект `{"targetUserId": 2}`, а не голое число:
 * `@Body targetUserId: Long` сериализуется в `2` и получает 400.
 */
@Serializable
data class InviteRequest(
    @SerialName("targetUserId") val targetUserId: Long,
)

/**
 * Приглашения. Контракт — в api-docs.yaml:
 * пути начинаются с `/api`, а `inviteId` — UUID в path, не в body.
 */
interface InvitesApi {

    @POST("api/invites")
    suspend fun sendInvite(@Body request: InviteRequest): Invite

    @POST("api/invites/{inviteId}/accept")
    suspend fun acceptInvite(@Path("inviteId") inviteId: UUID): Invite

    @POST("api/invites/{inviteId}/decline")
    suspend fun declineInvite(@Path("inviteId") inviteId: UUID): Invite

    @GET("api/invites/pending")
    suspend fun getPendingInvites(): List<Invite>
}
