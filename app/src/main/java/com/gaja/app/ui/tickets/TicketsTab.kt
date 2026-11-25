package com.gaja.app.ui.tickets

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.vectorResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.gaja.app.R
import com.gaja.app.domain.Line
import com.gaja.app.domain.Ride
import com.gaja.app.ui.components.EmptyState
import com.gaja.app.ui.components.LineChip
import com.gaja.app.ui.components.MetaText
import com.gaja.app.ui.components.PrimaryButton
import com.gaja.app.ui.components.glow
import com.gaja.app.ui.theme.Accent
import com.gaja.app.ui.theme.AccentDim
import com.gaja.app.ui.theme.Card
import com.gaja.app.ui.theme.Numbers
import com.gaja.app.ui.theme.Stroke
import com.gaja.app.ui.theme.TextPrimary
import com.gaja.app.ui.theme.TextSecondary
import com.gaja.app.ui.theme.TextTertiary
import java.time.Instant
import java.time.YearMonth
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

private fun won(n: Int) = "₩" + "%,d".format(n)

/** Monthly spend, the fare rules, and every trip started in the app with its estimated fare. */
@Composable
fun TicketsTab(rides: List<Ride>, onPlan: () -> Unit, onClear: () -> Unit) {
    val zone = ZoneId.systemDefault()
    val thisMonth = YearMonth.now(zone)
    val monthRides = rides.filter { YearMonth.from(Instant.ofEpochMilli(it.startedAtMillis).atZone(zone)) == thisMonth }

    LazyColumn(Modifier.fillMaxSize().statusBarsPadding(), contentPadding = PaddingValues(bottom = 24.dp)) {
        item {
            Row(Modifier.fillMaxWidth().padding(start = 20.dp, end = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                Text("Tickets", style = MaterialTheme.typography.headlineMedium, modifier = Modifier.weight(1f).padding(vertical = 20.dp))
                if (rides.isNotEmpty()) TextButton(onClear) { Text("Clear", color = TextTertiary) }
            }
        }
        item { MonthCard(thisMonth, monthRides, Modifier.padding(horizontal = 16.dp)) }
        item { SectionTitle("How fares work") }
        item { FareGuide(Modifier.padding(horizontal = 16.dp)) }
        item { SectionTitle("Ride history") }
        if (rides.isEmpty()) {
            item {
                EmptyState(ImageVector.vectorResource(R.drawable.ic_ticket), "No rides yet",
                    "Trips you start in Gaja show up here with their fare.", Modifier.fillMaxWidth()) {
                    PrimaryButton("Plan a trip", onPlan)
                }
            }
        } else {
            items(rides, key = { it.id }) { r ->
                RideRow(r, zone)
                HorizontalDivider(color = Stroke, modifier = Modifier.padding(horizontal = 20.dp))
            }
        }
    }
}

@Composable
private fun SectionTitle(text: String) {
    Text(text, style = MaterialTheme.typography.titleMedium,
        modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 28.dp, bottom = 10.dp))
}

@Composable
private fun MonthCard(month: YearMonth, rides: List<Ride>, modifier: Modifier) {
    val shape = RoundedCornerShape(24.dp)
    val total = rides.sumOf { it.fareWon }
    Column(
        modifier.fillMaxWidth().glow(Accent, radius = 18.dp, cornerRadius = 24.dp, alpha = 0.18f)
            .clip(shape).background(Card).border(1.dp, Accent.copy(alpha = 0.45f), shape).padding(20.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(36.dp).clip(RoundedCornerShape(11.dp)).background(AccentDim), contentAlignment = Alignment.Center) {
                Icon(ImageVector.vectorResource(R.drawable.ic_ticket), null, tint = Accent, modifier = Modifier.size(20.dp))
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(month.format(DateTimeFormatter.ofPattern("MMMM", Locale.ENGLISH)), style = MaterialTheme.typography.titleMedium)
                MetaText("Estimated adult T-money fares", color = TextTertiary, style = MaterialTheme.typography.bodySmall)
            }
        }
        Spacer(Modifier.height(16.dp))
        Text(won(total), style = Numbers.Card.copy(fontSize = Numbers.Card.fontSize * 1.4f), color = TextPrimary)
        Spacer(Modifier.height(14.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Stat("Rides", "${rides.size}", Modifier.weight(1f))
            Stat("On transit", "${rides.sumOf { it.minutes }} min", Modifier.weight(1f))
            Stat("Avg fare", if (rides.isEmpty()) "–" else won(total / rides.size), Modifier.weight(1f))
        }
    }
}

@Composable
private fun Stat(label: String, value: String, modifier: Modifier) {
    Column(modifier.clip(RoundedCornerShape(14.dp)).background(Stroke).padding(horizontal = 12.dp, vertical = 10.dp)) {
        Text(label, color = TextTertiary, style = MaterialTheme.typography.labelSmall)
        Text(value, style = MaterialTheme.typography.titleMedium, maxLines = 1)
    }
}

@Composable
private fun FareGuide(modifier: Modifier) {
    val shape = RoundedCornerShape(22.dp)
    Column(modifier.fillMaxWidth().clip(shape).background(Card).border(1.dp, Stroke, shape)) {
        listOf(
            "Subway" to "₩1,550",
            "City bus" to "₩1,500",
            "Transfers" to "Free within 30 min",
            "Long trips" to "+₩100 per 5 km over 10 km",
        ).forEachIndexed { i, (label, value) ->
            if (i > 0) HorizontalDivider(color = Stroke)
            Row(Modifier.fillMaxWidth().height(48.dp).padding(horizontal = 16.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(label, color = TextSecondary, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                Text(value, style = MaterialTheme.typography.labelLarge)
            }
        }
    }
}

@Composable
private fun RideRow(r: Ride, zone: ZoneId) {
    val at = Instant.ofEpochMilli(r.startedAtMillis).atZone(zone)
    Row(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 14.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                r.lines.forEach { LineChip(Line(it.mode, it.key, it.key), size = 20.dp) }
                if (r.lines.isNotEmpty()) Spacer(Modifier.width(4.dp))
                Text(r.to, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            Spacer(Modifier.height(2.dp))
            MetaText("from ${r.from} · " + at.format(DateTimeFormatter.ofPattern("d MMM, HH:mm", Locale.ENGLISH)),
                color = TextTertiary, style = MaterialTheme.typography.bodySmall)
        }
        Spacer(Modifier.width(12.dp))
        Column(horizontalAlignment = Alignment.End) {
            Text(won(r.fareWon), style = MaterialTheme.typography.titleMedium)
            MetaText("${r.minutes} min", color = TextTertiary, style = MaterialTheme.typography.bodySmall)
        }
    }
}
