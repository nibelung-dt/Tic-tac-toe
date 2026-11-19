package com.tarasov.tic_tac_toe.di

import com.tarasov.tic_tac_toe.MainViewModel
import com.tarasov.tic_tac_toe.data.AuthTokenStore
import com.tarasov.tic_tac_toe.data.WebsocketRepository
import com.tarasov.tic_tac_toe.data.WebsocketRepositoryImpl
import com.tarasov.tic_tac_toe.data.InMemoryAuthTokenStore
import com.tarasov.tic_tac_toe.data.LobbyRepository
import com.tarasov.tic_tac_toe.data.LobbyRepositoryImpl
import com.tarasov.tic_tac_toe.data.AuthRepository
import com.tarasov.tic_tac_toe.data.AuthRepositoryImpl
import com.tarasov.tic_tac_toe.data.GameRepository
import com.tarasov.tic_tac_toe.data.GameRepositoryImpl
import com.tarasov.tic_tac_toe.screens.lobbyScreen.LobbyViewModel
import com.tarasov.tic_tac_toe.screens.loginScreen.LoginViewModel
import com.tarasov.tic_tac_toe.screens.gameScreen.GameViewModel
import org.koin.core.module.dsl.singleOf
import org.koin.core.module.dsl.viewModelOf
import org.koin.dsl.bind
import org.koin.dsl.module

val appModule = module {
    includes(networkModule)

    viewModelOf(::MainViewModel)
    viewModelOf(::LoginViewModel)
    viewModelOf(::LobbyViewModel)
    viewModelOf(::GameViewModel)
    singleOf(::AuthRepositoryImpl) bind AuthRepository::class
    singleOf(::LobbyRepositoryImpl) bind LobbyRepository::class
    singleOf(::GameRepositoryImpl) bind GameRepository::class

    // JWT текущей сессии: логин сохраняет, WebSocket-клиент читает.
    single<AuthTokenStore> { InMemoryAuthTokenStore() }
    singleOf(::WebsocketRepositoryImpl) bind WebsocketRepository::class
}
