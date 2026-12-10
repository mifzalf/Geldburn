package com.geldburn.app.ui

import android.app.KeyguardManager
import android.content.Context
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.Alignment
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner

@Composable
internal fun AppLock(enabled: Boolean, content: @Composable () -> Unit) {
    val context = LocalContext.current
    val owner = LocalLifecycleOwner.current
    val window = (context as? android.app.Activity)?.window
    var unlocked by remember { mutableStateOf(false) }
    var prompting by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf(false) }
    var unavailable by remember { mutableStateOf(false) }
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) {
        prompting = false
        unlocked = it.resultCode == android.app.Activity.RESULT_OK
    }
    fun authenticate() {
        val manager = context.getSystemService(Context.KEYGUARD_SERVICE) as KeyguardManager
        val intent = manager.createConfirmDeviceCredentialIntent("Geldburn", "Buka kunci aplikasi")
        if (intent != null) { prompting = true; launcher.launch(intent) } else unavailable = true
    }
    DisposableEffect(window, enabled) {
        if (enabled) window?.addFlags(android.view.WindowManager.LayoutParams.FLAG_SECURE)
        onDispose { if (enabled) window?.clearFlags(android.view.WindowManager.LayoutParams.FLAG_SECURE) }
    }
    DisposableEffect(owner, enabled) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_STOP && !prompting) unlocked = false
        }
        owner.lifecycle.addObserver(observer)
        onDispose { owner.lifecycle.removeObserver(observer) }
    }
    if (!enabled || unlocked) content() else {
        LaunchedEffect(enabled) { if (!prompting) authenticate() }
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                if (unavailable) Text("Aktifkan kembali kunci layar perangkat untuk membuka aplikasi.")
                Button(onClick = { authenticate() }, enabled = !prompting) { Text("Buka Geldburn") }
            }
        }
    }
}
