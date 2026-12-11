package com.tarasov.tic_tac_toe.data.remote.ws

import com.tarasov.tic_tac_toe.data.UuidSerializer
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import java.util.UUID

/**
 * Старт игры из `/user/queue/gameStarted` (stomp-protocol.md, 5.4).
 *
 * HTTP-ответ на `accept` не содержит `gameId`: это событие — единственный
 * источник идентификатора партии и символа игрока.
 */
@Serializable
data class GameStartedEvent(
    @SerialName("gameId")
    @Serializable(with = UuidSerializer::class)
    val gameId: UUID,

    @SerialName("yourSymbol")
    val yourSymbol: Symbol,
) {
    @Serializable
    enum class Symbol { X, O }
}
