package com.tarasov.tic_tac_toe.screens.gameScreen

import androidx.lifecycle.ViewModel
import com.tarasov.tic_tac_toe.data.GameRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

class GameViewModel(
    private val gameRepository: GameRepository
): ViewModel() {
    //TODO StateFlow или SharedFlow ?
    private val _gameState: MutableStateFlow<GameState> = MutableStateFlow(GameState())
  //  val gameState: StateFlow<List<List<Int>>> = _gameState
    val gameState: StateFlow<GameState> = _gameState


    init {
       // val x = CellState
        val test = GameState(board = listOf(
            CellType.O, CellType.EMPTY, CellType.O,
            CellType.EMPTY, CellType.X, CellType.EMPTY,
            CellType.EMPTY, CellType.EMPTY, CellType.X
            )
        )
        _gameState.value = test

    }

    fun makeMove() {
       // gameRepository.makeMove()
    }
}