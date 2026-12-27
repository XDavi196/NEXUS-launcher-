package com.nexus.launcher

import android.os.BatteryManager
import android.os.Build
import android.os.Bundle
import android.view.KeyEvent
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.animation.core.*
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
import androidx.compose.ui.draw.scale
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.PI
import kotlin.math.sin
import kotlinx.coroutines.delay

enum class Mode(val label: String) { XMB("XMB"), VITA("OS Vita"), NORMAL("Normal") }
enum class Section(val label: String, val icon: ImageVector) {
    GAMES("Jogos", Icons.Filled.PlayArrow),
    SHOP("NEX Shop", Icons.Filled.ShoppingCart),
    SETTINGS("Ajustes", Icons.Filled.Settings)
}

class MainActivity : ComponentActivity() {
    private val shop: ShopRepository = UnconfiguredShopRepository()
    private var section by mutableStateOf(Section.GAMES)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val prefs = getPreferences(MODE_PRIVATE)
        setContent {
            var mode by remember {
                mutableStateOf(Mode.entries.firstOrNull { it.name == prefs.getString("mode", null) } ?: Mode.XMB)
            }
            MaterialTheme(colorScheme = darkColorScheme()) {
                val colors = when (mode) {
                    Mode.XMB -> listOf(Color(0xFF050F33), Color(0xFF12608A))
                    Mode.VITA -> listOf(Color(0xFF0C8BC4), Color(0xFF5B3E99))
                    Mode.NORMAL -> listOf(Color(0xFF17151F), Color(0xFF34284F))
                }
                Surface(color = Color.Transparent, contentColor = Color.White,
                    modifier = Modifier.fillMaxSize().background(Brush.linearGradient(colors))) {
                    if (mode == Mode.XMB) Wave()
                    Column(Modifier.safeDrawingPadding().padding(horizontal = 24.dp, vertical = 12.dp),
                        horizontalAlignment = Alignment.CenterHorizontally) {
                        StatusBar()
                        if (mode == Mode.XMB) Dock(mode)
                        Box(Modifier.weight(1f).fillMaxWidth()) {
                            Content(mode) {
                                mode = it
                                prefs.edit().putString("mode", it.name).apply()
                            }
                        }
                        if (mode != Mode.XMB) Dock(mode)
                        Text("L1 / R1  trocar seção     A  selecionar", fontSize = 12.sp,
                            color = Color.White.copy(alpha = 0.7f))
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

    @Composable
    private fun Dock(mode: Mode) {
        Row(Modifier.padding(8.dp).background(Color.Black.copy(alpha = 0.3f), CircleShape).padding(8.dp),
            horizontalArrangement = Arrangement.spacedBy(20.dp)) {
            Section.entries.forEach { s ->
                Tile(s.label, s.icon, s == section, 56, if (mode == Mode.NORMAL) 14 else 28) { section = s }
            }
        }
    }

    @Composable
    private fun Content(mode: Mode, setMode: (Mode) -> Unit) {
        val corner = if (mode == Mode.VITA) 60 else 18
        when (section) {
            Section.GAMES -> Column {
                Text("Biblioteca vazia", fontWeight = FontWeight.Bold)
                LazyVerticalGrid(GridCells.Adaptive(96.dp), Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(8.dp),
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    items(12) {
                        Box(Modifier.aspectRatio(1f).background(Color.White.copy(alpha = 0.07f), RoundedCornerShape(corner.dp))
                            .border(1.dp, Color.White.copy(alpha = 0.18f), RoundedCornerShape(corner.dp)))
                    }
                }
            }
            Section.SHOP -> Column(Modifier.fillMaxSize(), Arrangement.Center, Alignment.CenterHorizontally) {
                Icon(Icons.Filled.ShoppingCart, null, Modifier.size(64.dp))
                Text("NEX Shop", fontSize = 28.sp, fontWeight = FontWeight.Bold)
                Text(shop.state().message())
            }
            Section.SETTINGS -> Column(Modifier.fillMaxSize(), Arrangement.Center, Alignment.CenterHorizontally) {
                Text("Modo de interface", fontSize = 20.sp, fontWeight = FontWeight.Bold)
                Row(Modifier.padding(16.dp), horizontalArrangement = Arrangement.spacedBy(20.dp)) {
                    Mode.entries.forEach { m -> Tile(m.label, Icons.Filled.Home, m == mode, 80, 20) { setMode(m) } }
                }
            }
        }
    }
}

/** Bloco com ícone: cresce no foco e funciona com toque, teclado e gamepad. */
@Composable
fun Tile(label: String, icon: ImageVector, selected: Boolean, size: Int, corner: Int, onClick: () -> Unit) {
    var focused by remember { mutableStateOf(false) }
    val zoom by animateFloatAsState(if (focused) 1.15f else 1f, label = "zoom")
    val shape = RoundedCornerShape(corner.dp)
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Box(Modifier.size(size.dp).scale(zoom)
            .onFocusChanged { focused = it.isFocused }
            .background(Color.White.copy(alpha = if (selected) 0.35f else 0.1f), shape)
            .border(3.dp, if (focused) Color(0xFF7CF5FF) else Color.Transparent, shape)
            .clickable(onClick = onClick),
            contentAlignment = Alignment.Center) {
            Icon(icon, label, Modifier.size((size / 2).dp))
        }
        Text(label, fontSize = 12.sp)
    }
}

@Composable
fun StatusBar() {
    val battery = LocalContext.current.getSystemService(BatteryManager::class.java)
    var time by remember { mutableStateOf("") }
    var level by remember { mutableIntStateOf(0) }
    LaunchedEffect(Unit) {
        val format = SimpleDateFormat("HH:mm  |  dd/MM", Locale.getDefault())
        while (true) {
            time = format.format(Date())
            level = battery.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY)
            delay(5_000)
        }
    }
    Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween) {
        Text("NEXUS", fontWeight = FontWeight.Black, letterSpacing = 4.sp)
        Text("$time  |  $level%")
    }
}

/** Onda animada desenhada em código, no clima do menu de um portátil. */
@Composable
fun Wave() {
    val phase by rememberInfiniteTransition(label = "wave").animateFloat(
        0f, (2 * PI).toFloat(), infiniteRepeatable(tween(9000, easing = LinearEasing)), label = "phase")
    Canvas(Modifier.fillMaxSize()) {
        repeat(3) { layer ->
            val path = Path()
            path.moveTo(0f, size.height)
            for (i in 0..60) {
                val t = i / 60f
                val y = size.height * (0.6f + layer * 0.07f) + sin(t * 5f + phase + layer) * size.height * 0.06f
                path.lineTo(t * size.width, y)
            }
            path.lineTo(size.width, size.height)
            path.close()
            drawPath(path, Color.White.copy(alpha = 0.07f))
        }
    }
}
