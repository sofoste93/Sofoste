package de.sofoste.app.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import de.sofoste.app.data.model.StudentChatMessage
import de.sofoste.app.data.model.StudentChatThread
import de.sofoste.app.data.remote.SofosteApiException
import java.util.UUID
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

internal data class StudentChatCopy(
    val title: String,
    val back: String,
    val refresh: String,
    val older: String,
    val emptyThreads: String,
    val emptyMessages: String,
    val you: String,
    val message: String,
    val send: String,
    val edit: String,
    val save: String,
    val cancel: String,
    val edited: String,
    val read: String,
    val unread: String,
    val markRead: String,
    val failure: String,
)

internal fun studentChatCopy(language: AppLanguage): StudentChatCopy = when (language) {
    AppLanguage.English -> StudentChatCopy("Messages", "All conversations", "Refresh", "Show older",
        "No lesson conversations yet.", "Start the conversation with Sofoste.", "You", "Your message",
        "Send", "Edit", "Save", "Cancel", "Edited", "Read", "unread", "Mark as read", "Unable to load or save messages. Try again.")
    AppLanguage.French -> StudentChatCopy("Messages", "Toutes les conversations", "Actualiser", "Voir les plus anciens",
        "Aucune conversation de cours pour le moment.", "Écris à Sofoste pour ouvrir la conversation.", "Toi", "Ton message",
        "Envoyer", "Modifier", "Enregistrer", "Annuler", "Modifié", "Lu", "non lu(s)", "Marquer comme lu", "Les messages sont indisponibles. Réessaie.")
    AppLanguage.German -> StudentChatCopy("Nachrichten", "Alle Unterhaltungen", "Aktualisieren", "Ältere anzeigen",
        "Es gibt noch keine Unterrichtsunterhaltungen.", "Schreib Sofoste, um das Gespräch zu beginnen.", "Du", "Deine Nachricht",
        "Senden", "Bearbeiten", "Speichern", "Abbrechen", "Bearbeitet", "Gelesen", "ungelesen", "Als gelesen markieren", "Die Nachrichten konnten nicht geladen oder gespeichert werden. Versuche es erneut.")
}

@Composable
internal fun StudentChat(
    language: AppLanguage,
    sessionId: String?,
    onSelect: (String?) -> Unit,
    onExit: () -> Unit,
    viewModel: SofosteViewModel,
    modifier: Modifier,
) {
    val copy = studentChatCopy(language)
    val scope = rememberCoroutineScope()
    var threads by remember(language, sessionId) { mutableStateOf(emptyList<StudentChatThread>()) }
    var messages by remember(language, sessionId) { mutableStateOf(emptyList<StudentChatMessage>()) }
    var before by remember(language, sessionId) { mutableStateOf<String?>(null) }
    var loading by remember(language, sessionId) { mutableStateOf(true) }
    var error by remember(language, sessionId) { mutableStateOf<String?>(null) }
    var draft by remember(sessionId) { mutableStateOf("") }
    var requestKey by remember(sessionId) { mutableStateOf<String?>(null) }
    var editing by remember(sessionId) { mutableStateOf<StudentChatMessage?>(null) }
    var editDraft by remember(sessionId) { mutableStateOf("") }
    var lessonTime by remember(language, sessionId) { mutableStateOf<String?>(null) }

    suspend fun load(cursor: String? = null) {
        if (sessionId == null) {
            val page = viewModel.chatThreads(language, cursor)
            threads = if (cursor == null) page.items else (threads + page.items).distinctBy { it.id }
            before = page.before
        } else {
            val page = viewModel.chatMessages(language, sessionId, cursor)
            messages = if (cursor == null) page.items else (page.items + messages).distinctBy { it.id }
            before = page.before
            lessonTime = page.sessionDate?.let {
                listOfNotNull(localizedDate(it, language), page.startTime?.take(5)).joinToString(" · ")
            }
        }
    }

    suspend fun runChat(operation: suspend () -> Unit) {
        loading = true
        error = null
        try {
            operation()
        } catch (exception: CancellationException) {
            throw exception
        } catch (exception: Exception) {
            error = (exception as? SofosteApiException)?.apiMessage ?: copy.failure
        } finally {
            loading = false
        }
    }

    LaunchedEffect(language, sessionId) { runChat { load() } }
    BackHandler { if (sessionId == null) onExit() else onSelect(null) }

    Column(modifier.fillMaxSize().imePadding().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            TextButton(onClick = { if (sessionId == null) onExit() else onSelect(null) }) {
                Text(if (sessionId == null) "← Sofoste Academia" else "← " + copy.back)
            }
            TextButton(onClick = { scope.launch { runChat { load() } } }, enabled = !loading) { Text(copy.refresh) }
        }
        if (loading) LinearProgressIndicator(Modifier.fillMaxWidth())
        error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
        if (sessionId == null) {
            if (!loading && error == null && threads.isEmpty()) Text(copy.emptyThreads)
            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(threads, key = { it.id }) { thread ->
                    OutlinedButton(onClick = { onSelect(thread.id) }, modifier = Modifier.fillMaxWidth()) {
                        Column(Modifier.fillMaxWidth()) {
                            Text(listOfNotNull(localizedDate(thread.sessionDate, language), thread.startTime?.take(5)).joinToString(" · "))
                            if (thread.unread > 0) Text("${thread.unread} ${copy.unread}", fontWeight = FontWeight.Bold)
                        }
                    }
                }
                before?.let { cursor ->
                    item { TextButton(onClick = { scope.launch { runChat { load(cursor) } } }, enabled = !loading) { Text(copy.older) } }
                }
            }
        } else {
            lessonTime?.let { Text(it, style = MaterialTheme.typography.titleMedium) }
            val list = rememberLazyListState()
            LaunchedEffect(messages.lastOrNull()?.id) {
                if (messages.isNotEmpty()) list.scrollToItem(0)
            }
            LazyColumn(
                state = list, reverseLayout = true, modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                if (!loading && error == null && messages.isEmpty()) item { Text(copy.emptyMessages) }
                items(messages.asReversed(), key = { it.id }) { message ->
                    Column(Modifier.fillMaxWidth()) {
                        StudentChatBubble(
                            message, copy, !loading,
                            onEdit = { editing = message; editDraft = message.body },
                            modifier = Modifier.fillMaxWidth(0.92f)
                                .align(if (message.mine) Alignment.End else Alignment.Start),
                        )
                    }
                }
                before?.let { cursor ->
                    item { TextButton(onClick = { scope.launch { runChat { load(cursor) } } }, enabled = !loading) { Text(copy.older) } }
                }
            }
            val unread = messages.lastOrNull { !it.mine && !it.read }
            if (unread != null) {
                TextButton(enabled = !loading, onClick = {
                    scope.launch { runChat { viewModel.readChat(language, sessionId, unread.id); load() } }
                }) { Text(copy.markRead) }
            }
            if (editing != null) Text(copy.edit, fontWeight = FontWeight.Bold)
            OutlinedTextField(
                value = if (editing == null) draft else editDraft,
                onValueChange = { value ->
                    if (value.codePointCount(0, value.length) <= 2000) {
                        if (editing == null) { draft = value; requestKey = null } else { editDraft = value }
                    }
                },
                enabled = !loading,
                label = { Text(copy.message) },
                modifier = Modifier.fillMaxWidth(),
                minLines = 2,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (editing != null) {
                    TextButton(enabled = !loading, onClick = { editing = null; editDraft = "" }) { Text(copy.cancel) }
                }
                Button(enabled = !loading && (if (editing == null) draft else editDraft).isNotBlank(), onClick = {
                    scope.launch {
                        runChat {
                            val editedMessage = editing
                            if (editedMessage == null) {
                                val key = requestKey ?: (UUID.randomUUID().toString() + UUID.randomUUID()).replace("-", "")
                                requestKey = key
                                viewModel.sendChat(language, sessionId, draft, key)
                                draft = ""
                                requestKey = null
                            } else {
                                try {
                                    viewModel.editChat(language, sessionId, editedMessage.id, editDraft, requireNotNull(editedMessage.version))
                                } catch (exception: SofosteApiException) {
                                    if (exception.status == 409) {
                                        load()
                                        messages.firstOrNull { it.id == editedMessage.id }?.let { editing = it }
                                    }
                                    throw exception
                                }
                                editDraft = ""
                                editing = null
                            }
                            load()
                        }
                    }
                }) { Text(if (editing == null) copy.send else copy.save) }
            }
        }
    }
}

@Composable
private fun StudentChatBubble(
    message: StudentChatMessage,
    copy: StudentChatCopy,
    enabled: Boolean,
    onEdit: () -> Unit,
    modifier: Modifier,
) {
    Surface(
        color = if (message.mine) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.surfaceVariant,
        shape = RoundedCornerShape(16.dp),
        modifier = modifier,
    ) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(if (message.mine) copy.you else "Sofoste", fontWeight = FontWeight.Bold)
            Text(message.body)
            val details = listOfNotNull(
                message.createdAt.take(16) + " UTC",
                copy.edited.takeIf { message.edited },
                copy.read.takeIf { message.mine && message.read },
            )
            Text(details.joinToString(" · "), style = MaterialTheme.typography.labelSmall)
            if (message.mine && message.version != null) {
                TextButton(enabled = enabled, onClick = onEdit) { Text(copy.edit) }
            }
        }
    }
}
