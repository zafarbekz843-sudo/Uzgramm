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

/** Owns TDLib and translates authorization updates into app state. */
class TelegramClientManager(context: Context) {
    private val appContext = context.applicationContext
    private val credentialsStore = SecureCredentialsStore(appContext)
    private val _authState = MutableStateFlow<TelegramAuthState>(TelegramAuthState.Starting)
    val authState: StateFlow<TelegramAuthState> = _authState.asStateFlow()

    @Volatile private var client: Client? = null
    @Volatile private var started = false

    @Synchronized
    fun start() {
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
            if (update is TdApi.UpdateAuthorizationState) {
                handleAuthorizationState(update.authorizationState, apiId, credentials.second)
            }
        }, { error ->
            _authState.value = TelegramAuthState.Error(error.message ?: "TDLib callback xatosi")
        }, { error ->
            _authState.value = TelegramAuthState.Error(error.message ?: "TDLib xatosi")
        })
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

    @Synchronized
    fun close() {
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
                request.applicationVersion = "UZGRAM 0.1.0"
                send(request)
            }
            is TdApi.AuthorizationStateWaitPhoneNumber -> _authState.value = TelegramAuthState.WaitingForPhone
            is TdApi.AuthorizationStateWaitCode -> _authState.value = TelegramAuthState.WaitingForCode
            is TdApi.AuthorizationStateWaitPassword -> _authState.value = TelegramAuthState.WaitingForPassword
            is TdApi.AuthorizationStateWaitEmailAddress -> _authState.value = TelegramAuthState.WaitingForEmail
            is TdApi.AuthorizationStateWaitEmailCode -> _authState.value = TelegramAuthState.WaitingForEmailCode
            is TdApi.AuthorizationStateReady -> _authState.value = TelegramAuthState.Ready
            is TdApi.AuthorizationStateClosed -> {
                _authState.value = TelegramAuthState.Other("Telegram ulanishi yopildi")
                started = false
            }
            else -> _authState.value = TelegramAuthState.Other(state.toString())
        }
    }

    private fun send(function: TdApi.Function<*>) {
        val activeClient = client
        if (activeClient == null) {
            _authState.value = TelegramAuthState.Error("TDLib hali ishga tushmagan.")
            return
        }
        activeClient.send(function) { result ->
            if (result is TdApi.Error) _authState.value = TelegramAuthState.Error(result.message)
        }
    }
}
