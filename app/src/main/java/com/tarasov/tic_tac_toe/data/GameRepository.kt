package com.tarasov.tic_tac_toe.data

import java.util.UUID

interface GameRepository {
    fun makeMove(gameId: UUID, cell: Int)
}