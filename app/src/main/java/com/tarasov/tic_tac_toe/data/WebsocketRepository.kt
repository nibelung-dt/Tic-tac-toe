package com.tarasov.tic_tac_toe.data

import com.tarasov.tic_tac_toe.data.remote.ws.GameStartedEvent
import com.tarasov.tic_tac_toe.data.remote.ws.InviteEvent
import com.tarasov.tic_tac_toe.data.remote.ws.LobbyEvent
import kotlinx.coroutines.flow.SharedFlow

/**
 * События WebSocket-соединения в терминах приложения.
 */
sealed interface WebsocketEvent {

    data object Connected : WebsocketEvent


    /** Событие лобби, полученное после подписки на /app/lobby. */
    data class LobbyEventReceived(val lobbyEvent: LobbyEvent) : WebsocketEvent

    /** Приглашение из `/user/queue/invite`. */
    data class InviteReceived(val invite: InviteEvent) : WebsocketEvent

    /** Игра началась: `/user/queue/gameStarted`, единственный источник gameId. */
    data class GameStartedReceived(val game: GameStartedEvent) : WebsocketEvent

    data class Error(val message: String) : WebsocketEvent

    data object Disconnected : WebsocketEvent
}

/**
 * Приём сообщений по WebSocket (STOMP).
 *
 * Реализация подписывается на лобби и персональные очереди
 * (`/user/queue/invite`, `/user/queue/gameStarted`) после успешного CONNECT.
 * При реконнекте подписки восстанавливает StompClient, повторно подписываться
 * не нужно.
 */
interface WebsocketRepository {

    val events: SharedFlow<WebsocketEvent>

    /** Подключается с JWT, сохранённым при логине. */
    fun connect()

    fun disconnect()
}
