package com.tarasov.tic_tac_toe.data

import android.util.Log
import com.tarasov.tic_tac_toe.data.remote.ws.GameStartedEvent
import com.tarasov.tic_tac_toe.data.remote.ws.InviteEvent
import com.tarasov.tic_tac_toe.data.remote.ws.LobbyEvent
import com.tarasov.tic_tac_toe.data.remote.ws.StompClient
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.launch
import kotlinx.serialization.KSerializer
import kotlinx.serialization.json.Json

class WebsocketRepositoryImpl(
    private val stompClient: StompClient,
    private val tokenStore: AuthTokenStore,
    private val json: Json,
) : WebsocketRepository {

    /**
     * Живёт столько же, сколько синглтон в Koin. Слушает фреймы один раз
     * и раздаёт уже доменные события подписчикам (ViewModel).
     */
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val _events = MutableSharedFlow<WebsocketEvent>(
        extraBufferCapacity = 16,
        onBufferOverflow = BufferOverflow.DROP_OLDEST,
    )
    override val events: SharedFlow<WebsocketEvent> = _events.asSharedFlow()

    /**
     * true, если SUBSCRIBE-фреймы уже отправлены для текущего соединения.
     *
     * StompClient при реконнекте сам восстанавливает activeSubscriptions,
     * поэтому повторная подписка из обработчика Connected дала бы дубли событий
     * (два SNAPSHOT, два приглашения и т.п.).
     */
    @Volatile
    private var subscriptionsCreated = false

    /**
     * id персональных подписок. Для user destinations брокер подменяет
     * destination на `/queue/...-user{sessionId}`, поэтому входящие сообщения
     * надёжнее сопоставлять по subscription id, а не по destination.
     * StompClient восстанавливает подписки с теми же id после реконнекта.
     */
    @Volatile
    private var inviteSubscriptionId: String? = null

    @Volatile
    private var gameStartedSubscriptionId: String? = null

    init {
        scope.launch {
            stompClient.events.collect { event ->
                handleClientEvent(event)
            }
        }
    }

    override fun connect() {
        val token = tokenStore.token
        if (token.isNullOrBlank()) {
            _events.tryEmit(WebsocketEvent.Error("Нет токена авторизации"))
            return
        }
        stompClient.connect(token)
    }

    override fun disconnect() {
        // StompClient.disconnect() очищает activeSubscriptions, значит при
        // следующем connect() подписки нужно создать заново.
        subscriptionsCreated = false
        inviteSubscriptionId = null
        gameStartedSubscriptionId = null
        stompClient.disconnect()
    }

    private fun handleClientEvent(event: StompClient.Event) {
        when (event) {
            is StompClient.Event.Connected -> {
                _events.tryEmit(WebsocketEvent.Connected)

                // Подписываемся только один раз: при реконнекте StompClient
                // восстановит подписки сам.
                if (!subscriptionsCreated) {
                    subscriptionsCreated = true
                    subscribeToServerEvents()
                }
            }

            is StompClient.Event.Message -> {
                when {
                    (inviteSubscriptionId != null &&
                        event.subscriptionId == inviteSubscriptionId) ||
                        event.destination == INVITE_QUEUE -> emitInvite(event.body)

                    (gameStartedSubscriptionId != null &&
                        event.subscriptionId == gameStartedSubscriptionId) ||
                        event.destination == GAME_STARTED_QUEUE -> emitGameStarted(event.body)

                    event.destination == LOBBY_DESTINATION ||
                        event.destination == LOBBY_SNAPSHOT_DESTINATION -> emitLobbyEvent(event.body)
                }
            }

            is StompClient.Event.Failure -> _events.tryEmit(
                WebsocketEvent.Error(event.reason ?: "Ошибка WebSocket"),
            )

            is StompClient.Event.Disconnected -> _events.tryEmit(WebsocketEvent.Disconnected)
        }
    }

    private fun subscribeToServerEvents() {
        // @SubscribeMapping: сервер отвечает прямо в эту сессию.
        stompClient.subscribe(GREETING_DESTINATION)
        stompClient.subscribe(LOBBY_SNAPSHOT_DESTINATION)
        stompClient.subscribe(LOBBY_DESTINATION)
        // Персональные очереди: у каждого клиента своя STOMP-сессия.
        inviteSubscriptionId = stompClient.subscribe(INVITE_QUEUE)
        gameStartedSubscriptionId = stompClient.subscribe(GAME_STARTED_QUEUE)
    }

    private fun emitLobbyEvent(body: String) {
        val lobbyEvent = decodeEvent(LobbyEvent.serializer(), body, "LobbyEvent")
        if (lobbyEvent != null) {
            _events.tryEmit(WebsocketEvent.LobbyEventReceived(lobbyEvent))
        } else {
            _events.tryEmit(WebsocketEvent.Error("Не удалось разобрать событие лобби"))
        }
    }

    private fun emitInvite(body: String) {
        Log.d(TAG, "INVITE_QUEUE: body = $body")
        val invite = decodeEvent(InviteEvent.serializer(), body, "InviteEvent")
        if (invite != null) {
            _events.tryEmit(WebsocketEvent.InviteReceived(invite))
        } else {
            _events.tryEmit(WebsocketEvent.Error("Не удалось разобрать приглашение"))
        }
    }

    private fun emitGameStarted(body: String) {
        Log.d(TAG, "GAME_STARTED_QUEUE: body = $body")
        val game = decodeEvent(GameStartedEvent.serializer(), body, "GameStartedEvent")
        if (game != null) {
            _events.tryEmit(WebsocketEvent.GameStartedReceived(game))
        } else {
            _events.tryEmit(WebsocketEvent.Error("Не удалось разобрать старт игры"))
        }
    }

    private fun <T> decodeEvent(serializer: KSerializer<T>, body: String, name: String): T? =
        runCatching { json.decodeFromString(serializer, body) }
            .onFailure { Log.e(TAG, "Не удалось разобрать $name: $body", it) }
            .getOrNull()

    private companion object {
        /**
         * @SubscribeMapping("/greeting") — подписка идёт через application prefix.
         */
        const val GREETING_DESTINATION = "/app/greeting"

        /**
         * Снимок лобби: ответ на подписку приходит в ту же подписку.
         * `/lobby` напрямую сервер отдаёт 403, поэтому используется `/app/lobby`.
         */
        const val LOBBY_SNAPSHOT_DESTINATION = "/app/lobby"

        /** Изменения присутствия рассылаются через broker destination. */
        const val LOBBY_DESTINATION = "/topic/lobby"

        /** Персональные события из stomp-protocol.md. */
        const val INVITE_QUEUE = "/user/queue/invite"
        const val GAME_STARTED_QUEUE = "/user/queue/gameStarted"

        const val TAG = "MY_LOG"
    }
}
