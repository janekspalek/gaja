package com.gaja.app.ui.splash

import android.Manifest
import com.gaja.app.ui.theme.GajaIcons
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.gaja.app.ui.components.PrimaryButton
import com.gaja.app.ui.theme.Accent
import com.gaja.app.ui.theme.AccentDim
import com.gaja.app.ui.theme.Background
import com.gaja.app.ui.theme.TextSecondary
import com.gaja.app.ui.theme.TextTertiary

/** Asks for location. Denying is fine: search still works and the map centres on City Hall. */
@Composable
fun PermissionScreen(onDone: () -> Unit) {
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { onDone() }
    Box(Modifier.fillMaxSize().background(Background).statusBarsPadding().navigationBarsPadding().padding(24.dp)) {
        Column(Modifier.align(Alignment.Center), horizontalAlignment = Alignment.CenterHorizontally) {
            Box(Modifier.size(120.dp).clip(CircleShape).background(AccentDim), contentAlignment = Alignment.Center) {
                Box(Modifier.size(72.dp).clip(CircleShape).background(Accent.copy(alpha = 0.25f)), contentAlignment = Alignment.Center) {
                    Icon(GajaIcons.MyLocation, null, tint = Accent, modifier = Modifier.size(40.dp))
                }
            }
            Spacer(Modifier.height(32.dp))
            Text("Routes from where you are", style = MaterialTheme.typography.headlineMedium, textAlign = TextAlign.Center)
            Spacer(Modifier.height(12.dp))
            Text(
                "Gaja uses your location to plan trips from where you stand and to centre the map. It stays on your phone.",
                color = TextSecondary, textAlign = TextAlign.Center, style = MaterialTheme.typography.bodyLarge,
            )
        }
        Column(Modifier.align(Alignment.BottomCenter).fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
            PrimaryButton("Allow location", {
                launcher.launch(arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION))
            }, Modifier.fillMaxWidth())
            Spacer(Modifier.height(8.dp))
            TextButton(onClick = onDone) { Text("Not now", color = TextTertiary) }
        }
    }
}
