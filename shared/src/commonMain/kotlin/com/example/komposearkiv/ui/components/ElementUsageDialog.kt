package com.example.komposearkiv.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.komposearkiv.core.data.ElementDiagramUsage
import com.example.komposearkiv.core.model.EaDiagram
import com.example.komposearkiv.core.model.EaElement
import com.example.komposearkiv.i18n.LocalAppLanguage
import com.example.komposearkiv.i18n.UmlTerminology
import com.example.komposearkiv.i18n.str
import com.example.komposearkiv.theme.ArkivColors
import com.example.komposearkiv.theme.ArkivTheme

/**
 * Fluent Design modal displaying all diagrams across the `.ark` repository where [element] appears (`Ctrl+U`).
 * Clicking any row or its "Open & Focus" action opens the diagram tab, selects the element, and centers the camera.
 */
@Composable
fun ElementUsageDialog(
    element: EaElement,
    usages: List<ElementDiagramUsage>,
    activeDiagramId: Int = 0,
    uiFontFamilyName: String = "",
    uiFontScalePercent: Int = 100,
    onOpenDiagramAndFocus: (EaDiagram) -> Unit,
    onDismiss: () -> Unit,
) {
    val lang = LocalAppLanguage.current
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        ArkivTheme(
            uiFontFamilyName = uiFontFamilyName,
            uiFontScalePercent = uiFontScalePercent,
        ) {
            Surface(
                modifier = Modifier.width(540.dp),
                shape = RoundedCornerShape(10.dp),
                color = Color.White,
                border = BorderStroke(1.dp, Color(0xFFCBD5E1)),
                shadowElevation = 14.dp,
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    // Mica Title Header
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(46.dp)
                            .background(ArkivColors.MicaTitleBar)
                            .padding(horizontal = 16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Text(
                            text = lang.str("usage_dlg_title"),
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = Color.White,
                        )
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(4.dp))
                                .background(ArkivColors.AccentBlue)
                                .padding(horizontal = 7.dp, vertical = 2.dp),
                        ) {
                            Text(
                                text = lang.str("usage_dlg_count_badge", usages.size),
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = Color.White,
                            )
                        }
                        Spacer(Modifier.weight(1f))
                        Text(
                            text = "✕",
                            fontSize = 13.sp,
                            color = Color(0xFFCBD5E1),
                            modifier = Modifier
                                .clip(RoundedCornerShape(4.dp))
                                .clickable(onClick = onDismiss)
                                .padding(horizontal = 6.dp, vertical = 3.dp),
                        )
                    }

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        val typeLabel = UmlTerminology.objectTypeLabel(element.objectType, lang)
                        Text(
                            text = lang.str("usage_dlg_subtitle", element.name.ifBlank { "#${element.objectId}" }, typeLabel),
                            fontSize = 12.sp,
                            color = ArkivColors.TextSecondary,
                        )

                        if (usages.isEmpty()) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(ArkivColors.SurfaceSubtle)
                                    .border(1.dp, ArkivColors.PaneBorder, RoundedCornerShape(6.dp))
                                    .padding(18.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = lang.str("usage_dlg_empty"),
                                    fontSize = 12.sp,
                                    color = ArkivColors.TextMuted,
                                )
                            }
                        } else {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(max = 310.dp)
                                    .verticalScroll(rememberScrollState()),
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                usages.forEach { usage ->
                                    val isCurrent = usage.diagram.diagramId == activeDiagramId
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(6.dp))
                                            .background(
                                                if (isCurrent) ArkivColors.SelectionBlueSubtle else ArkivColors.SurfaceSubtle,
                                            )
                                            .border(
                                                width = 1.dp,
                                                color = if (isCurrent) ArkivColors.AccentBlue else ArkivColors.PaneBorder,
                                                shape = RoundedCornerShape(6.dp),
                                            )
                                            .clickable { onOpenDiagramAndFocus(usage.diagram) }
                                            .padding(horizontal = 12.dp, vertical = 9.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(4.dp))
                                                .background(ArkivColors.SelectionBlue)
                                                .padding(horizontal = 7.dp, vertical = 3.dp),
                                        ) {
                                            Text(
                                                text = UmlTerminology.diagramTypeShortBadge(usage.diagram.diagramType, lang),
                                                fontSize = 10.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = ArkivColors.TitleBlue,
                                            )
                                        }

                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = usage.diagram.name,
                                                fontSize = 12.5.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                color = ArkivColors.TextPrimary,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                            if (usage.packagePath.isNotBlank()) {
                                                Text(
                                                    text = usage.packagePath,
                                                    fontSize = 10.5.sp,
                                                    color = ArkivColors.TextMuted,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                )
                                            }
                                        }

                                        Box(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(5.dp))
                                                .background(ArkivColors.AccentBlue)
                                                .clickable { onOpenDiagramAndFocus(usage.diagram) }
                                                .padding(horizontal = 10.dp, vertical = 5.dp),
                                        ) {
                                            Text(
                                                text = lang.str("usage_dlg_open_btn"),
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                color = Color.White,
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    HorizontalDivider(color = ArkivColors.DividerHairline, thickness = 1.dp)

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(ArkivColors.SurfaceSubtle)
                            .padding(horizontal = 16.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.End,
                    ) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(5.dp))
                                .background(Color.White)
                                .border(1.dp, ArkivColors.ControlBorder, RoundedCornerShape(5.dp))
                                .clickable(onClick = onDismiss)
                                .padding(horizontal = 14.dp, vertical = 6.dp),
                        ) {
                            Text(
                                text = lang.str("usage_dlg_close_btn"),
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Medium,
                                color = ArkivColors.TextPrimary,
                            )
                        }
                    }
                }
            }
        }
    }
}
