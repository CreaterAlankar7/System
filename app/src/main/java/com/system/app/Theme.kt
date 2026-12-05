package com.system.app

import android.content.Context
import android.content.SharedPreferences
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle

class Palette(
    val accent: Color,
    val ice: Color,
    val soft: Color,
    val dim: Color,
    val faint: Color,
    val hi: Color,
    val panel: Color,
    val deep: Color,
    val frame: Color,
    val backdrop: Color,
    val bgTop: Color,
    val bgBottom: Color,
    val scrim: Color
)

// Level 1-29 blue, 30-59 purple, 60+ red. Colours are read live, so the whole app re-themes itself.
object Th {
    var level by mutableIntStateOf(1)

    private val BLUE = Palette(
        accent = Color(0xFF3FA9FF), ice = Color(0xFF9FD4FF), soft = Color(0xFFB9D9FF),
        dim = Color(0xFF5E7FA8), faint = Color(0xFF4F6C93), hi = Color(0xFF7FE8FF),
        panel = Color(0xE60A1730), deep = Color(0xFA050C1A), frame = Color(0xF005101F),
        backdrop = Color(0xFF07122A), bgTop = Color(0xFF02050D), bgBottom = Color(0xFF0B2347),
        scrim = Color(0xD9000812)
    )
    private val PURPLE = Palette(
        accent = Color(0xFFA55CFF), ice = Color(0xFFD1B3FF), soft = Color(0xFFDCC9FF),
        dim = Color(0xFF8467B0), faint = Color(0xFF6B5391), hi = Color(0xFFE0A3FF),
        panel = Color(0xE6170A30), deep = Color(0xFA0E0620), frame = Color(0xF00A0418),
        backdrop = Color(0xFF12072A), bgTop = Color(0xFF06030E), bgBottom = Color(0xFF250B4A),
        scrim = Color(0xD9080012)
    )
    private val RED = Palette(
        accent = Color(0xFFFF4D5E), ice = Color(0xFFFFA8AF), soft = Color(0xFFFFCDD1),
        dim = Color(0xFFB0727A), faint = Color(0xFF8F5B62), hi = Color(0xFFFFB36B),
        panel = Color(0xE6300A12), deep = Color(0xFA1E0509), frame = Color(0xF0150306),
        backdrop = Color(0xFF2A070D), bgTop = Color(0xFF100305), bgBottom = Color(0xFF4A0C16),
        scrim = Color(0xD9120004)
    )

    val p: Palette
        get() = when {
            level >= 60 -> RED
            level >= 30 -> PURPLE
            else -> BLUE
        }

    fun refresh(c: Context) {
        level = PlayerStore.read(c).level
    }
}

val SysBlue: Color get() = Th.p.accent
val SysRed = Color(0xFFFF3B4D)
val Ice: Color get() = Th.p.ice
val ThSoft: Color get() = Th.p.soft
val ThDim: Color get() = Th.p.dim
val ThFaint: Color get() = Th.p.faint
val ThHi: Color get() = Th.p.hi
val ThPanel: Color get() = Th.p.panel
val ThDeep: Color get() = Th.p.deep
val ThFrame: Color get() = Th.p.frame
val ThBackdrop: Color get() = Th.p.backdrop
val ThBgTop: Color get() = Th.p.bgTop
val ThBgBottom: Color get() = Th.p.bgBottom
val ThScrim: Color get() = Th.p.scrim
val GlowStyle: TextStyle get() = TextStyle(shadow = Shadow(Th.p.accent, Offset.Zero, 24f))

// Keeps the theme in sync with the player's level while the app is open.
@Composable
fun ThemeSync() {
    val ctx = LocalContext.current
    DisposableEffect(Unit) {
        Th.refresh(ctx)
        val prefs = ctx.getSharedPreferences("system_player", Context.MODE_PRIVATE)
        val l = SharedPreferences.OnSharedPreferenceChangeListener { _, _ -> Th.refresh(ctx) }
        prefs.registerOnSharedPreferenceChangeListener(l)
        onDispose { prefs.unregisterOnSharedPreferenceChangeListener(l) }
    }
}