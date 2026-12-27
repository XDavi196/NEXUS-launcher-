package com.nexus.launcher

import android.content.Intent
import android.graphics.BitmapFactory
import android.os.BatteryManager
import android.os.Build
import android.os.Bundle
import android.view.KeyEvent
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

enum class Section(val label: String, val icon: ImageVector) {
    GAMES("Jogos", Icons.Filled.PlayArrow),
    TROPHIES("Conquistas", Icons.Filled.Star),
    SHOP("NEX Shop", Icons.Filled.ShoppingCart),
    SETTINGS("Ajustes", Icons.Filled.Settings)
}

class MainActivity : ComponentActivity() {
    private val shop: ShopRepository = UnconfiguredShopRepository()
    private var section by mutableStateOf(Section.GAMES)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val secrets = Secrets(this)
        val prefs = getPreferences(MODE_PRIVATE)
        setContent {
            var folder by remember { mutableStateOf(prefs.getString("folder", "") ?: "") }
            var games by remember { mutableStateOf(emptyList<String>()) }
            var title by remember { mutableStateOf("NEXUS") }
            var message by remember { mutableStateOf("") }
            var covers by remember { mutableIntStateOf(0) }
            val scope = rememberCoroutineScope()
            LaunchedEffect(folder) {
                games = withContext(Dispatchers.IO) { listRoms(this@MainActivity, folder) }
            }
            val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri ->
                if (uri != null) {
                    contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
                    folder = uri.toString()
                    prefs.edit().putString("folder", folder).apply()
                }
            }
            fun run(task: () -> String) {
                scope.launch {
                    message = "Buscando..."
                    message = withContext(Dispatchers.IO) {
                        // Sem detalhes da exceção: a URL pode conter a chave.
                        runCatching(task).getOrElse { "Falhou. Confira a internet e a chave." }
                    }
                    covers++
                }
            }
            MaterialTheme(colorScheme = darkColorScheme()) {
                Surface(color = Color.Transparent, contentColor = Color.White, modifier = Modifier.fillMaxSize()
                    .background(Brush.linearGradient(listOf(Color(0xFF1B2448), Color(0xFF3B2A63))))) {
                    Column(Modifier.safeDrawingPadding().padding(horizontal = 24.dp, vertical = 8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally) {
                        TopBar(if (section == Section.GAMES) title else section.label)
                        Box(Modifier.weight(1f).fillMaxWidth().padding(vertical = 8.dp)
                            .background(Color.White.copy(alpha = 0.08f), RoundedCornerShape(24.dp)).padding(8.dp),
                            contentAlignment = Alignment.Center) {
                            when (section) {
                                Section.GAMES -> if (games.isEmpty()) {
                                    Button(onClick = { picker.launch(null) }) { Text("Escolher pasta de ROMs") }
                                } else {
                                    LazyHorizontalGrid(GridCells.Fixed(3), Modifier.fillMaxSize(),
                                        contentPadding = PaddingValues(8.dp),
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                        verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                        items(games) { game ->
                                            GameTile(game, covers, { title = game.substringBeforeLast('.') }) {
                                                val key = secrets.get("sgdb")
                                                if (key.isEmpty()) message = "Coloque a chave do SteamGridDB em Ajustes"
                                                else run { fetchCover(this@MainActivity, game, key) }
                                            }
                                        }
                                    }
                                }
                                Section.TROPHIES -> Button(onClick = {
                                    val user = secrets.get("raUser")
                                    val key = secrets.get("raKey")
                                    if (user.isEmpty() || key.isEmpty()) message = "Configure o RetroAchievements em Ajustes"
                                    else run { fetchPoints(user, key) }
                                }) { Text("Atualizar meus pontos") }
                                Section.SHOP -> Text(shop.state().message())
                                Section.SETTINGS -> Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Button(onClick = { picker.launch(null) }) { Text("Pasta de ROMs") }
                                    KeyField(secrets, "sgdb", "Chave da API do SteamGridDB", true)
                                    KeyField(secrets, "raUser", "Usuário do RetroAchievements", false)
                                    KeyField(secrets, "raKey", "Web API Key do RetroAchievements", true)
                                }
                            }
                        }
                        Text(message, fontSize = 13.sp)
                        Row(verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                            Text("L1", fontSize = 12.sp)
                            Section.entries.forEach { s ->
                                IconButton(onClick = { section = s; message = "" }, modifier = Modifier.background(
                                    Color.White.copy(alpha = if (s == section) 0.35f else 0.08f), CircleShape)) {
                                    Icon(s.icon, s.label)
                                }
                            }
                            Text("R1     A  selecionar", fontSize = 12.sp)
                        }
                    }
                }
            }
        }
        if (Build.VERSION.SDK_INT >= 30) {
            window.insetsController?.hide(android.view.WindowInsets.Type.systemBars())
        }
    }

    override fun onKeyDown(keyCode: Int, event: KeyEvent): Boolean {
        val step = when (keyCode) {
            KeyEvent.KEYCODE_BUTTON_L1 -> -1
            KeyEvent.KEYCODE_BUTTON_R1 -> 1
            else -> return super.onKeyDown(keyCode, event)
        }
        val all = Section.entries
        section = all[(section.ordinal + step + all.size) % all.size]
        return true
    }
}

@Composable
fun GameTile(game: String, version: Int, onSelect: () -> Unit, onClick: () -> Unit) {
    val context = LocalContext.current
    var focused by remember { mutableStateOf(false) }
    val zoom by animateFloatAsState(if (focused) 1.08f else 1f, label = "zoom")
    val cover by produceState<ImageBitmap?>(null, game, version) {
        value = withContext(Dispatchers.IO) {
            BitmapFactory.decodeFile(coverFile(context, game).path)?.asImageBitmap()
        }
    }
    val shape = RoundedCornerShape(16.dp)
    Box(Modifier.aspectRatio(1f).scale(zoom)
        .onFocusChanged { focused = it.isFocused; if (it.isFocused) onSelect() }
        .border(3.dp, if (focused) Color(0xFF7CF58A) else Color.Transparent, shape)
        .clip(shape).background(Color.White.copy(alpha = 0.14f))
        .clickable { onSelect(); onClick() },
        contentAlignment = Alignment.Center) {
        val image = cover
        if (image != null) Image(image, game, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
        else Text(game.substringBeforeLast('.'), Modifier.padding(6.dp), fontSize = 11.sp,
            textAlign = TextAlign.Center, maxLines = 4, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
fun KeyField(secrets: Secrets, name: String, label: String, hidden: Boolean) {
    var value by remember { mutableStateOf(secrets.get(name)) }
    OutlinedTextField(value, { value = it; secrets.put(name, it) }, Modifier.fillMaxWidth(),
        label = { Text(label) }, singleLine = true,
        visualTransformation = if (hidden) PasswordVisualTransformation() else androidx.compose.ui.text.input.VisualTransformation.None)
}

@Composable
fun TopBar(title: String) {
    val battery = LocalContext.current.getSystemService(BatteryManager::class.java)
    var status by remember { mutableStateOf("") }
    LaunchedEffect(Unit) {
        val format = SimpleDateFormat("HH:mm | dd/MM", Locale.getDefault())
        while (true) {
            status = format.format(Date()) + " | " +
                battery.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY) + "%"
            delay(5_000)
        }
    }
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text("NEXUS", Modifier.weight(1f), fontWeight = FontWeight.Black)
        Text(title, Modifier.weight(2f), textAlign = TextAlign.Center, maxLines = 1,
            overflow = TextOverflow.Ellipsis, fontWeight = FontWeight.Bold)
        Text(status, Modifier.weight(1f), textAlign = TextAlign.End, fontSize = 12.sp)
    }
}
