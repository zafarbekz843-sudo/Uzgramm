package com.uzgram.app

import android.os.Bundle
import android.net.Uri
import android.provider.OpenableColumns
import java.io.File
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.platform.LocalContext
import com.uzgram.app.security.SecureCredentialsStore
import com.uzgram.app.telegram.TelegramClientManager
import com.uzgram.app.telegram.TelegramAuthState

private val TgBlue = Color(0xFF3390EC)
private val TgBg = Color(0xFF17212B)
private val TgPanel = Color(0xFF212D3B)
private val TgText = Color(0xFFF5F5F5)
private val TgMuted = Color(0xFF8A9AA9)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = android.graphics.Color.rgb(23,33,43)
        window.navigationBarColor = android.graphics.Color.rgb(23,33,43)
        setContent {
            MaterialTheme(colorScheme = darkColorScheme(primary=TgBlue, background=TgBg, surface=TgPanel)) {
                UzgramRoot()
            }
        }
    }
}

@Composable
private fun UzgramRoot() {
    val context = LocalContext.current
    val store = remember { SecureCredentialsStore(context) }
    val saved = remember {
        store.load() ?: if (BuildConfig.TELEGRAM_API_ID.isNotBlank() && BuildConfig.TELEGRAM_API_HASH.isNotBlank()) {
            store.save(BuildConfig.TELEGRAM_API_ID, BuildConfig.TELEGRAM_API_HASH)
            store.load()
        } else null
    }
    var apiId by remember { mutableStateOf(saved?.first.orEmpty()) }
    var apiHash by remember { mutableStateOf(saved?.second.orEmpty()) }
    var configured by remember { mutableStateOf(saved != null) }
    val manager = remember { TelegramClientManager(context) }
    val auth by manager.authState.collectAsState()
    var phone by remember { mutableStateOf("") }
    var code by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var emailCode by remember { mutableStateOf("") }
    LaunchedEffect(configured) { if (configured) manager.start() }

    Surface(Modifier.fillMaxSize(), color=TgBg) {
        if (!configured) {
            Column(Modifier.fillMaxSize().padding(24.dp), verticalArrangement=Arrangement.Center) {
                BrandHeader()
                Spacer(Modifier.height(28.dp))
                Text("Bir martalik API sozlamasi", color=TgText, fontSize=21.sp, fontWeight=FontWeight.Bold)
                Text("API konfiguratsiya buildga kiritilmagan. Loyiha egasi GitHub Actions secrets orqali bir marta sozlashi kerak.", color=TgMuted, fontSize=13.sp)
                Spacer(Modifier.height(18.dp))
                OutlinedTextField(apiId,{apiId=it.filter(Char::isDigit)},label={Text("API ID")},keyboardOptions=KeyboardOptions(keyboardType=KeyboardType.Number),singleLine=true,modifier=Modifier.fillMaxWidth())
                Spacer(Modifier.height(10.dp))
                OutlinedTextField(apiHash,{apiHash=it.trim()},label={Text("API Hash")},visualTransformation=PasswordVisualTransformation(),singleLine=true,modifier=Modifier.fillMaxWidth())
                Spacer(Modifier.height(16.dp))
                Button(onClick={ if(apiId.isNotBlank() && apiHash.length>=20){store.save(apiId,apiHash);configured=true} },modifier=Modifier.fillMaxWidth()) { Text("Davom etish") }
            }
        } else {
            when (val state = auth) {
                TelegramAuthState.Ready -> TelegramHome(manager)
                TelegramAuthState.WaitingForPhone, TelegramAuthState.Starting, TelegramAuthState.WaitingForParameters -> AuthScaffold(
                    title="Telegram’ga kirish", subtitle="Telefon raqamingizni xalqaro formatda kiriting.",
                    value=phone, onValue={phone=it}, label="Telefon raqami (+998...)",
                    keyboard=KeyboardType.Phone, action="Davom etish", onAction={manager.submitPhone(phone)}
                )
                TelegramAuthState.WaitingForCode -> AuthScaffold(
                    title="Tasdiqlash kodi", subtitle="Telegram yuborgan login kodini kiriting.",
                    value=code,onValue={code=it},label="Kirish kodi",keyboard=KeyboardType.Number,
                    action="Tasdiqlash",onAction={manager.submitCode(code)}
                )
                TelegramAuthState.WaitingForPassword -> AuthScaffold(
                    title="Ikki bosqichli himoya",subtitle="Telegram parolingizni kiriting.",
                    value=password,onValue={password=it},label="Parol",keyboard=KeyboardType.Password,
                    action="Kirish",onAction={manager.submitPassword(password)},secret=true
                )
                TelegramAuthState.WaitingForEmail -> AuthScaffold(
                    title="Email manzil",subtitle="Telegram so‘ragan email manzilingizni kiriting.",
                    value=email,onValue={email=it},label="Email",keyboard=KeyboardType.Email,
                    action="Davom etish",onAction={manager.submitEmail(email)}
                )
                TelegramAuthState.WaitingForEmailCode -> AuthScaffold(
                    title="Email kodi",subtitle="Email manzilingizga kelgan kodni kiriting.",
                    value=emailCode,onValue={emailCode=it},label="Email kodi",keyboard=KeyboardType.Number,
                    action="Tasdiqlash",onAction={manager.submitEmailCode(emailCode)}
                )
                is TelegramAuthState.Error -> AuthScaffold(
                    title="Ulanishda xatolik",subtitle=state.message,
                    value=phone,onValue={phone=it},label="Telefon raqami (+998...)",
                    keyboard=KeyboardType.Phone,action="Qayta urinish",onAction={manager.submitPhone(phone)}
                )
                else -> AuthScaffold(title="Telegram’ga ulanish",subtitle="Ulanish holati: $state",
                    value=phone,onValue={phone=it},label="Telefon raqami (+998...)",
                    keyboard=KeyboardType.Phone,action="Davom etish",onAction={manager.submitPhone(phone)})
            }
        }
    }
}

@Composable
private fun AuthScaffold(title:String, subtitle:String, value:String, onValue:(String)->Unit,
                         label:String, keyboard:KeyboardType, action:String, onAction:()->Unit,
                         secret:Boolean=false) {
    Column(Modifier.fillMaxSize().padding(horizontal=26.dp),verticalArrangement=Arrangement.Center,
        horizontalAlignment=Alignment.CenterHorizontally) {
        BrandHeader()
        Spacer(Modifier.height(38.dp))
        Text(title,color=TgText,fontSize=23.sp,fontWeight=FontWeight.Bold)
        Spacer(Modifier.height(8.dp))
        Text(subtitle,color=TgMuted,fontSize=14.sp)
        Spacer(Modifier.height(24.dp))
        OutlinedTextField(value,onValue,label={Text(label)},singleLine=true,
            keyboardOptions=KeyboardOptions(keyboardType=keyboard),
            visualTransformation=if(secret) PasswordVisualTransformation() else androidx.compose.ui.text.input.VisualTransformation.None,
            modifier=Modifier.fillMaxWidth())
        Spacer(Modifier.height(16.dp))
        Button(onClick=onAction,modifier=Modifier.fillMaxWidth(),shape=RoundedCornerShape(24.dp)) { Text(action) }
    }
}

@Composable
private fun TelegramHome(manager: TelegramClientManager) {
    val context = LocalContext.current
    val chats by manager.chats.collectAsState()
    val messages by manager.messages.collectAsState()
    val operationError by manager.operationError.collectAsState()
    val commandError by manager.commandError.collectAsState()
    var selectedChat by remember { mutableStateOf<com.uzgram.app.telegram.ChatItem?>(null) }
    var draft by remember { mutableStateOf("") }
    var showEmoji by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }
    var selectedFilter by remember { mutableStateOf("ALL") }
    val photoPicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        val chatId = selectedChat?.id
        if (uri != null && chatId != null) {
            copyUriToCache(context, uri)?.let { manager.sendPhoto(chatId, it.absolutePath, draft) }
            draft = ""
        }
    }
    val documentPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        val chatId = selectedChat?.id
        if (uri != null && chatId != null) {
            copyUriToCache(context, uri)?.let { manager.sendDocument(chatId, it.absolutePath, draft) }
            draft = ""
        }
    }
    BackHandler(enabled = selectedChat != null) { selectedChat = null }
    val visibleChats = remember(chats, searchQuery, selectedFilter) {
        chats.filter { chat ->
            val matchesSearch = searchQuery.isBlank() || chat.title.contains(searchQuery.trim(), ignoreCase = true) || chat.lastMessage.contains(searchQuery.trim(), ignoreCase = true)
            val matchesFilter = selectedFilter == "ALL" || chat.category == selectedFilter
            matchesSearch && matchesFilter
        }
    }
    LaunchedEffect(Unit) { manager.loadChats() }

    if (selectedChat != null) {
        Column(Modifier.fillMaxSize()) {
            if (commandError != null) {
                Text(commandError.orEmpty(), color=Color(0xFFFFB4AB), fontSize=12.sp, modifier=Modifier.fillMaxWidth().background(Color(0xFF4A2528)).padding(10.dp))
            }
            Row(Modifier.fillMaxWidth().height(58.dp).background(TgPanel).padding(horizontal=14.dp),
                verticalAlignment=Alignment.CenterVertically) {
                Text("‹", color=TgText, fontSize=32.sp, modifier=Modifier.clickable { selectedChat = null })
                Spacer(Modifier.width(18.dp))
                Text(selectedChat!!.title, color=TgText, fontSize=18.sp, fontWeight=FontWeight.SemiBold)
            }
            if (operationError != null) {
                Text(operationError.orEmpty() + "  ✕", color=Color(0xFFFFB4AB), fontSize=12.sp,
                    modifier=Modifier.fillMaxWidth().background(Color(0xFF442222)).clickable { manager.clearOperationError() }.padding(horizontal=14.dp, vertical=8.dp))
            }
            androidx.compose.foundation.lazy.LazyColumn(
                modifier=Modifier.weight(1f).fillMaxWidth().padding(horizontal=10.dp),
                reverseLayout=false,
                contentPadding=PaddingValues(vertical=12.dp)
            ) {
                items(messages.size) { index ->
                    val message = messages[index]
                    Row(Modifier.fillMaxWidth(), horizontalArrangement=if(message.outgoing) Arrangement.End else Arrangement.Start) {
                        Surface(color=if(message.outgoing) Color(0xFF2B5278) else TgPanel,
                            shape=RoundedCornerShape(16.dp), modifier=Modifier.padding(vertical=3.dp).widthIn(max=300.dp)) {
                            Text(message.text, color=TgText, modifier=Modifier.padding(horizontal=12.dp, vertical=9.dp), fontSize=15.sp)
                        }
                    }
                }
            }
            if (showEmoji) {
                val emojis = listOf("😀","😁","😂","🥹","😊","😍","🥰","😘","😎","🤔","😭","😡","👍","👎","👏","🔥","❤️","💙","🎉","🙏","💯","🤝","😴","🤖")
                androidx.compose.foundation.lazy.LazyRow(
                    modifier=Modifier.fillMaxWidth().background(TgPanel).padding(horizontal=8.dp, vertical=10.dp),
                    horizontalArrangement=Arrangement.spacedBy(12.dp)
                ) { items(emojis.size) { index -> Text(emojis[index],fontSize=25.sp,modifier=Modifier.clickable { draft += emojis[index] }) } }
            }
            Row(Modifier.fillMaxWidth().background(TgPanel).padding(8.dp), verticalAlignment=Alignment.CenterVertically) {
                Text("＋",color=TgMuted,fontSize=25.sp,modifier=Modifier.clickable { photoPicker.launch("image/*") }.padding(horizontal=5.dp))
                Text("📎",fontSize=19.sp,modifier=Modifier.clickable { documentPicker.launch(arrayOf("*/*")) }.padding(horizontal=5.dp))
                Text("☺",color=TgMuted,fontSize=27.sp,modifier=Modifier.clickable { showEmoji = !showEmoji }.padding(horizontal=5.dp))
                OutlinedTextField(value=draft,onValueChange={draft=it},modifier=Modifier.weight(1f),
                    placeholder={Text("Xabar",color=TgMuted)},maxLines=4)
                Spacer(Modifier.width(8.dp))
                Button(onClick={manager.sendText(selectedChat!!.id,draft);draft="";showEmoji=false},enabled=draft.isNotBlank()) { Text("➤") }
            }
        }
    } else {
        Column(Modifier.fillMaxSize()) {
            if (commandError != null) {
                Text(commandError.orEmpty(), color=Color(0xFFFFB4AB), fontSize=12.sp, modifier=Modifier.fillMaxWidth().background(Color(0xFF4A2528)).padding(10.dp))
            }
            Row(Modifier.fillMaxWidth().height(58.dp).background(TgPanel).padding(horizontal=16.dp),
                verticalAlignment=Alignment.CenterVertically) {
                Text("☰",color=TgText,fontSize=25.sp)
                Spacer(Modifier.width(22.dp))
                Text("UZGRAM",color=TgText,fontSize=20.sp,fontWeight=FontWeight.Bold)
                Spacer(Modifier.weight(1f))
                Text("⌕",color=TgText,fontSize=27.sp)
            }
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                modifier = Modifier.fillMaxWidth().background(TgPanel).padding(horizontal=12.dp, vertical=8.dp),
                placeholder = { Text("Qidirish", color = TgMuted) },
                singleLine = true,
                shape = RoundedCornerShape(24.dp)
            )
            Row(Modifier.fillMaxWidth().background(TgPanel).padding(horizontal=10.dp, vertical=12.dp),
                horizontalArrangement=Arrangement.SpaceEvenly) {
                listOf("ALL" to "BARCHA", "PRIVATE" to "SHAXSIY", "GROUP" to "GURUHLAR", "CHANNEL" to "KANALLAR").forEach { (key, label) ->
                    Text(label, color=if(selectedFilter==key) TgBlue else TgMuted, fontSize=11.sp,
                        fontWeight=if(selectedFilter==key) FontWeight.Bold else FontWeight.Medium,
                        modifier=Modifier.clickable { selectedFilter=key }.padding(vertical=4.dp, horizontal=3.dp))
                }
            }
            if (visibleChats.isEmpty()) {
                Box(Modifier.fillMaxSize(),contentAlignment=Alignment.Center) {
                    Column(horizontalAlignment=Alignment.CenterHorizontally) {
                        Text("✉",fontSize=48.sp,color=TgMuted)
                        Text(if (searchQuery.isBlank()) "Chatlar topilmadi" else "Natija topilmadi",color=TgText,fontWeight=FontWeight.SemiBold)
                        Text(if (searchQuery.isBlank()) "Telegram chatlari shu yerda ko‘rinadi." else "Boshqa nom bilan qidirib ko‘ring.",color=TgMuted,fontSize=12.sp)
                    }
                }
            } else {
                androidx.compose.foundation.lazy.LazyColumn(Modifier.fillMaxSize()) {
                    items(visibleChats.size) { index ->
                        val chat = visibleChats[index]
                        Row(Modifier.fillMaxWidth().clickable { selectedChat=chat; manager.openChat(chat.id) }.padding(horizontal=14.dp, vertical=11.dp),
                            verticalAlignment=Alignment.CenterVertically) {
                            Box(Modifier.size(48.dp).background(TgBlue,CircleShape),contentAlignment=Alignment.Center) {
                                Text(chat.title.take(1).uppercase(),color=Color.White,fontSize=20.sp,fontWeight=FontWeight.Bold)
                            }
                            Spacer(Modifier.width(12.dp))
                            Column(Modifier.weight(1f)) {
                                Text(chat.title,color=TgText,fontSize=16.sp,fontWeight=FontWeight.SemiBold,maxLines=1)
                                Text(chat.lastMessage.ifBlank { " " },color=TgMuted,fontSize=13.sp,maxLines=1)
                            }
                            if(chat.unreadCount>0) {
                                Box(Modifier.background(TgBlue,CircleShape).padding(horizontal=7.dp, vertical=3.dp)) {
                                    Text(chat.unreadCount.toString(),color=Color.White,fontSize=11.sp)
                                }
                            }
                        }
                        Divider(color=Color(0xFF263746), thickness=0.5.dp)
                    }
                }
            }
        }
    }
}

@Composable
private fun BrandHeader() {
    Row(verticalAlignment=Alignment.CenterVertically) {
        Box(Modifier.size(54.dp).background(TgBlue,CircleShape),contentAlignment=Alignment.Center) {
            Text("U",color=Color.White,fontSize=30.sp,fontWeight=FontWeight.Black)
        }
        Spacer(Modifier.width(14.dp))
        Column {
            Text("UZGRAM",color=TgText,fontSize=28.sp,fontWeight=FontWeight.Black)
            Text("Telegram client",color=TgMuted,fontSize=12.sp)
        }
    }
}


private fun copyUriToCache(context: android.content.Context, uri: Uri): File? {
    return runCatching {
        val displayName = context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
            ?.use { cursor -> if (cursor.moveToFirst()) cursor.getString(0) else null }
            ?.substringAfterLast('/')?.replace(Regex("[^A-Za-z0-9._-]"), "_")
            ?.take(80)
            ?.takeIf { it.isNotBlank() }
            ?: ("upload_" + System.currentTimeMillis())
        val safeName = if (displayName.contains('.')) displayName else displayName + ".bin"
        val target = File(context.cacheDir, "uzgram_" + System.currentTimeMillis() + "_" + safeName)
        context.contentResolver.openInputStream(uri)?.use { input ->
            target.outputStream().use { output -> input.copyTo(output) }
        } ?: return null
        target
    }.getOrNull()
}
