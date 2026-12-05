package com.system.app

import android.content.Context
import android.content.SharedPreferences
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

enum class NavIcon { HOME, CHART, PLUS, SLIDERS }

@Composable
fun NavGlyph(icon: NavIcon, color: Color, glyphSize: Dp = 24.dp) {
    Canvas(Modifier.size(glyphSize)) {
        val w = size.width
        val h = size.height
        val sw = w * 0.09f
        when (icon) {
            NavIcon.HOME -> {
                val st = Stroke(width = sw, cap = StrokeCap.Round, join = StrokeJoin.Round)
                val roof = Path().apply {
                    moveTo(w * 0.1f, h * 0.5f)
                    lineTo(w * 0.5f, h * 0.14f)
                    lineTo(w * 0.9f, h * 0.5f)
                }
                val body = Path().apply {
                    moveTo(w * 0.22f, h * 0.44f)
                    lineTo(w * 0.22f, h * 0.86f)
                    lineTo(w * 0.78f, h * 0.86f)
                    lineTo(w * 0.78f, h * 0.44f)
                }
                drawPath(roof, color, style = st)
                drawPath(body, color, style = st)
            }
            NavIcon.CHART -> {
                val bw = sw * 1.8f
                drawLine(color, Offset(w * 0.22f, h * 0.86f), Offset(w * 0.22f, h * 0.58f), bw, StrokeCap.Round)
                drawLine(color, Offset(w * 0.5f, h * 0.86f), Offset(w * 0.5f, h * 0.38f), bw, StrokeCap.Round)
                drawLine(color, Offset(w * 0.78f, h * 0.86f), Offset(w * 0.78f, h * 0.16f), bw, StrokeCap.Round)
            }
            NavIcon.PLUS -> {
                drawLine(color, Offset(w * 0.18f, h * 0.5f), Offset(w * 0.82f, h * 0.5f), sw * 1.4f, StrokeCap.Round)
                drawLine(color, Offset(w * 0.5f, h * 0.18f), Offset(w * 0.5f, h * 0.82f), sw * 1.4f, StrokeCap.Round)
            }
            NavIcon.SLIDERS -> {
                drawLine(color, Offset(w * 0.1f, h * 0.24f), Offset(w * 0.9f, h * 0.24f), sw, StrokeCap.Round)
                drawLine(color, Offset(w * 0.1f, h * 0.5f), Offset(w * 0.9f, h * 0.5f), sw, StrokeCap.Round)
                drawLine(color, Offset(w * 0.1f, h * 0.76f), Offset(w * 0.9f, h * 0.76f), sw, StrokeCap.Round)
                drawCircle(color, w * 0.1f, Offset(w * 0.68f, h * 0.24f))
                drawCircle(color, w * 0.1f, Offset(w * 0.32f, h * 0.5f))
                drawCircle(color, w * 0.1f, Offset(w * 0.6f, h * 0.76f))
            }
        }
    }
}

@Composable
fun BoltLogo(logoSize: Dp = 30.dp) {
    val c = SysBlue
    Canvas(Modifier.size(logoSize)) {
        val w = size.width
        val h = size.height
        val p = Path().apply {
            moveTo(w * 0.62f, 0f)
            lineTo(w * 0.18f, h * 0.56f)
            lineTo(w * 0.46f, h * 0.56f)
            lineTo(w * 0.34f, h)
            lineTo(w * 0.84f, h * 0.38f)
            lineTo(w * 0.56f, h * 0.38f)
            close()
        }
        drawPath(p, c)
    }
}

// Picks a small icon for a goal from its name.
fun goalIcon(name: String): String {
    val n = name.lowercase()
    return when {
        "push" in n || "gym" in n || "workout" in n || "weight" in n || "strength" in n -> "🏋️"
        "sit" in n || "crunch" in n || "abs" in n -> "🤸"
        "squat" in n || "lunge" in n -> "🦵"
        "run" in n || "jog" in n || "walk" in n || "cardio" in n -> "🏃"
        "study" in n || "read" in n || "book" in n || "revis" in n || "learn" in n -> "📖"
        "water" in n || "drink" in n -> "💧"
        "sleep" in n || "wake" in n || "bed" in n -> "🌙"
        "meal" in n || "eat" in n || "food" in n -> "🍽️"
        "meditat" in n || "yoga" in n -> "🧘"
        else -> "◈"
    }
}

@Composable
fun IconTile(emoji: String, tile: Dp = 36.dp) {
    Box(
        Modifier.size(tile).border(1.dp, ThSoft.copy(alpha = 0.5f)).background(ThPanel),
        contentAlignment = Alignment.Center
    ) {
        Text(emoji, fontSize = (tile.value * 0.5f).sp)
    }
}

@Composable
fun CheckSquare(done: Boolean, tone: Color, boxSize: Dp = 20.dp) {
    Box(Modifier.size(boxSize).border(2.dp, tone), contentAlignment = Alignment.Center) {
        if (done) Text("✓", color = tone, fontSize = 14.sp, fontWeight = FontWeight.Bold)
    }
}

fun Modifier.dashedBorder(color: Color, width: Dp = 1.dp): Modifier = this.drawBehind {
    drawRect(
        color = color,
        style = Stroke(
            width = width.toPx(),
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(16f, 9f), 0f)
        )
    )
}

@Composable
fun SectionHeader(title: String, count: Int) {
    Column(Modifier.fillMaxWidth().padding(top = 16.dp, bottom = 6.dp)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Bottom) {
            Text(
                title, color = Color.White, fontSize = 20.sp, fontFamily = FontFamily.Serif,
                fontWeight = FontWeight.Medium, letterSpacing = 1.sp, style = GlowStyle,
                modifier = Modifier.weight(1f)
            )
            Text("$count", color = ThDim, fontSize = 13.sp, fontFamily = FontFamily.Monospace)
        }
        Spacer(Modifier.height(4.dp))
        Box(
            Modifier.fillMaxWidth().height(1.dp).background(
                Brush.horizontalGradient(listOf(SysBlue.copy(alpha = 0.7f), Color.Transparent))
            )
        )
    }
}

// Glowing window with corner brackets that sizes itself to its content (used inside popups).
@Composable
fun NeonWindow(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    Box(
        modifier
            .shadow(24.dp, RectangleShape, ambientColor = SysBlue, spotColor = SysBlue)
            .background(ThFrame)
            .border(2.dp, SysBlue)
            .drawBehind {
                val len = 28.dp.toPx()
                val sw = 4.dp.toPx()
                val w = size.width
                val h = size.height
                drawLine(Ice, Offset(0f, 0f), Offset(len, 0f), sw)
                drawLine(Ice, Offset(0f, 0f), Offset(0f, len), sw)
                drawLine(Ice, Offset(w, 0f), Offset(w - len, 0f), sw)
                drawLine(Ice, Offset(w, 0f), Offset(w, len), sw)
                drawLine(Ice, Offset(0f, h), Offset(len, h), sw)
                drawLine(Ice, Offset(0f, h), Offset(0f, h - len), sw)
                drawLine(Ice, Offset(w, h), Offset(w - len, h), sw)
                drawLine(Ice, Offset(w, h), Offset(w, h - len), sw)
            }
            .padding(8.dp)
    ) {
        Column(
            Modifier.border(1.dp, SysBlue.copy(alpha = 0.35f)).padding(16.dp)
                .verticalScroll(rememberScrollState()),
            content = content
        )
    }
}

// Level / rank / XP strip under the page title.
@Composable
fun StatsStrip(onClick: () -> Unit) {
    val ctx = LocalContext.current
    var p by remember { mutableStateOf(PlayerStore.read(ctx)) }
    DisposableEffect(Unit) {
        val prefs = ctx.getSharedPreferences("system_player", Context.MODE_PRIVATE)
        val l = SharedPreferences.OnSharedPreferenceChangeListener { _, _ -> p = PlayerStore.read(ctx) }
        prefs.registerOnSharedPreferenceChangeListener(l)
        onDispose { prefs.unregisterOnSharedPreferenceChangeListener(l) }
    }
    Column(
        Modifier.fillMaxWidth()
            .background(ThDeep)
            .border(1.dp, SysBlue.copy(alpha = 0.6f))
            .clickable { onClick() }
            .padding(12.dp)
    ) {
        Row(verticalAlignment = Alignment.Bottom) {
            Text("LV ${p.level}", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold, style = GlowStyle)
            Spacer(Modifier.width(10.dp))
            Text("RANK ${p.rank}", color = Ice, fontSize = 13.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.weight(1f))
            Text("${p.xp} XP", color = ThHi, fontSize = 12.sp, fontFamily = FontFamily.Monospace)
        }
        Spacer(Modifier.height(6.dp))
        Box(Modifier.fillMaxWidth().height(6.dp).border(1.dp, SysBlue)) {
            Box(
                Modifier.fillMaxWidth((p.xpInLevel / XP_PER_LEVEL.toFloat()).coerceIn(0f, 1f))
                    .fillMaxHeight()
                    .background(Brush.horizontalGradient(listOf(SysBlue, ThHi)))
            )
        }
    }
}

@Composable
private fun NavItem(icon: NavIcon, label: String, selected: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val tone = if (selected) SysBlue else ThDim
    Column(
        modifier.fillMaxHeight().clickable { onClick() },
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        NavGlyph(icon, tone, 24.dp)
        Spacer(Modifier.height(3.dp))
        Text(label, color = tone, fontSize = 9.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
    }
}

// Bottom bar: Home, Status, raised + (new quest), Settings, Profile.
@Composable
fun BottomNav(
    current: String,
    photoVersion: Int,
    onHome: () -> Unit,
    onStatus: () -> Unit,
    onAdd: () -> Unit,
    onSettings: () -> Unit,
    onProfile: () -> Unit
) {
    val ctx = LocalContext.current
    val photo = remember(photoVersion) { ProfileStore.load(ctx) }
    Box(Modifier.fillMaxWidth().height(78.dp)) {
        Row(
            Modifier.align(Alignment.BottomCenter).fillMaxWidth().height(60.dp)
                .background(ThDeep).border(1.dp, SysBlue.copy(alpha = 0.6f)),
            verticalAlignment = Alignment.CenterVertically
        ) {
            NavItem(NavIcon.HOME, "HOME", current == "HOME", Modifier.weight(1f)) { onHome() }
            NavItem(NavIcon.CHART, "STATUS", false, Modifier.weight(1f)) { onStatus() }
            Spacer(Modifier.weight(1f))
            NavItem(NavIcon.SLIDERS, "SETTINGS", current == "SETTINGS", Modifier.weight(1f)) { onSettings() }
            Column(
                Modifier.weight(1f).fillMaxHeight().clickable { onProfile() },
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                ProfileCircle(26.dp, photo)
                Spacer(Modifier.height(3.dp))
                Text("PROFILE", color = ThDim, fontSize = 9.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
            }
        }
        Box(
            Modifier.align(Alignment.TopCenter).size(58.dp)
                .shadow(16.dp, CircleShape, ambientColor = SysBlue, spotColor = SysBlue)
                .background(SysBlue, CircleShape)
                .clickable { onAdd() },
            contentAlignment = Alignment.Center
        ) {
            NavGlyph(NavIcon.PLUS, ThBgTop, 28.dp)
        }
    }
}