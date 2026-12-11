package com.tarasov.tic_tac_toe.data.remote.ws

import com.tarasov.tic_tac_toe.data.InstantIsoSerializer
import com.tarasov.tic_tac_toe.data.User
import com.tarasov.tic_tac_toe.data.UuidSerializer
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import java.time.Instant
import java.util.UUID

/**
 * Приглашение из `/user/queue/invite` (stomp-protocol.md, 5.3).
 *
 * Это не REST-модель [com.tarasov.tic_tac_toe.data.Invite]: на проводе здесь
 * `inviteId` вместо `id` и есть [from] — данные приглашающего, но нет статуса.
 */
@Serializable
data class InviteEvent(
    @SerialName("inviteId")
    @Serializable(with = UuidSerializer::class)
    val inviteId: UUID,

    @SerialName("from")
    val from: User,

    @SerialName("expiresAt")
    @Serializable(with = InstantIsoSerializer::class)
    val expiresAt: Instant,
)
