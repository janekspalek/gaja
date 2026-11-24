package com.gaja.app.ui.about

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.gaja.app.BuildConfig
import com.gaja.app.ui.components.BackButton
import com.gaja.app.ui.components.MetaText
import com.gaja.app.ui.components.SectionCard
import com.gaja.app.ui.splash.GajaLogo
import com.gaja.app.ui.theme.Accent
import com.gaja.app.ui.theme.Background
import com.gaja.app.ui.theme.TextTertiary

@Composable
fun AboutScreen(usingMock: Boolean, mapboxConfigured: Boolean, onBack: () -> Unit) {
    Column(
        Modifier.fillMaxSize().background(Background).statusBarsPadding().navigationBarsPadding()
            .verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            BackButton(onBack)
            Spacer(Modifier.width(16.dp))
            Text("About", style = MaterialTheme.typography.headlineMedium)
        }
        Row(Modifier.padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            GajaLogo(64)
            Spacer(Modifier.width(16.dp))
            Column {
                Text("Gaja", style = MaterialTheme.typography.headlineMedium)
                MetaText("Version ${BuildConfig.VERSION_NAME} · Seoul subway and buses", color = TextTertiary)
            }
        }
        SectionCard(Modifier.fillMaxWidth()) {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("Status", style = MaterialTheme.typography.titleMedium)
                Status("Route data", if (usingMock) "Sample data (mock)" else "Live · data.go.kr")
                Status("Map", if (mapboxConfigured) "Mapbox" else "Schematic (no Mapbox token)")
                if (usingMock) MetaText("Nearby departures, station arrivals and trip progress are sample data.", color = TextTertiary)
            }
        }
        SectionCard(Modifier.fillMaxWidth()) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Data sources", style = MaterialTheme.typography.titleMedium)
                // KOGL Type 1 (공공누리 제1유형) requires crediting the source.
                MetaText("Route data: 서울특별시_대중교통환승경로 조회 서비스, Seoul Metropolitan Government, via 공공데이터포털 (data.go.kr). Licensed under KOGL Type 1 (공공누리 제1유형).")
                MetaText("Map: © Mapbox · © OpenStreetMap contributors.")
            }
        }
        Spacer(Modifier.height(8.dp))
        Text("가자 · let's go", color = Accent, modifier = Modifier.align(Alignment.CenterHorizontally))
    }
}

@Composable
private fun Status(label: String, value: String) {
    Row {
        MetaText(label, Modifier.weight(1f), color = TextTertiary)
        MetaText(value)
    }
}
