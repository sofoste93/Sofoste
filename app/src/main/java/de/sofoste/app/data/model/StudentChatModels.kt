package de.sofoste.app.data.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class StudentChatPage<T>(
    val items: List<T>,
    val before: String? = null,
    @SerialName("session_date") val sessionDate: String? = null,
    @SerialName("start_time") val startTime: String? = null,
)

@Serializable
data class StudentChatThread(
    val id: String,
    @SerialName("session_date") val sessionDate: String,
    @SerialName("start_time") val startTime: String? = null,
    val status: String,
    val unread: Int,
)

@Serializable
data class StudentChatMessage(
    val id: String,
    val body: String,
    val mine: Boolean,
    @SerialName("created_at") val createdAt: String,
    val edited: Boolean,
    val read: Boolean,
    val version: String? = null,
)

@Serializable
data class StudentChatWrite(
    @SerialName("session_id") val sessionId: String,
    val body: String? = null,
    @SerialName("request_key") val requestKey: String? = null,
    @SerialName("message_id") val messageId: String? = null,
    val version: String? = null,
    val through: String? = null,
)

@Serializable
data class StudentChatSaved(val saved: Boolean)
