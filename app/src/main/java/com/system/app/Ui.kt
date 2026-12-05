package com.system.app

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun NeonRail() {
    Box(Modifier.fillMaxWidth().height(12.dp), contentAlignment = Alignment.Center) {
        Box(
            Modifier.fillMaxWidth().height(12.dp).background(
                Brush.horizontalGradient(listOf(Color.Transparent, SysBlue.copy(alpha = 0.6f), Color.Transparent))
            )
        )
        Box(
            Modifier.fillMaxWidth().height(3.dp).background(
                Brush.horizontalGradient(listOf(Color.Transparent, Ice, Color.Transparent))
            )
        )
    }
}

// Dim background + centered popup. onDismiss = null means tapping outside does nothing.
@Composable
fun Modal(onDismiss: (() -> Unit)?, content: @Composable () -> Unit) {
    val none = remember { MutableInteractionSource() }
    val none2 = remember { MutableInteractionSource() }
    Box(
        Modifier.fillMaxSize().background(ThScrim)
            .clickable(interactionSource = none, indication = null) { onDismiss?.invoke() }
            .padding(16.dp),
        contentAlignment = Alignment.Center
    ) {
        Box(Modifier.clickable(interactionSource = none2, indication = null) { }) { content() }
    }
}

// Notification-style popup window: neon rails, "!" icon, title box, scrollable content.
@Composable
fun PopupFrame(title: String, content: @Composable ColumnScope.() -> Unit) {
    Column(Modifier.fillMaxWidth()) {
        NeonRail()
        Spacer(Modifier.height(10.dp))
        Column(
            Modifier.weight(1f, fill = false).fillMaxWidth()
                .background(ThDeep).border(1.dp, ThSoft).padding(16.dp)
        ) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(46.dp).border(1.dp, ThSoft), contentAlignment = Alignment.Center) {
                    Box(Modifier.size(28.dp).border(2.dp, ThSoft, CircleShape), contentAlignment = Alignment.Center) {
                        Text("!", color = ThSoft, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                    }
                }
                Spacer(Modifier.width(8.dp))
                Box(
                    Modifier.weight(1f).height(46.dp).border(1.dp, ThSoft),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        title, color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold,
                        letterSpacing = 3.sp, style = GlowStyle
                    )
                }
            }
            Spacer(Modifier.height(16.dp))
            Column(
                Modifier.weight(1f, fill = false).fillMaxWidth().verticalScroll(rememberScrollState()),
                content = content
            )
        }
        Spacer(Modifier.height(10.dp))
        NeonRail()
    }
}

@Composable
fun NotificationCard(title: String, body: String, kind: Int, big: String?, onOk: () -> Unit) {
    val accent = when (kind) {
        2 -> SysRed
        1 -> ThHi
        else -> Color.White
    }
    PopupFrame(title) {
        Text(
            body, color = accent, fontSize = 16.sp, lineHeight = 24.sp, textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth(), style = GlowStyle
        )
        if (big != null) {
            Spacer(Modifier.height(14.dp))
            Text(
                big, color = accent, fontSize = 30.sp, fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth(), style = GlowStyle
            )
        }
        Spacer(Modifier.height(20.dp))
        Box(
            Modifier.align(Alignment.CenterHorizontally).border(1.dp, ThSoft)
                .clickable { onOk() }.padding(horizontal = 30.dp, vertical = 10.dp)
        ) {
            Text("OK", color = ThSoft, fontSize = 14.sp, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
fun StatusPopupContent() {
    val p = PlayerStore.read(LocalContext.current)
    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(24.dp)) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text("LEVEL", color = ThSoft, fontSize = 12.sp, letterSpacing = 3.sp)
                Text("${p.level}", color = Color.White, fontSize = 56.sp, fontWeight = FontWeight.Bold, style = GlowStyle)
            }
            Box(Modifier.size(76.dp).border(3.dp, SysBlue), contentAlignment = Alignment.Center) {
                Text(p.rank, color = SysBlue, fontSize = 42.sp, fontWeight = FontWeight.Bold, style = GlowStyle)
            }
        }
        Spacer(Modifier.height(8.dp))
        Text("RANK ${p.rank}  •  ${p.title}", color = ThSoft, fontSize = 13.sp, letterSpacing = 2.sp)
        Spacer(Modifier.height(16.dp))
        Box(Modifier.fillMaxWidth().height(14.dp).border(1.dp, SysBlue)) {
            Box(
                Modifier.fillMaxWidth((p.xpInLevel / XP_PER_LEVEL.toFloat()).coerceIn(0f, 1f))
                    .fillMaxHeight()
                    .background(Brush.horizontalGradient(listOf(SysBlue, ThHi)))
            )
        }
        Spacer(Modifier.height(6.dp))
        Text(
            "${p.xpInLevel} / $XP_PER_LEVEL XP", color = ThSoft, fontSize = 12.sp,
            fontFamily = FontFamily.Monospace
        )
        Spacer(Modifier.height(4.dp))
        Text("TOTAL XP: ${p.xp}", color = ThDim, fontSize = 11.sp, fontFamily = FontFamily.Monospace)
    }
}