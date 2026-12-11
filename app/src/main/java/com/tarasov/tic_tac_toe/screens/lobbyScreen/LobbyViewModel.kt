package com.tarasov.tic_tac_toe.screens.lobbyScreen

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.tarasov.tic_tac_toe.data.ApiResult
import com.tarasov.tic_tac_toe.data.LobbyRepository
import com.tarasov.tic_tac_toe.data.WebsocketEvent
import com.tarasov.tic_tac_toe.data.WebsocketRepository
import com.tarasov.tic_tac_toe.data.remote.toUserMessage
import com.tarasov.tic_tac_toe.data.remote.ws.InviteEvent
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.UUID

class LobbyViewModel(
    private val lobbyRepository: LobbyRepository,
    private val websocketRepository: WebsocketRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow(LobbyUiState(isLoading = true))
    val uiState: StateFlow<LobbyUiState> = _uiState.asStateFlow()

    /** Закрывает диалог приглашения по expiresAt, не дожидаясь ответа сервера. */
    private var inviteExpiryJob: Job? = null

    init {
        // Сначала подписываемся на события, потом подключаемся: SharedFlow
        // не хранит историю, и SNAPSHOT, пришедший до коллектора, был бы потерян.
        observeSocketEvents()
        websocketRepository.connect()
        getUsers()
    }

    fun getUsers() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }

            when (val result = lobbyRepository.getUsers()) {
                is ApiResult.Success -> _uiState.update {
                    it.copy(users = result.data, isLoading = false, errorMessage = null)
                }

                is ApiResult.HttpError -> _uiState.update {
                    it.copy(
                        isLoading = false,
                        errorMessage = result.toUserMessage(),
                        isSessionExpired = result.code == 401,
                    )
                }

                else -> _uiState.update {
                    it.copy(isLoading = false, errorMessage = result.toUserMessage())
                }
            }
        }
    }

    fun inviteToGame(id: Long) {
        viewModelScope.launch {
            when (val result = lobbyRepository.sendInvite(id)) {
                is ApiResult.Success -> Unit
                is ApiResult.HttpError -> _uiState.update {
                    it.copy(
                        errorMessage = result.toUserMessage(),
                        isSessionExpired = result.code == 401,
                    )
                }

                else -> _uiState.update { it.copy(errorMessage = result.toUserMessage()) }
            }
        }
    }

    /** Принять приглашение, которое сейчас показано в диалоге. */
    fun acceptInvite() {
        answerInvite { inviteId -> lobbyRepository.acceptInvite(inviteId) }
    }

    /** Отклонить приглашение, которое сейчас показано в диалоге. */
    fun declineInvite() {
        answerInvite { inviteId -> lobbyRepository.declineToGame(inviteId) }
    }

    /**
     * Экран уже перешёл в игру по [LobbyUiState.gameStarted].
     * Событие гасим, чтобы возврат из игры не отправил туда же повторно.
     */
    fun consumeGameStarted() {
        _uiState.update { it.copy(gameStarted = null) }
    }

    /**
     * Общий путь accept/decline: оба запроса адресуются по inviteId из WS-события.
     */
    private fun answerInvite(action: suspend (UUID) -> ApiResult<*>) {
        val invite = _uiState.value.pendingInvite ?: return
        if (_uiState.value.isInviteActionInProgress) return

        _uiState.update {
            it.copy(isInviteActionInProgress = true, inviteErrorMessage = null)
        }

        viewModelScope.launch {
            when (val result = action(invite.inviteId)) {
                is ApiResult.Success -> clearInvite()

                is ApiResult.HttpError -> {
                    // 401 — сессия истекла, 409 — приглашение уже обработано
                    // или истекло. В обоих случаях диалог больше не актуален.
                    if (result.code == 401 || result.code == 409) {
                        clearInvite()
                        _uiState.update {
                            it.copy(
                                errorMessage = result.toUserMessage(),
                                isSessionExpired = result.code == 401,
                            )
                        }
                    } else {
                        _uiState.update {
                            it.copy(
                                isInviteActionInProgress = false,
                                inviteErrorMessage = result.toUserMessage(),
                            )
                        }
                    }
                }

                else -> _uiState.update {
                    it.copy(
                        isInviteActionInProgress = false,
                        inviteErrorMessage = result.toUserMessage(),
                    )
                }
            }
        }
    }

    private fun showInvite(invite: InviteEvent) {
        cancelInviteExpiry()
        _uiState.update {
            it.copy(
                pendingInvite = invite,
                isInviteActionInProgress = false,
                inviteErrorMessage = null,
            )
        }

        inviteExpiryJob = viewModelScope.launch {
            // Время сервера может отличаться от локального, поэтому ожидание
            // ограничено документированным TTL в 60 секунд.
            val remainingMillis =
                (invite.expiresAt.toEpochMilli() - System.currentTimeMillis())
                    .coerceIn(0L, INVITE_TTL_MS)
            delay(remainingMillis)

            _uiState.update { state ->
                if (state.pendingInvite?.inviteId == invite.inviteId) {
                    state.copy(
                        pendingInvite = null,
                        isInviteActionInProgress = false,
                        inviteErrorMessage = null,
                    )
                } else {
                    state
                }
            }
        }
    }

    private fun clearInvite() {
        cancelInviteExpiry()
        _uiState.update {
            it.copy(
                pendingInvite = null,
                isInviteActionInProgress = false,
                inviteErrorMessage = null,
            )
        }
    }

    private fun cancelInviteExpiry() {
        inviteExpiryJob?.cancel()
        inviteExpiryJob = null
    }

    private fun observeSocketEvents() {
        viewModelScope.launch(start = CoroutineStart.UNDISPATCHED) {
            websocketRepository.events.collect { event ->
                when (event) {
                    is WebsocketEvent.LobbyEventReceived -> _uiState.update {
                        it.applyLobbyEvent(event.lobbyEvent)
                    }

                    is WebsocketEvent.InviteReceived -> showInvite(event.invite)

                    is WebsocketEvent.GameStartedReceived -> {
                        clearInvite()
                        _uiState.update {
                            it.copy(gameStarted = event.game, socketError = null)
                        }
                    }

                    is WebsocketEvent.Error -> _uiState.update {
                        it.copy(socketError = event.message)
                    }

                    WebsocketEvent.Connected -> _uiState.update {
                        it.copy(socketError = null)
                    }

                    WebsocketEvent.Disconnected -> Unit
                }
            }
        }
    }

    override fun onCleared() {
        websocketRepository.disconnect()
      //  super.onCleared()
    }

    private companion object {
        /** По stomp-protocol.md (5.3) приглашение живёт 60 секунд. */
        const val INVITE_TTL_MS = 60_000L
    }
}
