package com.uzgram.app.telegram

import android.content.Context
import android.os.Build
import com.uzgram.app.security.SecureCredentialsStore
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.drinkless.tdlib.Client
import org.drinkless.tdlib.TdApi
import java.io.File

data class ChatItem(val id: Long, val title: String, val lastMessage: String, val unreadCount: Int, val lastMessageDate: Int, val category: String)
data class MessageItem(val id: Long, val text: String, val outgoing: Boolean, val date: Int)

sealed interface TelegramAuthState {
    data object Starting : TelegramAuthState
    data object WaitingForParameters : TelegramAuthState
    data object WaitingForPhone : TelegramAuthState
    data object WaitingForCode : TelegramAuthState
    data object WaitingForPassword : TelegramAuthState
    data object WaitingForEmail : TelegramAuthState
    data object WaitingForEmailCode : TelegramAuthState
    data object Ready : TelegramAuthState
    data class Error(val message: String) : TelegramAuthState
    data class Other(val description: String) : TelegramAuthState
}

class TelegramClientManager(context: Context) {
    private val appContext = context.applicationContext
    private val credentialsStore = SecureCredentialsStore(appContext)
    private val _authState = MutableStateFlow<TelegramAuthState>(TelegramAuthState.Starting)
    val authState: StateFlow<TelegramAuthState> = _authState.asStateFlow()
    private val _chats = MutableStateFlow<List<ChatItem>>(emptyList())
    val chats: StateFlow<List<ChatItem>> = _chats.asStateFlow()
    private val _messages = MutableStateFlow<List<MessageItem>>(emptyList())
    val messages: StateFlow<List<MessageItem>> = _messages.asStateFlow()
    private val _operationError = MutableStateFlow<String?>(null)
    val operationError: StateFlow<String?> = _operationError.asStateFlow()

    fun clearOperationError() { _operationError.value = null }
    private val _commandError = MutableStateFlow<String?>(null)
    val commandError: StateFlow<String?> = _commandError.asStateFlow()
    private val chatCache = LinkedHashMap<Long, TdApi.Chat>()
    private val messageCache = LinkedHashMap<Long, TdApi.Message>()

    @Volatile private var client: Client? = null
    @Volatile private var started = false
    @Volatile private var activeChatId: Long? = null

    @Synchronized fun start() {
        if (started) return
        val credentials = credentialsStore.load()
        if (credentials == null) {
            _authState.value = TelegramAuthState.Error("API sozlamalari topilmadi.")
            return
        }
        val apiId = credentials.first.toIntOrNull()
        if (apiId == null || credentials.second.isBlank()) {
            _authState.value = TelegramAuthState.Error("API ID yoki API Hash noto‘g‘ri.")
            return
        }
        started = true
        client = Client.create({ update ->
            when (update) {
                is TdApi.UpdateAuthorizationState -> handleAuthorizationState(update.authorizationState, apiId, credentials.second)
                is TdApi.UpdateNewChat -> synchronized(chatCache) {
                    chatCache[update.chat.id] = update.chat
                    publishChats()
                }
                is TdApi.UpdateChatTitle -> synchronized(chatCache) {
                    chatCache[update.chatId]?.title = update.title
                    publishChats()
                }
                is TdApi.UpdateChatLastMessage -> synchronized(chatCache) {
                    chatCache[update.chatId]?.lastMessage = update.lastMessage
                    publishChats()
                }
                is TdApi.UpdateChatReadInbox -> synchronized(chatCache) {
                    chatCache[update.chatId]?.unreadCount = update.unreadCount
                    publishChats()
                }
                is TdApi.UpdateNewMessage -> synchronized(messageCache) {
                    if (update.message.chatId == activeChatId) {
                        messageCache[update.message.id] = update.message
                        publishMessages()
                    }
                }
            }
        }, { error ->
            _authState.value = TelegramAuthState.Error(error.message ?: "TDLib callback xatosi")
        }, { error ->
            _authState.value = TelegramAuthState.Error(error.message ?: "TDLib xatosi")
        })
    }

    fun loadChats() {
        send(TdApi.GetChats(TdApi.ChatListMain(), 100)) { result ->
            if (result is TdApi.Chats) {
                // GetChats returns IDs. Fetch each Chat object explicitly so the UI
                // does not remain empty while waiting for UpdateNewChat broadcasts.
                result.chatIds.forEach { chatId ->
                    send(TdApi.GetChat(chatId)) { chatResult ->
                        if (chatResult is TdApi.Chat) {
                            synchronized(chatCache) {
                                chatCache[chatResult.id] = chatResult
                                publishChats()
                            }
                        }
                    }
                }
            }
        }
    }

    fun openChat(chatId: Long) {
        activeChatId = chatId
        synchronized(messageCache) {
            messageCache.clear()
            publishMessages()
        }
        send(TdApi.OpenChat(chatId))
        send(TdApi.GetChatHistory(chatId, 0L, 0, 50, false)) { result ->
            if (result is TdApi.Messages) synchronized(messageCache) {
                result.messages.forEach { messageCache[it.id] = it }
                publishMessages()
            }
        }
    }

    fun sendText(chatId: Long, text: String) {
        if (text.isBlank()) return
        val content = TdApi.InputMessageText(TdApi.FormattedText(text.trim(), null), null, true)
        send(TdApi.SendMessage(chatId, null, null, null, null, content))
    }

    fun sendPhoto(chatId: Long, localPath: String, caption: String = "") {
        val content = TdApi.InputMessagePhoto(
            TdApi.InputFileLocal(localPath), null, intArrayOf(), 0, 0,
            caption.takeIf { it.isNotBlank() }?.let { TdApi.FormattedText(it, null) },
            false, null, false
        )
        send(TdApi.SendMessage(chatId, null, null, null, null, content))
    }

    fun sendDocument(chatId: Long, localPath: String, caption: String = "") {
        val content = TdApi.InputMessageDocument(
            TdApi.InputFileLocal(localPath), null, false,
            caption.takeIf { it.isNotBlank() }?.let { TdApi.FormattedText(it, null) }
        )
        send(TdApi.SendMessage(chatId, null, null, null, null, content))
    }

    fun submitPhone(phone: String) {
        if (phone.isNotBlank()) send(TdApi.SetAuthenticationPhoneNumber(phone.trim(), null))
    }

    fun submitCode(code: String) {
        if (code.isNotBlank()) send(TdApi.CheckAuthenticationCode(code.trim()))
    }

    fun submitPassword(password: String) {
        if (password.isNotBlank()) send(TdApi.CheckAuthenticationPassword(password))
    }

    fun submitEmail(email: String) {
        if (email.isNotBlank()) send(TdApi.SetAuthenticationEmailAddress(email.trim()))
    }

    fun submitEmailCode(code: String) {
        if (code.isNotBlank()) send(TdApi.CheckAuthenticationEmailCode(TdApi.EmailAddressAuthenticationCode(code.trim())))
    }

    @Synchronized fun close() {
        client?.send(TdApi.Close()) { }
        client = null
        started = false
    }

    private fun handleAuthorizationState(state: TdApi.AuthorizationState, apiId: Int, apiHash: String) {
        when (state) {
            is TdApi.AuthorizationStateWaitTdlibParameters -> {
                _authState.value = TelegramAuthState.WaitingForParameters
                val database = File(appContext.filesDir, "tdlib").apply { mkdirs() }
                val files = File(appContext.filesDir, "tdlib_files").apply { mkdirs() }
                val request = TdApi.SetTdlibParameters()
                request.databaseDirectory = database.absolutePath
                request.filesDirectory = files.absolutePath
                request.useFileDatabase = true
                request.useChatInfoDatabase = true
                request.useMessageDatabase = true
                request.useSecretChats = false
                request.apiId = apiId
                request.apiHash = apiHash
                request.systemLanguageCode = appContext.resources.configuration.locales[0].language.ifBlank { "en" }
                request.deviceModel = "${Build.MANUFACTURER} ${Build.MODEL}".take(64)
                request.systemVersion = "Android ${Build.VERSION.RELEASE}"
                request.applicationVersion = "UZGRAM 0.2.0"
                send(request)
            }
            is TdApi.AuthorizationStateWaitPhoneNumber -> _authState.value = TelegramAuthState.WaitingForPhone
            is TdApi.AuthorizationStateWaitCode -> _authState.value = TelegramAuthState.WaitingForCode
            is TdApi.AuthorizationStateWaitPassword -> _authState.value = TelegramAuthState.WaitingForPassword
            is TdApi.AuthorizationStateWaitEmailAddress -> _authState.value = TelegramAuthState.WaitingForEmail
            is TdApi.AuthorizationStateWaitEmailCode -> _authState.value = TelegramAuthState.WaitingForEmailCode
            is TdApi.AuthorizationStateReady -> {
                _authState.value = TelegramAuthState.Ready
                loadChats()
            }
            is TdApi.AuthorizationStateClosed -> {
                _authState.value = TelegramAuthState.Other("Telegram ulanishi yopildi")
                started = false
            }
            else -> _authState.value = TelegramAuthState.Other(state.toString())
        }
    }

    private fun publishChats() {
        _chats.value = chatCache.values.map { chat ->
            ChatItem(chat.id, chat.title, messageText(chat.lastMessage), chat.unreadCount, chat.lastMessage?.date ?: 0, when (val type = chat.type) { is TdApi.ChatTypePrivate, is TdApi.ChatTypeSecret -> "PRIVATE"; is TdApi.ChatTypeBasicGroup -> "GROUP"; is TdApi.ChatTypeSupergroup -> if (type.isChannel) "CHANNEL" else "GROUP"; else -> "OTHER" })
        }.sortedWith(compareByDescending<ChatItem> { it.lastMessageDate }.thenBy { it.title.lowercase() })
    }

    private fun publishMessages() {
        _messages.value = messageCache.values.sortedWith(compareBy<TdApi.Message> { it.date }.thenBy { it.id }).map { message ->
            MessageItem(message.id, messageText(message), message.isOutgoing, message.date)
        }
    }

    private fun messageText(message: TdApi.Message?): String = when (val content = message?.content) {
        is TdApi.MessageText -> content.text.text
        is TdApi.MessagePhoto -> "📷 Rasm"
        is TdApi.MessageVideo -> "🎬 Video"
        is TdApi.MessageVoiceNote -> "🎤 Ovozli xabar"
        is TdApi.MessageDocument -> "📎 Fayl"
        is TdApi.MessageSticker -> "😊 Stiker"
        else -> if (message == null) "" else "Xabar"
    }

    private fun send(function: TdApi.Function<*>, handler: ((TdApi.Object) -> Unit)? = null) {
        val activeClient = client
        if (activeClient == null) {
            _authState.value = TelegramAuthState.Error("TDLib hali ishga tushmagan.")
            return
        }
        activeClient.send(function) { result ->
            if (result is TdApi.Error) {
                // A failed chat command must not replace a valid Telegram login state.
                _commandError.value = result.message
            } else {
                _commandError.value = null
                handler?.invoke(result)
            }
        }
    }
}
