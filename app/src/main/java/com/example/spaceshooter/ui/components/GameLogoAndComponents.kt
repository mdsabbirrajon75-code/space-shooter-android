package com.example.spaceshooter.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.spaceshooter.config.ShipSpec
import com.example.ui.theme.CyanBright
import com.example.ui.theme.CyanHighlight
import com.example.ui.theme.GoldCredit
import com.example.ui.theme.SpaceBlue
import com.example.ui.theme.SpaceBorder
import com.example.ui.theme.SpaceDeepNavy
import com.example.ui.theme.SpaceSurface
import com.example.ui.theme.SpaceSurfaceElevated
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun SpaceLogoBadge(modifier: Modifier = Modifier) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Canvas(modifier = Modifier.size(40.dp)) {
            val w = size.width
            val h = size.height
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(CyanHighlight.copy(alpha = 0.35f), Color.Transparent)
                ),
                radius = w * 0.55f
            )
            drawCircle(
                color = CyanHighlight.copy(alpha = 0.6f),
                radius = w * 0.44f,
                style = Stroke(width = 2.dp.toPx())
            )
            val ship = Path().apply {
                moveTo(w * 0.5f, h * 0.14f)
                lineTo(w * 0.66f, h * 0.48f)
                lineTo(w * 0.86f, h * 0.72f)
                lineTo(w * 0.62f, h * 0.70f)
                lineTo(w * 0.5f, h * 0.84f)
                lineTo(w * 0.38f, h * 0.70f)
                lineTo(w * 0.14f, h * 0.72f)
                lineTo(w * 0.34f, h * 0.48f)
                close()
            }
            drawPath(ship, color = SpaceBlue)
            drawPath(ship, color = CyanBright, style = Stroke(width = 2.dp.toPx()))
            drawCircle(Color.White, radius = w * 0.06f, center = Offset(w * 0.5f, h * 0.45f))
        }

        Column {
            Text(
                text = "SPACE SHOOTER",
                style = MaterialTheme.typography.headlineMedium.copy(
                    color = TextPrimary,
                    letterSpacing = 2.sp
                ),
                maxLines = 1
            )
            Text(
                text = "ORBITAL VANGUARD • ARCADE",
                style = MaterialTheme.typography.labelSmall.copy(
                    color = CyanHighlight,
                    letterSpacing = 1.4.sp
                ),
                maxLines = 1
            )
        }
    }
}

@Composable
fun ShipPreviewCanvas(
    spec: ShipSpec,
    thrusterPhase: Float,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(spec.primaryColor.copy(alpha = 0.25f), Color.Transparent)
            ),
            radius = size.minDimension * 0.52f
        )
        val scaleFactor = size.minDimension / 68f
        withTransform({
            translate(size.width * 0.5f, size.height * 0.52f)
            scale(scaleFactor, scaleFactor, Offset.Zero)
        }) {
            drawShipGeometry(spec = spec, thrusterPhase = thrusterPhase)
        }
    }
}

@Composable
fun SpacePanelCard(
    modifier: Modifier = Modifier,
    borderColor: Color = SpaceBorder,
    backgroundColor: Color = SpaceSurface.copy(alpha = 0.9f),
    content: @Composable () -> Unit
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = backgroundColor,
        border = BorderStroke(1.dp, borderColor)
    ) {
        content()
    }
}

@Composable
fun ArcadeActionButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    containerColor: Color = CyanHighlight,
    contentColor: Color = SpaceDeepNavy
) {
    Button(
        onClick = onClick,
        modifier = modifier.height(50.dp),
        shape = RoundedCornerShape(12.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = containerColor,
            contentColor = contentColor
        ),
        elevation = ButtonDefaults.buttonElevation(defaultElevation = 6.dp)
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
        )
    }
}

@Composable
fun StatProgressBar(
    label: String,
    ratio: Float,
    barColor: Color,
    valueText: String,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(text = label, style = MaterialTheme.typography.labelSmall, color = TextSecondary)
            Text(text = valueText, style = MaterialTheme.typography.labelSmall, color = TextPrimary)
        }
        Spacer(modifier = Modifier.height(4.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(RoundedCornerShape(4.dp))
                .background(SpaceSurfaceElevated)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(ratio.coerceIn(0f, 1f))
                    .height(6.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(barColor)
            )
        }
    }
}

@Composable
fun CreditsChip(credits: Int, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(20.dp),
        color = SpaceSurfaceElevated,
        border = BorderStroke(1.dp, GoldCredit.copy(alpha = 0.55f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(GoldCredit)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = "$credits CR",
                style = MaterialTheme.typography.labelMedium.copy(color = GoldCredit)
            )
        }
    }
}
