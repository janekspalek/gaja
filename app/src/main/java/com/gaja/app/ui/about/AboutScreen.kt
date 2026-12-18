package com.gaja.app.ui.about

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.vectorResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.gaja.app.R
import com.gaja.app.ui.theme.Stroke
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
            Text("About", style = MaterialTheme.typography.titleLarge)
        }
        Row(Modifier.padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            GajaLogo(64)
            Spacer(Modifier.width(16.dp))
            Column {
                Text("Gaja", style = MaterialTheme.typography.titleLarge)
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
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Text("Data sources", style = MaterialTheme.typography.titleMedium)
                // KOGL Type 1 (공공누리 제1유형) requires crediting the source.
                Source(
                    "Routes, buses and stops",
                    "Seoul Metropolitan Government (서울특별시) transit services, including 대중교통환승경로 조회 서비스, " +
                        "via the open data portal 공공데이터포털. Licensed under KOGL Type 1 (공공누리 제1유형).",
                    "data.go.kr" to "https://www.data.go.kr",
                    "KOGL Type 1" to "https://www.kogl.or.kr/info/licenseType1.do",
                )
                SourceDivider()
                Source(
                    "Subway stations",
                    "Station names and coordinates from Seoul Metro (서울교통공사) and the Korea Rail Information Center.",
                    "Seoul Metro data" to "https://www.data.go.kr/data/15099316/fileData.do",
                    "Korea Rail" to "https://data.kric.go.kr/rips/M_01_01/detail.do?id=32",
                )
                SourceDivider()
                Source(
                    "Map",
                    "© Mapbox, © OpenStreetMap contributors.",
                    "Mapbox" to "https://www.mapbox.com/about/maps/",
                    "OpenStreetMap" to "https://www.openstreetmap.org/copyright",
                )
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

/** One credited source: what it is, then links to read more. */
@Composable
private fun Source(title: String, description: String, vararg links: Pair<String, String>) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(title, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
        MetaText(description, color = TextTertiary)
        Row(horizontalArrangement = Arrangement.spacedBy(18.dp)) {
            links.forEach { (label, url) -> SourceLink(label, url) }
        }
    }
}

@Composable
private fun SourceLink(label: String, url: String) {
    val uris = LocalUriHandler.current
    Row(
        Modifier.heightIn(min = 40.dp)
            .clickable(onClickLabel = "Open $label", role = Role.Button) { uris.openUri(url) },
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(label, color = Accent, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
        Icon(ImageVector.vectorResource(R.drawable.ic_chevron_right), null, tint = Accent, modifier = Modifier.size(16.dp))
    }
}

@Composable
private fun SourceDivider() = HorizontalDivider(color = Stroke)
