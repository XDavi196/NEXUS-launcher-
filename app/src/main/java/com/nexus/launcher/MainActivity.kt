package com.nexus.launcher

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.*
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.lazy.grid.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

enum class Mode(val label: String) { XMB("XMB"), VITA("OS Vita"), NORMAL("Normal") }
enum class Section(val label: String) { GAMES("Jogos"), SHOP("NEX Shop"), SETTINGS("Ajustes") }

class MainActivity : ComponentActivity() {
    private val shop: ShopRepository = UnconfiguredShopRepository()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val prefs = getPreferences(MODE_PRIVATE)
        setContent {
            var mode by remember {
                mutableStateOf(Mode.entries.firstOrNull { it.name == prefs.getString("mode", null) } ?: Mode.XMB)
            }
            var section by remember { mutableStateOf(Section.GAMES) }
            MaterialTheme(colorScheme = darkColorScheme()) {
                val colors = when (mode) {
                    Mode.XMB -> listOf(Color(0xFF071A52), Color(0xFF17668F))
                    Mode.VITA -> listOf(Color(0xFF0C7BB3), Color(0xFF5B3E99))
                    Mode.NORMAL -> listOf(Color(0xFF17151F), Color(0xFF2B2838))
                }
                Surface(color = Color.Transparent, contentColor = Color.White,
                    modifier = Modifier.fillMaxSize().background(Brush.linearGradient(colors))) {
                    Box(Modifier.safeDrawingPadding().padding(24.dp)) {
                        val setMode: (Mode) -> Unit = {
                            mode = it
                            prefs.edit().putString("mode", it.name).apply()
                        }
                        val content: @Composable () -> Unit = { Content(section, mode, setMode) }
                        when (mode) {
                            Mode.XMB -> Xmb(section, { section = it }, content)
                            Mode.VITA -> Vita(section, { section = it }, content)
                            Mode.NORMAL -> Normal(section, { section = it }, content)
                        }
                    }
                }
            }
        }
    }

    @Composable
    private fun Content(section: Section, mode: Mode, setMode: (Mode) -> Unit) {
        when (section) {
            Section.GAMES -> Text("Nenhum jogo ainda. A biblioteca é o próximo passo.")
            Section.SHOP -> Text(shop.state().message(), fontSize = 18.sp)
            Section.SETTINGS -> Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Modo de interface")
                Mode.entries.forEach { m -> Item(m.label, m == mode) { setMode(m) } }
            }
        }
    }
}

/** Botão comum: toque, teclado e gamepad, com borda no foco. */
@Composable
fun Item(label: String, selected: Boolean, modifier: Modifier = Modifier,
         shape: Shape = RoundedCornerShape(12.dp), onClick: () -> Unit) {
    val source = remember { MutableInteractionSource() }
    val focused by source.collectIsFocusedAsState()
    Box(
        modifier
            .background(Color.White.copy(alpha = if (selected) 0.28f else 0.08f), shape)
            .border(2.dp, if (focused) Color.White else Color.Transparent, shape)
            .clickable(source, LocalIndication.current, onClick = onClick)
            .padding(horizontal = 20.dp, vertical = 12.dp),
        contentAlignment = Alignment.Center
    ) { Text(label) }
}

@Composable
fun Xmb(current: Section, select: (Section) -> Unit, content: @Composable () -> Unit) {
    Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(24.dp)) {
        LazyRow(horizontalArrangement = Arrangement.spacedBy(32.dp)) {
            items(Section.entries) { s -> Item(s.label, s == current) { select(s) } }
        }
        Box(Modifier.padding(start = 24.dp).verticalScroll(rememberScrollState())) { content() }
    }
}

@Composable
fun Vita(current: Section, select: (Section) -> Unit, content: @Composable () -> Unit) {
    Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
        LazyVerticalGrid(GridCells.Fixed(3), Modifier.widthIn(max = 420.dp),
            horizontalArrangement = Arrangement.spacedBy(24.dp)) {
            items(Section.entries) { s ->
                Item(s.label, s == current, Modifier.aspectRatio(1f), CircleShape) { select(s) }
            }
        }
        Box(Modifier.padding(top = 16.dp).verticalScroll(rememberScrollState())) { content() }
    }
}

@Composable
fun Normal(current: Section, select: (Section) -> Unit, content: @Composable () -> Unit) {
    Row(Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(24.dp)) {
        LazyColumn(Modifier.width(180.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(Section.entries) { s -> Item(s.label, s == current, Modifier.fillMaxWidth()) { select(s) } }
        }
        Card(Modifier.weight(1f).fillMaxHeight()) {
            Box(Modifier.padding(24.dp).verticalScroll(rememberScrollState())) { content() }
        }
    }
}
