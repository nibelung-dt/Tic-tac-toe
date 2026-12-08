package com.tarasov.tic_tac_toe.data

import java.util.UUID
import java.time.Instant

data class Invite(
    val id: UUID,
    val fromUserId: Long,
    val toUserId: Long,
    val status: Status,
    val createdAt: Instant,
    val expiresAt: Instant
)
