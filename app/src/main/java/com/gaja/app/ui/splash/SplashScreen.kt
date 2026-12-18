package com.gaja.app.ui.splash

import com.gaja.app.ui.components.glow
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import com.gaja.app.ui.theme.GajaIcons
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.gaja.app.ui.theme.DisplayFamily
import com.gaja.app.ui.components.PrimaryButton
import com.gaja.app.ui.theme.Accent
import com.gaja.app.ui.theme.Background
import com.gaja.app.ui.theme.OnAccent
import com.gaja.app.ui.theme.TextPrimary
import com.gaja.app.ui.theme.TextSecondary
import com.gaja.app.ui.theme.TextTertiary

@Composable
fun SplashScreen(onGetStarted: () -> Unit) {
    Box(Modifier.fillMaxSize().background(Background)) {
        TransitLines(Modifier.fillMaxSize())
        Column(Modifier.align(Alignment.Center), horizontalAlignment = Alignment.CenterHorizontally) {
            GajaLogo(112)
            Spacer(Modifier.height(28.dp))
            Text("gaja", color = TextPrimary, fontSize = 64.sp, fontWeight = FontWeight.Bold, fontFamily = DisplayFamily, letterSpacing = (-2).sp)
            Text(
                buildAnnotatedString {
                    withStyle(SpanStyle(color = TextPrimary, fontWeight = FontWeight.Bold)) { append("가자") }
                    withStyle(SpanStyle(color = TextSecondary)) { append(" · let's go") }
                },
                fontSize = 16.sp, fontWeight = FontWeight.Medium,
            )
        }
        Column(
            Modifier.align(Alignment.BottomCenter).navigationBarsPadding().padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            PrimaryButton("Get started", onGetStarted, Modifier.fillMaxWidth())
            Spacer(Modifier.height(16.dp))
            Text("Seoul subway and buses", color = TextTertiary, fontSize = 13.sp)
        }
    }
}

@Composable
fun GajaLogo(sizeDp: Int) {
    Box(
        Modifier.size(sizeDp.dp)
            .glow(Accent, radius = 36.dp, cornerRadius = (sizeDp * 0.28).dp, alpha = 0.45f)
            .clip(RoundedCornerShape((sizeDp * 0.28).dp))
            .background(Accent),
        contentAlignment = Alignment.Center,
    ) {
        Icon(GajaIcons.Mark, contentDescription = null, tint = OnAccent, modifier = Modifier.fillMaxSize())
    }
}

/** Background line art from the splash design. */
@Composable
private fun TransitLines(modifier: Modifier) {
    val dim = Color(0xFF1C222C)
    Canvas(modifier) {
        val w = size.width; val h = size.height
        fun curve(p: List<Offset>) = Path().apply {
            moveTo(p[0].x, p[0].y)
            var i = 1
            while (i + 2 <= p.lastIndex) { cubicTo(p[i].x, p[i].y, p[i + 1].x, p[i + 1].y, p[i + 2].x, p[i + 2].y); i += 3 }
        }
        val s = Stroke(3.dp.toPx())
        drawPath(curve(listOf(Offset(w * .15f, 0f), Offset(w * .15f, h * .25f), Offset(w * .1f, h * .3f), Offset(w * .5f, h * .45f),
            Offset(w * 1.0f, h * .52f), Offset(w * .85f, h * .85f), Offset(w, h * .95f))), dim, style = s)
        drawPath(curve(listOf(Offset(0f, h * .3f), Offset(w * .4f, h * .33f), Offset(w * .7f, h * .4f), Offset(w, h * .25f))), dim, style = s)
        // Runs below the tagline so it never crosses the wordmark.
        val low = curve(listOf(Offset(0f, h * .70f), Offset(w * .3f, h * .74f), Offset(w * .6f, h * .81f), Offset(w, h * .77f)))
        drawPath(low, dim, style = s)
        val green = curve(listOf(Offset(0f, h * .82f), Offset(w * .3f, h * .78f), Offset(w * .45f, h * .7f), Offset(w * .6f, h * .66f),
            Offset(w * .75f, h * .62f), Offset(w * .9f, h * .63f), Offset(w, h * .63f)))
        drawPath(green, Accent.copy(alpha = 0.25f), style = Stroke(12.dp.toPx()))
        drawPath(green, Accent, style = s)
        // Stations sit exactly on their lines.
        fun on(path: Path, fraction: Float): Offset {
            val m = PathMeasure().apply { setPath(path, false) }
            return m.getPosition(m.length * fraction)
        }
        listOf(Offset(w * .3f, h * .355f), on(low, .82f)).forEach {
            drawCircle(dim, 10.dp.toPx(), it); drawCircle(Background, 6.dp.toPx(), it)
        }
        val g = on(green, .5f)
        drawCircle(Accent, 11.dp.toPx(), g); drawCircle(Background, 6.dp.toPx(), g)
    }
}
