package com.tarasov.tic_tac_toe.screens.lobbyScreen

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.tarasov.tic_tac_toe.data.ApiResult
import com.tarasov.tic_tac_toe.data.LobbyRepository
import com.tarasov.tic_tac_toe.data.WebsocketEvent
import com.tarasov.tic_tac_toe.data.WebsocketRepository
import com.tarasov.tic_tac_toe.data.remote.toUserMessage
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class LobbyViewModel(
    private val lobbyRepository: LobbyRepository,
    private val websocketRepository: WebsocketRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow(LobbyUiState(isLoading = true))
    val uiState: StateFlow<LobbyUiState> = _uiState.asStateFlow()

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

    private fun observeSocketEvents() {
        viewModelScope.launch(start = CoroutineStart.UNDISPATCHED) {
            websocketRepository.events.collect { event ->
                when (event) {
                    is WebsocketEvent.LobbyEventReceived -> _uiState.update {
                        it.applyLobbyEvent(event.lobbyEvent)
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
        super.onCleared()
    }
}