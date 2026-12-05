package com.system.app

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay

// "ARISE" start screen. Tap to skip.
@Composable
fun AriseSplash(onDone: () -> Unit) {
    val a = remember { Animatable(0f) }
    var finished by remember { mutableStateOf(false) }
    fun finish() {
        if (!finished) {
            finished = true
            onDone()
        }
    }
    LaunchedEffect(Unit) {
        a.animateTo(1f, tween(800))
        delay(1100)
        a.animateTo(0f, tween(500))
        finish()
    }
    val none = remember { MutableInteractionSource() }
    Box(
        Modifier.fillMaxSize().background(Color.Black)
            .clickable(interactionSource = none, indication = null) { finish() },
        contentAlignment = Alignment.Center
    ) {
        Box(
            Modifier.fillMaxSize().background(
                Brush.radialGradient(listOf(SysBlue.copy(alpha = 0.28f * a.value), Color.Transparent))
            )
        )
        Column(
            Modifier.graphicsLayer {
                alpha = a.value
                scaleX = 0.92f + 0.08f * a.value
                scaleY = 0.92f + 0.08f * a.value
            },
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                "ARISE", color = Color.White, fontSize = 68.sp, fontWeight = FontWeight.Black,
                letterSpacing = 10.sp,
                style = TextStyle(shadow = Shadow(Color.White.copy(alpha = 0.8f), Offset.Zero, 36f))
            )
            Spacer(Modifier.height(10.dp))
            Box(
                Modifier.width(240.dp).height(2.dp).background(
                    Brush.horizontalGradient(listOf(Color.Transparent, Ice, Color.Transparent))
                )
            )
            Spacer(Modifier.height(14.dp))
            Text("[ SYSTEM ]", color = ThSoft, fontSize = 12.sp, letterSpacing = 6.sp)
        }
    }
}