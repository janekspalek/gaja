package com.gaja.app.ui.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.gaja.app.domain.Departure
import com.gaja.app.ui.theme.Accent
import com.gaja.app.ui.theme.GajaIcons
import com.gaja.app.ui.theme.Numbers
import com.gaja.app.ui.theme.TextSecondary
import com.gaja.app.ui.theme.TextTertiary

/** One line's next departure: badge, headsign and detail, then minutes (marked live only for real times). */
@Composable
fun DepartureRow(d: Departure, modifier: Modifier = Modifier, horizontalPadding: Dp = 20.dp) {
    Row(modifier.fillMaxWidth().height(57.dp).padding(horizontal = horizontalPadding), verticalAlignment = Alignment.CenterVertically) {
        LineChip(d.line, size = 23.dp, wide = true)
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(d.headsign, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Spacer(Modifier.height(2.dp))
            MetaText(d.detail, color = TextTertiary, style = MaterialTheme.typography.bodySmall, maxLines = 1)
        }
        Column(horizontalAlignment = Alignment.End) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                // The live mark only for real stop-display times, never for sample data.
                if (d.live) {
                    Icon(GajaIcons.Live, null, tint = Accent, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                }
                Text(buildAnnotatedString {
                    if (d.minutes == 0) withStyle(Numbers.ListUnit.toSpanStyle()) { append("Now") }
                    else {
                        withStyle(Numbers.List.toSpanStyle()) { append("${d.minutes}") }
                        withStyle(Numbers.ListUnit.toSpanStyle()) { append(" min") }
                    }
                }, color = if (d.live) Accent else TextSecondary)
            }
            // A following bus at the same minute ("then 0 min") says nothing new.
            val next = d.nextMinutes.filter { it > d.minutes }
            if (next.isNotEmpty()) {
                Spacer(Modifier.height(2.dp))
                MetaText("then " + next.joinToString(" · ") + " min", color = TextTertiary, style = MaterialTheme.typography.bodySmall)
            }
        }
    }
}
