package com.tarasov.tic_tac_toe.data

import kotlinx.serialization.Serializable

/**
 * Статус приглашения. На проводе — имя константы: `"PENDING"`, `"ACCEPTED"`, ...
 */
@Serializable
enum class Status {
    PENDING, ACCEPTED, DECLINED, EXPIRED, CANCELLED
}
