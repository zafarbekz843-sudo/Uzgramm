package com.uzgram.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalContext
import com.uzgram.app.security.SecureCredentialsStore
import com.uzgram.app.telegram.TelegramClientManager
import com.uzgram.app.telegram.TelegramAuthState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val Night = Color(0xFF080D17)
private val Panel = Color(0xFF111B2B)
private val Cyan = Color(0xFF28D7F2)
private val Muted = Color(0xFF91A2B8)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = android.graphics.Color.rgb(8, 13, 23)
        window.navigationBarColor = android.graphics.Color.rgb(8, 13, 23)
        setContent {
            MaterialTheme(colorScheme = darkColorScheme(primary = Cyan, background = Night, surface = Panel)) {
                UzgramRoot()
            }
        }
    }
}

@Composable
private fun UzgramRoot() {
    val context = LocalContext.current
    val credentialsStore = remember { SecureCredentialsStore(context) }
    val savedCredentials = remember { credentialsStore.load() }
    var apiId by remember { mutableStateOf(savedCredentials?.first.orEmpty()) }
    var apiHash by remember { mutableStateOf(savedCredentials?.second.orEmpty()) }
    var configured by remember { mutableStateOf(savedCredentials != null) }
    var phone by remember { mutableStateOf("") }
    var notice by remember { mutableStateOf("Telegram ulanishi tayyorlanmoqda.") }
    val telegramManager = remember { TelegramClientManager(LocalContext.current) }
    val authState by telegramManager.authState.collectAsState()
    LaunchedEffect(configured) { if (configured) telegramManager.start() }

    Surface(Modifier.fillMaxSize(), color = Night) {
        if (!configured) {
            Column(
                Modifier.fillMaxSize().padding(24.dp),
                verticalArrangement = Arrangement.Center
            ) {
                BrandHeader()
                Spacer(Modifier.height(34.dp))
                Text("Telegram API sozlamalari", color = Color.White, fontSize = 21.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(8.dp))
                Text("API ID va API Hash faqat shu qurilmada shifrlangan holda saqlanadi. Ularni chatga yoki GitHub’ga yubormang.", color = Muted, fontSize = 13.sp)
                Spacer(Modifier.height(22.dp))
                OutlinedTextField(
                    value = apiId,
                    onValueChange = { apiId = it.filter(Char::isDigit) },
                    label = { Text("API ID") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )
                Spacer(Modifier.height(12.dp))
                OutlinedTextField(
                    value = apiHash,
                    onValueChange = { apiHash = it.trim() },
                    label = { Text("API Hash") },
                    visualTransformation = PasswordVisualTransformation(),
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )
                Spacer(Modifier.height(18.dp))
                Button(
                    onClick = { if (apiId.isNotBlank() && apiHash.length >= 20) { credentialsStore.save(apiId, apiHash); configured = true } },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp)
                ) { Text("Davom etish") }
                Spacer(Modifier.height(10.dp))
                Text("Ma’lumotlar telefoningizdagi Android Keystore yordamida shifrlanib saqlanadi. Hozircha TDLib avtorizatsiyasi keyingi bosqichda ulanadi.", color = Muted, fontSize = 12.sp)
            }
        } else {
            Column(Modifier.fillMaxSize()) {
                Row(
                    Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    BrandMark()
                    Spacer(Modifier.width(12.dp))
                    Column {
                        Text("UZGRAM", color = Color.White, fontSize = 23.sp, fontWeight = FontWeight.Black)
                        Text("Telegram uchun yangi tajriba", color = Muted, fontSize = 11.sp)
                    }
                    Spacer(Modifier.weight(1f))
                    Text("⋮", color = Color.White, fontSize = 26.sp)
                }
                HorizontalDivider(color = Color(0xFF1B2A3E))
                Text("Telefon raqamingiz", color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(start = 20.dp, top = 24.dp))
                Text("Telegram akkauntingizga ulanish", color = Muted, modifier = Modifier.padding(start = 20.dp, top = 5.dp, bottom = 18.dp))
                OutlinedTextField(
                    value = phone,
                    onValueChange = { phone = it },
                    label = { Text("+998 …") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp),
                    singleLine = true
                )
                Spacer(Modifier.height(14.dp))
                Button(
                    onClick = { telegramManager.submitPhone(phone); notice = "Telegram kodi kutilmoqda..." },
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp),
                    shape = RoundedCornerShape(14.dp)
                ) { Text("Kirish") }
                Spacer(Modifier.height(16.dp))
                Text("Ulanish holati: " + authState.toString(), color = Muted, fontSize = 12.sp, modifier = Modifier.padding(horizontal = 20.dp))
                Text(notice, color = Muted, fontSize = 12.sp, modifier = Modifier.padding(horizontal = 20.dp))
                Spacer(Modifier.height(24.dp))
                Text("UZGRAM interfeys namunasi", color = Cyan, fontSize = 12.sp, modifier = Modifier.padding(horizontal = 20.dp))
                LazyColumn(Modifier.fillMaxWidth().weight(1f).padding(top = 10.dp)) {
                    items(listOf(
                        "Saqlangan xabarlar" to "Shaxsiy yozuvlaringiz",
                        "Telegram maslahatlari" to "Kanal · yangi xabarlar",
                        "UZGRAM yangiliklari" to "Ilova haqida xabarlar"
                    )) { item ->
                        Row(
                            Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 9.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(Modifier.size(48.dp).background(Panel, CircleShape), contentAlignment = Alignment.Center) {
                                Text(item.first.take(1), color = Cyan, fontWeight = FontWeight.Bold, fontSize = 19.sp)
                            }
                            Column(Modifier.padding(start = 13.dp).weight(1f)) {
                                Text(item.first, color = Color.White, fontWeight = FontWeight.SemiBold)
                                Text(item.second, color = Muted, fontSize = 12.sp)
                            }
                        }
                    }
                }
                Row(
                    Modifier.fillMaxWidth().background(Panel).padding(vertical = 13.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    listOf("Chatlar", "Kontaktlar", "Sozlamalar").forEach {
                        Text(it, color = if (it == "Chatlar") Cyan else Muted, fontSize = 12.sp)
                    }
                }
            }
        }
    }
}

@Composable
private fun BrandHeader() {
    Row(verticalAlignment = Alignment.CenterVertically) {
        BrandMark()
        Spacer(Modifier.width(14.dp))
        Column {
            Text("UZGRAM", color = Color.White, fontSize = 30.sp, fontWeight = FontWeight.Black)
            Text("YOUR TELEGRAM. YOUR STYLE.", color = Cyan, fontSize = 10.sp, letterSpacing = 2.sp)
        }
    }
}

@Composable
private fun BrandMark() {
    Box(Modifier.size(52.dp).background(Panel, RoundedCornerShape(17.dp)), contentAlignment = Alignment.Center) {
        Text("U", color = Cyan, fontSize = 30.sp, fontWeight = FontWeight.Black)
    }
}
