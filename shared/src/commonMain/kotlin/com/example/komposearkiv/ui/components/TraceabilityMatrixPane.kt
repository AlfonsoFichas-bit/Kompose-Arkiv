package com.example.komposearkiv.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.komposearkiv.core.data.TraceabilityMatrixData
import com.example.komposearkiv.i18n.LocalAppLanguage
import com.example.komposearkiv.i18n.UmlTerminology
import com.example.komposearkiv.i18n.str
import com.example.komposearkiv.theme.ArkivColors

@Composable
fun TraceabilityMatrixPane(
    matrix: TraceabilityMatrixData,
    sourceTypeFilter: String?,
    targetTypeFilter: String?,
    onSourceFilterChange: (String?) -> Unit,
    onTargetFilterChange: (String?) -> Unit,
    onToggleRelationship: (sourceId: Int, targetId: Int, connectorType: String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val lang = LocalAppLanguage.current
    val typeFilters = listOf<String?>(null, "Class", "Interface", "Actor", "UseCase", "Table", "ChenEntity", "ChenRelationship", "Component")
    val connectorTypes = listOf("Association", "Dependency", "Realisation", "Generalization", "EROneToMany", "ChenLink")
    var activeConnectorType by remember { mutableStateOf("Association") }

    Surface(
        modifier = modifier.fillMaxSize(),
        shape = RoundedCornerShape(8.dp),
        color = ArkivColors.SurfaceWhite,
        border = BorderStroke(1.dp, ArkivColors.PaneBorder),
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Header & Filters
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    text = str("mode_rel_matrix"),
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = ArkivColors.TextPrimary,
                )
                Spacer(Modifier.width(8.dp))
                Text(str("matrix_rows_label"), fontSize = 11.5.sp, color = ArkivColors.TextMuted)
                typeFilters.forEach { t ->
                    FilterChipPill(
                        label = if (t == null) str("matrix_filter_all") else UmlTerminology.objectTypeLabel(t, lang),
                        selected = sourceTypeFilter == t,
                        onClick = { onSourceFilterChange(t) },
                    )
                }
                Spacer(Modifier.width(8.dp))
                Text(str("matrix_cols_label"), fontSize = 11.5.sp, color = ArkivColors.TextMuted)
                typeFilters.forEach { t ->
                    FilterChipPill(
                        label = if (t == null) str("matrix_filter_all") else UmlTerminology.objectTypeLabel(t, lang),
                        selected = targetTypeFilter == t,
                        onClick = { onTargetFilterChange(t) },
                    )
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(ArkivColors.SurfaceSubtle)
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 14.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    str("matrix_toggle_hint"),
                    fontSize = 11.5.sp,
                    color = ArkivColors.TextSecondary,
                )
                connectorTypes.forEach { ct ->
                    FilterChipPill(
                        label = UmlTerminology.connectorTypeLabel(ct, "", lang),
                        selected = activeConnectorType == ct,
                        onClick = { activeConnectorType = ct },
                    )
                }
            }

            HorizontalDivider(color = ArkivColors.DividerHairline)

            val hScroll = rememberScrollState()
            val vScroll = rememberScrollState()

            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(vScroll)
                    .horizontalScroll(hScroll)
                    .padding(12.dp),
            ) {
                // Column header row
                Row {
                    Box(
                        modifier = Modifier
                            .width(180.dp)
                            .height(42.dp)
                            .background(ArkivColors.SurfaceSubtle)
                            .border(0.5.dp, ArkivColors.PaneBorder)
                            .padding(horizontal = 8.dp),
                        contentAlignment = Alignment.CenterStart,
                    ) {
                        Text(str("matrix_source_target_header"), fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = ArkivColors.TextMuted)
                    }
                    matrix.colElements.forEach { col ->
                        Box(
                            modifier = Modifier
                                .width(110.dp)
                                .height(42.dp)
                                .background(ArkivColors.SurfaceSubtle)
                                .border(0.5.dp, ArkivColors.PaneBorder)
                                .padding(horizontal = 6.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = col.name,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = ArkivColors.TextPrimary,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }

                // Matrix rows
                matrix.rowElements.forEach { rowEl ->
                    Row {
                        Box(
                            modifier = Modifier
                                .width(180.dp)
                                .height(34.dp)
                                .background(ArkivColors.SurfaceSubtle)
                                .border(0.5.dp, ArkivColors.PaneBorder)
                                .padding(horizontal = 8.dp),
                            contentAlignment = Alignment.CenterStart,
                        ) {
                            Text(
                                text = "${rowEl.name} (${UmlTerminology.objectTypeLabel(rowEl.objectType, lang)})",
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Medium,
                                color = ArkivColors.TextPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        matrix.colElements.forEach { colEl ->
                            val conns = matrix.cells[rowEl.objectId to colEl.objectId].orEmpty()
                            val isSelf = rowEl.objectId == colEl.objectId
                            val cellBg = when {
                                isSelf -> Color(0xFFF3F4F6)
                                conns.isNotEmpty() -> ArkivColors.SelectionBlueSubtle
                                else -> Color.White
                            }
                            Box(
                                modifier = Modifier
                                    .width(110.dp)
                                    .height(34.dp)
                                    .background(cellBg)
                                    .border(0.5.dp, ArkivColors.PaneBorder)
                                    .clickable(enabled = !isSelf) {
                                        onToggleRelationship(rowEl.objectId, colEl.objectId, activeConnectorType)
                                    },
                                contentAlignment = Alignment.Center,
                            ) {
                                if (conns.isNotEmpty()) {
                                    Text(
                                        text = conns.joinToString(", ") { it.connectorType.take(4) },
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = ArkivColors.AccentBlue,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun FilterChipPill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(4.dp))
            .background(if (selected) ArkivColors.SelectionBlue else Color.White)
            .border(1.dp, if (selected) ArkivColors.AccentBlue else ArkivColors.ControlBorder, RoundedCornerShape(4.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 3.dp),
    ) {
        Text(
            text = label,
            fontSize = 11.sp,
            fontWeight = FontWeight.Medium,
            color = if (selected) ArkivColors.AccentBlue else ArkivColors.TextSecondary,
        )
    }
}
