package com.system.app

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

fun themeName(): String = when {
    Th.level >= 60 -> "Red"
    Th.level >= 30 -> "Purple"
    else -> "Blue"
}

@Composable
private fun SettingRow(emoji: String, tile: Color, title: String, subtitle: String, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().padding(vertical = 5.dp)
            .clip(RoundedCornerShape(18.dp))
            .background(ThPanel)
            .border(1.dp, SysBlue.copy(alpha = 0.35f), RoundedCornerShape(18.dp))
            .clickable { onClick() }
            .padding(14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            Modifier.size(52.dp).clip(RoundedCornerShape(14.dp)).background(tile),
            contentAlignment = Alignment.Center
        ) {
            Text(emoji, fontSize = 24.sp)
        }
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(title, color = Color.White, fontSize = 17.sp, fontWeight = FontWeight.Medium, fontFamily = FontFamily.Serif)
            Text(subtitle, color = ThDim, fontSize = 13.sp)
        }
        Text("›", color = ThDim, fontSize = 26.sp)
    }
}

@Composable
private fun SettingsLabel(text: String) {
    Text(
        text, color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.Bold,
        fontFamily = FontFamily.Serif, modifier = Modifier.padding(top = 22.dp, bottom = 6.dp)
    )
}

@Composable
fun SettingsScreen(
    onEditQuest: () -> Unit,
    onExport: () -> Unit,
    onImport: () -> Unit,
    onStatus: () -> Unit,
    onProfile: () -> Unit,
    onTheme: () -> Unit
) {
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 16.dp)
    ) {
        Text("Customize your app", color = ThDim, fontSize = 15.sp, fontFamily = FontFamily.Serif)
        Text(
            "Settings", color = Color.White, fontSize = 36.sp, fontWeight = FontWeight.Bold,
            fontFamily = FontFamily.Serif, style = GlowStyle
        )
        Spacer(Modifier.height(16.dp))
        Row(
            Modifier.fillMaxWidth()
                .clip(RoundedCornerShape(24.dp))
                .background(SysBlue.copy(alpha = 0.18f))
                .border(1.dp, SysBlue.copy(alpha = 0.6f), RoundedCornerShape(24.dp))
                .padding(20.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(Modifier.weight(1f)) {
                Text(
                    "Back up your data", color = Color.White, fontSize = 22.sp,
                    fontWeight = FontWeight.Bold, fontFamily = FontFamily.Serif
                )
                Spacer(Modifier.height(6.dp))
                Text("Save quests, goals, XP and profile in one file", color = ThSoft, fontSize = 14.sp)
                Spacer(Modifier.height(16.dp))
                Box(
                    Modifier.clip(RoundedCornerShape(50)).background(SysBlue)
                        .clickable { onExport() }.padding(horizontal = 22.dp, vertical = 12.dp)
                ) {
                    Text("EXPORT NOW", color = ThBgTop, fontSize = 14.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
                }
            }
            Spacer(Modifier.width(10.dp))
            Text("💾", fontSize = 52.sp)
        }

        SettingsLabel("General")
        SettingRow("✏️", Ice, "Edit quest", "Change name, time, repeat or goals") { onEditQuest() }
        SettingRow("🎨", ThHi, "Theme & colors", "Auto by level • ${themeName()}") { onTheme() }
        SettingRow("📊", ThSoft, "Status", "Level, rank and XP") { onStatus() }
        SettingRow("👤", Ice, "Profile", "Change your photo") { onProfile() }

        SettingsLabel("Backup")
        SettingRow("📤", Color(0xFFFF8A95), "Export all data", "Save everything to a backup file") { onExport() }
        SettingRow("📥", ThHi, "Import backup", "Restore all data from a backup file") { onImport() }
        Spacer(Modifier.height(16.dp))
    }
}