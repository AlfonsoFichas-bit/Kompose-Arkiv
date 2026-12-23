package com.example.komposearkiv.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.layout
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.komposearkiv.theme.ArkivColors
import com.example.komposearkiv.ui.icons.FluentRibbonIcon
import com.example.komposearkiv.ui.icons.FluentRibbonIconKind

/**
 * Vertical Dock Strip on Left (`Browser`, `Toolbox`) or Right (`Properties`, `Notes`) matching Stitch Fluent side docks.
 * Renders each panel button with a crisp vector icon and a true 90-degree vertically rotated word label.
 */
data class DockStripTab(
    val id: String,
    val label: String,
    val active: Boolean,
    val icon: FluentRibbonIconKind? = null,
    val enabled: Boolean = true,
    val onClick: () -> Unit,
)

@Composable
fun FluentVerticalDockStrip(
    tabs: List<DockStripTab>,
    isLeftSide: Boolean,
    modifier: Modifier = Modifier,
) {
    Row(modifier = modifier.fillMaxHeight()) {
        if (!isLeftSide) {
            Box(Modifier.width(1.dp).fillMaxHeight().background(ArkivColors.PaneBorder))
        }
        Column(
            modifier = Modifier
                .width(28.dp)
                .fillMaxHeight()
                .background(ArkivColors.DockStripBackground)
                .padding(vertical = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            tabs.forEach { tab ->
                val isActive = tab.enabled && tab.active
                val contentTint = when {
                    !tab.enabled -> ArkivColors.TextDisabled
                    isActive -> ArkivColors.AccentBlue
                    else -> ArkivColors.TextSecondary
                }
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 2.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(if (isActive) ArkivColors.SelectionBlueSubtle else Color.Transparent)
                        .clickable(enabled = tab.enabled, onClick = tab.onClick),
                ) {
                    if (isActive) {
                        Box(
                            modifier = Modifier
                                .align(if (isLeftSide) Alignment.CenterStart else Alignment.CenterEnd)
                                .width(2.5.dp)
                                .height(32.dp)
                                .clip(RoundedCornerShape(2.dp))
                                .background(ArkivColors.AccentBlue),
                        )
                    }
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 10.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        if (tab.icon != null) {
                            FluentRibbonIcon(
                                kind = tab.icon,
                                tint = contentTint,
                                modifier = Modifier.size(13.dp),
                            )
                        }
                        VerticalRotatedDockLabel(
                            text = tab.label,
                            clockwise = !isLeftSide,
                            fontSize = 11.sp,
                            fontWeight = if (isActive) FontWeight.SemiBold else FontWeight.Medium,
                            color = contentTint,
                        )
                    }
                }
            }
        }
        if (isLeftSide) {
            Box(Modifier.width(1.dp).fillMaxHeight().background(ArkivColors.PaneBorder))
        }
    }
}

/**
 * Measures horizontal text cleanly and rotates its layer by -90° (left dock, reading bottom-to-top)
 * or +90° (right dock, reading top-to-bottom), swapping width & height in the layout pass so
 * full words fit unclipped inside narrow vertical side rails.
 */
@Composable
fun VerticalRotatedDockLabel(
    text: String,
    clockwise: Boolean,
    fontSize: TextUnit = 11.sp,
    fontWeight: FontWeight = FontWeight.Medium,
    color: Color,
    modifier: Modifier = Modifier,
) {
    Text(
        text = text,
        fontSize = fontSize,
        fontWeight = fontWeight,
        color = color,
        maxLines = 1,
        softWrap = false,
        modifier = modifier.layout { measurable, constraints ->
            val swappedConstraints = Constraints(
                minWidth = 0,
                maxWidth = if (constraints.hasBoundedHeight) constraints.maxHeight else Constraints.Infinity,
                minHeight = 0,
                maxHeight = if (constraints.hasBoundedWidth) constraints.maxWidth else Constraints.Infinity,
            )
            val placeable = measurable.measure(swappedConstraints)
            layout(placeable.height, placeable.width) {
                val x = (placeable.height - placeable.width) / 2
                val y = (placeable.width - placeable.height) / 2
                placeable.placeWithLayer(x, y) {
                    rotationZ = if (clockwise) 90f else -90f
                }
            }
        },
    )
}
