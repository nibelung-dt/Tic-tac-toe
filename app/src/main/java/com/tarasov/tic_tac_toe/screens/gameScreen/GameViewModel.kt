package com.tarasov.tic_tac_toe.screens.gameScreen

import androidx.lifecycle.ViewModel
import com.tarasov.tic_tac_toe.data.GameRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import java.util.UUID

class GameViewModel(
    private val gameRepository: GameRepository
): ViewModel() {
    //TODO StateFlow или SharedFlow ?
    private val _gameState: MutableStateFlow<GameState> = MutableStateFlow(GameState())
    val gameState: StateFlow<GameState> = _gameState


    init {
        val initial = GameState(board = listOf(
            CellType.EMPTY, CellType.EMPTY, CellType.EMPTY,
            CellType.EMPTY, CellType.EMPTY, CellType.EMPTY,
            CellType.EMPTY, CellType.EMPTY, CellType.EMPTY
            )
        )
        _gameState.value = initial
    }

    fun makeMove(gameId: UUID, cell: Int) {
        gameRepository.makeMove(gameId, cell)
    }
}