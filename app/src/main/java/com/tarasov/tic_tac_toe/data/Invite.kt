package com.tarasov.tic_tac_toe.data

import android.os.Build
import androidx.annotation.RequiresApi
import kotlinx.serialization.KSerializer
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.descriptors.PrimitiveKind
import kotlinx.serialization.descriptors.PrimitiveSerialDescriptor
import kotlinx.serialization.descriptors.SerialDescriptor
import kotlinx.serialization.encoding.Decoder
import kotlinx.serialization.encoding.Encoder
import java.time.Instant
import java.util.UUID

/**
 * Приглашение из REST-ответа (`Invite` в api-docs.yaml).
 *
 * kotlinx.serialization не умеет `UUID` и `java.time.Instant` «из коробки»,
 * поэтому у полей явные сериализаторы: на проводе это строки
 * (`"9b2f...10"` и `"2026-12-07T12:34:56.789Z"`).
 */
@Serializable
data class Invite(
    @SerialName("id")
    @Serializable(with = UuidSerializer::class)
    val id: UUID,

    @SerialName("fromUserId") val fromUserId: Long,
    @SerialName("toUserId") val toUserId: Long,
    @SerialName("status") val status: Status,

    @SerialName("createdAt")
    @Serializable(with = InstantIsoSerializer::class)
    val createdAt: Instant,

    @SerialName("expiresAt")
    @Serializable(with = InstantIsoSerializer::class)
    val expiresAt: Instant,
)

internal object UuidSerializer : KSerializer<UUID> {

    override val descriptor: SerialDescriptor =
        PrimitiveSerialDescriptor("java.util.UUID", PrimitiveKind.STRING)

    override fun serialize(encoder: Encoder, value: UUID) {
        encoder.encodeString(value.toString())
    }

    override fun deserialize(decoder: Decoder): UUID =
        UUID.fromString(decoder.decodeString())
}

internal object InstantIsoSerializer : KSerializer<Instant> {

    override val descriptor: SerialDescriptor =
        PrimitiveSerialDescriptor("java.time.Instant", PrimitiveKind.STRING)

    override fun serialize(encoder: Encoder, value: Instant) {
        encoder.encodeString(value.toString())
    }

    @RequiresApi(Build.VERSION_CODES.O) //TODO потребовалось добавить эту аннотацию
    override fun deserialize(decoder: Decoder): Instant =
        Instant.parse(decoder.decodeString())
}
