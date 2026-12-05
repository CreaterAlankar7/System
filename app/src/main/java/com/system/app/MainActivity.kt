package com.system.app

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.runtime.*

class MainActivity : ComponentActivity() {
    private var tick by mutableIntStateOf(0)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        SysSound.init(this)
        Th.refresh(this)
        setContent { SystemRoot(tick) }
    }

    override fun onResume() {
        super.onResume()
        Th.refresh(this)
        tick++
        if (AlarmState.current.value != null) {
            startActivity(Intent(this, AlarmActivity::class.java))
        }
    }
}

@Composable
fun SystemRoot(tick: Int) {
    ThemeSync()
    var splash by remember { mutableStateOf(true) }
    var ready by remember { mutableStateOf(false) }
    if (splash) {
        AriseSplash { splash = false }
    } else if (ready) {
        HomeScreen()
    } else {
        PermissionFlow(tick) { ready = true }
    }
}