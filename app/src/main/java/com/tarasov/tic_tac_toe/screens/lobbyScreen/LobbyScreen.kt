package com.tarasov.tic_tac_toe.screens.lobbyScreen

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.tarasov.tic_tac_toe.data.User
import com.tarasov.tic_tac_toe.data.remote.ws.InviteEvent
import com.tarasov.tic_tac_toe.ui.theme.TictactoeTheme
import kotlinx.coroutines.delay
import org.koin.androidx.compose.koinViewModel
import java.time.Instant
import java.util.UUID

/**
 * Route-обёртка: подписывается на LobbyViewModel из Koin.
 */
@Composable
fun LobbyRoute(
    onEnterToGame: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: LobbyViewModel = koinViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    // Переход в игру — только по событию gameStarted: HTTP-ответ на accept
    // не содержит gameId. Ключ LaunchedEffect не даёт перейти повторно.
    LaunchedEffect(uiState.gameStarted?.gameId) {
        if (uiState.gameStarted != null) {
            onEnterToGame()
            viewModel.consumeGameStarted()
        }
    }

    LobbyScreen(
        uiState = uiState,
        onInviteClick = viewModel::inviteToGame,
        onRetryClick = viewModel::getUsers,
        onAcceptInvite = viewModel::acceptInvite,
        onDeclineInvite = viewModel::declineInvite,
        modifier = modifier,
    )
}

/**
 * Чистый stateless UI: загрузка / ошибка / пустой список / список игроков
 * и диалог входящего приглашения.
 */
@Composable
fun LobbyScreen(
    uiState: LobbyUiState,
    onInviteClick: (Long) -> Unit,
    onRetryClick: () -> Unit,
    onAcceptInvite: () -> Unit,
    onDeclineInvite: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.fillMaxSize()) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            contentAlignment = Alignment.Center,
        ) {
            when {
                uiState.isLoading -> CircularProgressIndicator()

                uiState.errorMessage != null -> ErrorState(
                    message = uiState.errorMessage,
                    onRetryClick = onRetryClick,
                )

                uiState.users.isEmpty() -> Text(
                    text = "Пока никого нет в сети",
                    style = MaterialTheme.typography.bodyMedium,
                )

                else -> LazyColumn(modifier = Modifier.fillMaxSize()) {
                    items(items = uiState.users) { user ->
                        UserItem(
                            user = user,
                            onInviteClick = { onInviteClick(user.id) },
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                    }
                }
            }
        }
    }

    uiState.pendingInvite?.let { invite ->
        InviteDialog(
            invite = invite,
            isActionInProgress = uiState.isInviteActionInProgress,
            errorMessage = uiState.inviteErrorMessage,
            onAccept = onAcceptInvite,
            onDecline = onDeclineInvite,
        )
    }
}

//@Composable
//fun Greeting(uiState: LobbyUiState) {
//    if (uiState.greeting != null || uiState.socketError != null) {
//        Column(
//            modifier = Modifier
//                .fillMaxWidth()
//                .padding(horizontal = 16.dp, vertical = 12.dp),
//            horizontalAlignment = Alignment.CenterHorizontally,
//            verticalArrangement = Arrangement.spacedBy(4.dp),
//        ) {
//            uiState.greeting?.let { greeting ->
//                Text(
//                    text = greeting,
//                    style = MaterialTheme.typography.titleMedium,
//                )
//            }
//            uiState.socketError?.let { error ->
//                Text(
//                    text = error,
//                    style = MaterialTheme.typography.bodySmall,
//                    color = MaterialTheme.colorScheme.error,
//                )
//            }
//        }
//    }
//}

@Composable
private fun ErrorState(
    message: String,
    onRetryClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Text(
            text = message,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.error,
            textAlign = TextAlign.Center,
        )
        OutlinedButton(onClick = onRetryClick) {
            Text("Повторить")
        }
    }
}

/**
 * Диалог входящего приглашения. Закрывается сам по expiresAt
 * (LobbyViewModel) либо после accept/decline.
 */
@Composable
private fun InviteDialog(
    invite: InviteEvent,
    isActionInProgress: Boolean,
    errorMessage: String?,
    onAccept: () -> Unit,
    onDecline: () -> Unit,
) {
    val secondsLeft = rememberSecondsLeft(invite.expiresAt)

    AlertDialog(
        onDismissRequest = {},
        title = { Text("Приглашение в игру") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("${invite.from.username} приглашает вас в игру.")

                Text(
                    text = if (secondsLeft > 0) {
                        "Осталось $secondsLeft с."
                    } else {
                        "Срок приглашения истёк."
                    },
                    style = MaterialTheme.typography.bodySmall,
                )

                errorMessage?.let { message ->
                    Text(
                        text = message,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onAccept,
                enabled = !isActionInProgress && secondsLeft > 0,
            ) {
                Text("Принять")
            }
        },
        dismissButton = {
            OutlinedButton(
                onClick = onDecline,
                enabled = !isActionInProgress,
            ) {
                Text("Отклонить")
            }
        },
    )
}

@Composable
private fun rememberSecondsLeft(expiresAt: Instant): Int {
    val seconds by produceState(initialValue = secondsUntil(expiresAt)) {
        while (value > 0) {
            delay(1_000)
            value = secondsUntil(expiresAt)
        }
    }
    return seconds
}

private fun secondsUntil(expiresAt: Instant): Int =
    ((expiresAt.toEpochMilli() - System.currentTimeMillis()) / 1_000)
        .toInt()
        .coerceAtLeast(0)

@Composable
fun UserItem(
    modifier: Modifier = Modifier,
    user: User,
    onInviteClick: () -> Unit,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = user.username,
            style = MaterialTheme.typography.bodyMedium,
        )
        //TODO не нужно показывать эту кнопку для авторизованного пользователя
        Button(
            onClick = onInviteClick,
            modifier = Modifier,
        ) {
            Text(
                text = "пригласить в игру",
                style = MaterialTheme.typography.bodyMedium,
            )
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun LobbyScreenPreview() {
    TictactoeTheme {
        LobbyScreen(
            uiState = LobbyUiState(
                users = listOf(
                    User(id = 1, username = "User 1"),
                    User(id = 2, username = "User 2"),
                ),
            ),
            onInviteClick = {},
            onRetryClick = {},
            onAcceptInvite = {},
            onDeclineInvite = {},
        )
    }
}

@Preview(showBackground = true, name = "Invite")
@Composable
private fun LobbyScreenInvitePreview() {
    TictactoeTheme {
        LobbyScreen(
            uiState = LobbyUiState(
                users = listOf(User(id = 1, username = "User 1")),
                pendingInvite = InviteEvent(
                    inviteId = UUID.randomUUID(),
                    from = User(id = 2, username = "User 2"),
                    expiresAt = Instant.now().plusSeconds(60),
                ),
            ),
            onInviteClick = {},
            onRetryClick = {},
            onAcceptInvite = {},
            onDeclineInvite = {},
        )
    }
}

@Preview(showBackground = true, name = "Error")
@Composable
private fun LobbyScreenErrorPreview() {
    TictactoeTheme {
        LobbyScreen(
            uiState = LobbyUiState(errorMessage = "Нет подключения к интернету"),
            onInviteClick = {},
            onRetryClick = {},
            onAcceptInvite = {},
            onDeclineInvite = {},
        )
    }
}
