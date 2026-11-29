package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ui.theme.AmberWarningBg
import com.example.ui.theme.AmberWarningBorder
import com.example.ui.theme.AmberWarningText
import com.example.ui.theme.BorderSage
import com.example.ui.theme.ForestPrimary

@Composable
fun PageHeader(
    title: String,
    subtitle: String,
    radiusKm: Long,
    onSelectRadius: ((Long) -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    var radiusMenuExpanded by remember { mutableStateOf(false) }
    val radiusChoices = listOf(10L, 15L, 20L, 30L)

    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Top
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Surface(
                    color = ForestPrimary,
                    shape = CircleShape,
                    modifier = Modifier.size(6.dp)
                ) {}
                Text(
                    text = "MENO PENSIERI, PIÙ RISPARMIO",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Bold
                )
            }
            Text(
                text = title,
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.padding(top = 4.dp)
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 2.dp)
            )
        }
        Spacer(Modifier.width(12.dp))
        Box(modifier = Modifier.padding(top = 4.dp)) {
            Surface(
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, BorderSage),
                shape = RoundedCornerShape(50),
                modifier = Modifier
                    .defaultMinSize(minHeight = 40.dp)
                    .then(
                        if (onSelectRadius != null) {
                            Modifier.clickable { radiusMenuExpanded = true }
                        } else {
                            Modifier
                        }
                    )
                    .testTag("header_radius_pill")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.LocationOn,
                        contentDescription = "Raggio di ricerca",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(15.dp)
                    )
                    Text(
                        text = "Entro $radiusKm km",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Icon(
                        imageVector = Icons.Default.KeyboardArrowDown,
                        contentDescription = if (onSelectRadius != null) "Cambia raggio" else null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
            if (onSelectRadius != null) {
                DropdownMenu(
                    expanded = radiusMenuExpanded,
                    onDismissRequest = { radiusMenuExpanded = false }
                ) {
                    radiusChoices.forEach { r ->
                        DropdownMenuItem(
                            text = { Text("Entro $r km") },
                            trailingIcon = if (r == radiusKm) {
                                {
                                    Icon(
                                        imageVector = Icons.Default.Check,
                                        contentDescription = "Selezionato",
                                        tint = ForestPrimary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            } else null,
                            onClick = {
                                radiusMenuExpanded = false
                                onSelectRadius(r)
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun EmptyListWarningBanner(
    message: String,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        color = AmberWarningBg,
        border = BorderStroke(1.dp, AmberWarningBorder),
        shape = RoundedCornerShape(14.dp),
        modifier = modifier
            .fillMaxWidth()
            .testTag("empty_list_warning_banner")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = message,
                style = MaterialTheme.typography.bodyMedium,
                color = AmberWarningText,
                fontWeight = FontWeight.Medium,
                modifier = Modifier.weight(1f)
            )
            TextButton(onClick = onDismiss) {
                Text(
                    text = "Chiudi",
                    color = AmberWarningText,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}

@Composable
fun GroceryBagIllustration(
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier,
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.size(120.dp)) {
            val w = size.width
            val h = size.height
            val cx = w / 2f
            val cy = h / 2f

            // Soft circular backdrop
            drawCircle(
                color = Color(0xFFD9E9DD),
                radius = w * 0.42f,
                center = Offset(cx, cy + h * 0.03f)
            )

            // Baguette sticking out left
            drawRoundRect(
                color = Color(0xFFE0B472),
                topLeft = Offset(cx - w * 0.22f, cy - h * 0.34f),
                size = Size(w * 0.16f, h * 0.38f),
                cornerRadius = CornerRadius(w * 0.08f, w * 0.08f)
            )

            // Milk carton middle-right
            drawRoundRect(
                color = Color(0xFFE9F2F8),
                topLeft = Offset(cx - w * 0.04f, cy - h * 0.28f),
                size = Size(w * 0.16f, h * 0.30f),
                cornerRadius = CornerRadius(w * 0.02f, w * 0.02f)
            )
            drawRect(
                color = Color(0xFF9AC2DF),
                topLeft = Offset(cx - w * 0.04f, cy - h * 0.19f),
                size = Size(w * 0.16f, h * 0.06f)
            )

            // Green leaf / salad right
            drawOval(
                color = Color(0xFF3E8C5B),
                topLeft = Offset(cx + w * 0.07f, cy - h * 0.26f),
                size = Size(w * 0.17f, h * 0.24f)
            )
            drawOval(
                color = Color(0xFF286C43),
                topLeft = Offset(cx + w * 0.14f, cy - h * 0.19f),
                size = Size(w * 0.14f, h * 0.18f)
            )

            // Kraft paper grocery bag body
            val bagPath = Path().apply {
                moveTo(cx - w * 0.28f, cy - h * 0.06f)
                lineTo(cx + w * 0.28f, cy - h * 0.06f)
                lineTo(cx + w * 0.23f, cy + h * 0.34f)
                lineTo(cx - w * 0.23f, cy + h * 0.34f)
                close()
            }
            drawPath(bagPath, color = Color(0xFFD6B48C))

            // Bag folded rim
            drawRoundRect(
                color = Color(0xFFC29C71),
                topLeft = Offset(cx - w * 0.29f, cy - h * 0.09f),
                size = Size(w * 0.58f, h * 0.07f),
                cornerRadius = CornerRadius(w * 0.02f, w * 0.02f)
            )

            // Green checkmark badge on the bag
            val badgeCenter = Offset(cx, cy + h * 0.14f)
            drawCircle(
                color = Color(0xFF236943),
                radius = w * 0.11f,
                center = badgeCenter
            )
            val checkPath = Path().apply {
                moveTo(badgeCenter.x - w * 0.045f, badgeCenter.y + h * 0.005f)
                lineTo(badgeCenter.x - w * 0.01f, badgeCenter.y + h * 0.04f)
                lineTo(badgeCenter.x + w * 0.05f, badgeCenter.y - h * 0.035f)
            }
            drawPath(
                path = checkPath,
                color = Color.White,
                style = Stroke(width = w * 0.025f, cap = StrokeCap.Round, join = StrokeJoin.Round)
            )

            // Decorative sparkles
            drawCircle(color = Color(0xFFE7B64C), radius = w * 0.022f, center = Offset(cx - w * 0.34f, cy - h * 0.18f))
            drawCircle(color = Color(0xFF236943), radius = w * 0.016f, center = Offset(cx + w * 0.35f, cy + h * 0.08f))
        }
    }
}
