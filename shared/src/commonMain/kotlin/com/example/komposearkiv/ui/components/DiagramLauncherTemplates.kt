package com.example.komposearkiv.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.komposearkiv.theme.ArkivColors

import com.example.komposearkiv.i18n.AppLanguage
import com.example.komposearkiv.i18n.str

data class DiagramLauncherTemplate(
    val diagramType: String,
    val title: String,
    val shortBadge: String,
    val category: String,
    val defaultName: String,
    val summary: String,
    val nativeElements: String,
)

fun softwareDiagramTemplates(language: AppLanguage = AppLanguage.EN): List<DiagramLauncherTemplate> = listOf(
    DiagramLauncherTemplate(
        diagramType = "Logical",
        title = language.str("diag_title_logical"),
        shortBadge = "CLS",
        category = language.str("tmpl_cat_uml_structural"),
        defaultName = language.str("tmpl_def_logical"),
        summary = language.str("tmpl_sum_logical"),
        nativeElements = language.str("tmpl_elem_logical"),
    ),
    DiagramLauncherTemplate(
        diagramType = "Sequence",
        title = language.str("diag_title_sequence"),
        shortBadge = "SEQ",
        category = language.str("tmpl_cat_uml_behavioral"),
        defaultName = language.str("tmpl_def_sequence"),
        summary = language.str("tmpl_sum_sequence"),
        nativeElements = language.str("tmpl_elem_sequence"),
    ),
    DiagramLauncherTemplate(
        diagramType = "Data Modeling",
        title = language.str("tmpl_title_data_modeling"),
        shortBadge = "ERD",
        category = language.str("tmpl_cat_db_erd"),
        defaultName = language.str("tmpl_def_data_modeling"),
        summary = language.str("tmpl_sum_data_modeling"),
        nativeElements = language.str("tmpl_elem_data_modeling"),
    ),
    DiagramLauncherTemplate(
        diagramType = "Chen ER",
        title = language.str("diag_title_chen_er"),
        shortBadge = "CHN",
        category = language.str("tmpl_cat_db_erd"),
        defaultName = language.str("tmpl_def_chen_er"),
        summary = language.str("tmpl_sum_chen_er"),
        nativeElements = language.str("tmpl_elem_chen_er"),
    ),
    DiagramLauncherTemplate(
        diagramType = "Use Case",
        title = language.str("diag_title_use_case"),
        shortBadge = "UC",
        category = language.str("tmpl_cat_uml_behavioral"),
        defaultName = language.str("tmpl_def_use_case"),
        summary = language.str("tmpl_sum_use_case"),
        nativeElements = language.str("tmpl_elem_use_case"),
    ),
    DiagramLauncherTemplate(
        diagramType = "Activity",
        title = language.str("diag_title_activity"),
        shortBadge = "ACT",
        category = language.str("tmpl_cat_uml_behavioral"),
        defaultName = language.str("tmpl_def_activity"),
        summary = language.str("tmpl_sum_activity"),
        nativeElements = language.str("tmpl_elem_activity"),
    ),
    DiagramLauncherTemplate(
        diagramType = "Statechart",
        title = language.str("diag_title_statechart"),
        shortBadge = "STM",
        category = language.str("tmpl_cat_uml_behavioral"),
        defaultName = language.str("tmpl_def_statechart"),
        summary = language.str("tmpl_sum_statechart"),
        nativeElements = language.str("tmpl_elem_statechart"),
    ),
    DiagramLauncherTemplate(
        diagramType = "Component",
        title = language.str("diag_title_component"),
        shortBadge = "CMP",
        category = language.str("tmpl_cat_uml_structural"),
        defaultName = language.str("tmpl_def_component"),
        summary = language.str("tmpl_sum_component"),
        nativeElements = language.str("tmpl_elem_component"),
    ),
    DiagramLauncherTemplate(
        diagramType = "Deployment",
        title = language.str("diag_title_deployment"),
        shortBadge = "DEP",
        category = language.str("tmpl_cat_uml_structural"),
        defaultName = language.str("tmpl_def_deployment"),
        summary = language.str("tmpl_sum_deployment"),
        nativeElements = language.str("tmpl_elem_deployment"),
    ),
    DiagramLauncherTemplate(
        diagramType = "Architecture",
        title = language.str("diag_title_architecture"),
        shortBadge = "C4",
        category = language.str("tmpl_cat_arch_specs"),
        defaultName = language.str("tmpl_def_architecture"),
        summary = language.str("tmpl_sum_architecture"),
        nativeElements = language.str("tmpl_elem_architecture"),
    ),
    DiagramLauncherTemplate(
        diagramType = "Requirements",
        title = language.str("diag_title_requirements"),
        shortBadge = "REQ",
        category = language.str("tmpl_cat_arch_specs"),
        defaultName = language.str("tmpl_def_requirements"),
        summary = language.str("tmpl_sum_requirements"),
        nativeElements = language.str("tmpl_elem_requirements"),
    ),
    DiagramLauncherTemplate(
        diagramType = "Package",
        title = language.str("diag_title_package"),
        shortBadge = "PKG",
        category = language.str("tmpl_cat_uml_structural"),
        defaultName = language.str("tmpl_def_package"),
        summary = language.str("tmpl_sum_package"),
        nativeElements = language.str("tmpl_elem_package"),
    ),
)

val SoftwareDiagramTemplates: List<DiagramLauncherTemplate> = softwareDiagramTemplates(AppLanguage.EN)

@Composable
internal fun DiagramTemplateCard(
    template: DiagramLauncherTemplate,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(8.dp))
            .background(if (selected) Color(0xFFEFF6FF) else Color(0xFFF8FAFC))
            .border(
                width = if (selected) 1.5.dp else 1.dp,
                color = if (selected) ArkivColors.AccentBlue else ArkivColors.PaneBorder,
                shape = RoundedCornerShape(8.dp),
            )
            .clickable(onClick = onClick)
            .padding(11.dp),
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(11.dp),
    ) {
        Box(
            modifier = Modifier
                .size(width = 68.dp, height = 56.dp)
                .clip(RoundedCornerShape(6.dp))
                .background(Color.White)
                .border(1.dp, if (selected) ArkivColors.AccentBlue.copy(alpha = 0.4f) else Color(0xFFE2E8F0), RoundedCornerShape(6.dp)),
            contentAlignment = Alignment.Center,
        ) {
            DiagramTypeMiniPreviewCanvas(diagramType = template.diagramType)
        }

        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(3.dp))
                        .background(if (selected) ArkivColors.AccentBlue else Color(0xFFDBEAFE))
                        .padding(horizontal = 5.dp, vertical = 1.dp),
                ) {
                    Text(
                        text = template.shortBadge,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (selected) Color.White else ArkivColors.AccentBlue,
                    )
                }
                Text(
                    text = template.title,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = ArkivColors.TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Text(
                text = template.summary,
                fontSize = 10.5.sp,
                lineHeight = 14.sp,
                color = ArkivColors.TextSecondary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
internal fun DiagramTypeMiniPreviewCanvas(diagramType: String) {
    Canvas(modifier = Modifier.size(width = 56.dp, height = 44.dp)) {
        val h = size.height
        val blue = Color(0xFF0078D4)
        val slate = Color(0xFF475569)
        val lightBlue = Color(0xFFDBEAFE)
        val mint = Color(0xFFD1FAE5)
        val green = Color(0xFF059669)

        when (diagramType) {
            "Logical" -> {
                drawRoundRect(lightBlue, Offset(2f, 3f), Size(22f, 16f), CornerRadius(2f, 2f))
                drawRoundRect(blue, Offset(2f, 3f), Size(22f, 16f), CornerRadius(2f, 2f), style = Stroke(1.3f))
                drawLine(blue, Offset(2f, 9f), Offset(24f, 9f), 1f)

                drawRoundRect(Color.White, Offset(32f, 22f), Size(22f, 18f), CornerRadius(2f, 2f))
                drawRoundRect(slate, Offset(32f, 22f), Size(22f, 18f), CornerRadius(2f, 2f), style = Stroke(1.2f))
                drawLine(slate, Offset(32f, 28f), Offset(54f, 28f), 1f)

                drawLine(slate, Offset(24f, 11f), Offset(43f, 11f), 1.2f)
                drawLine(slate, Offset(43f, 11f), Offset(43f, 22f), 1.2f)
            }

            "Sequence" -> {
                drawRoundRect(lightBlue, Offset(4f, 3f), Size(16f, 9f), CornerRadius(2f, 2f))
                drawRoundRect(blue, Offset(4f, 3f), Size(16f, 9f), CornerRadius(2f, 2f), style = Stroke(1.2f))
                drawRoundRect(lightBlue, Offset(36f, 3f), Size(16f, 9f), CornerRadius(2f, 2f))
                drawRoundRect(blue, Offset(36f, 3f), Size(16f, 9f), CornerRadius(2f, 2f), style = Stroke(1.2f))
                val dash = PathEffect.dashPathEffect(floatArrayOf(3f, 3f))
                drawLine(slate, Offset(12f, 12f), Offset(12f, h - 2f), 1.1f, pathEffect = dash)
                drawLine(slate, Offset(44f, 12f), Offset(44f, h - 2f), 1.1f, pathEffect = dash)
                drawLine(blue, Offset(12f, 21f), Offset(44f, 21f), 1.4f)
                drawLine(slate, Offset(44f, 31f), Offset(12f, 31f), 1.2f, pathEffect = dash)
            }

            "Data Modeling" -> {
                drawRoundRect(mint, Offset(2f, 6f), Size(21f, 30f), CornerRadius(2f, 2f))
                drawRoundRect(green, Offset(2f, 6f), Size(21f, 30f), CornerRadius(2f, 2f), style = Stroke(1.2f))
                drawRoundRect(mint, Offset(33f, 6f), Size(21f, 30f), CornerRadius(2f, 2f))
                drawRoundRect(green, Offset(33f, 6f), Size(21f, 30f), CornerRadius(2f, 2f), style = Stroke(1.2f))
                drawLine(green, Offset(23f, 21f), Offset(33f, 21f), 1.3f)
                drawLine(green, Offset(28f, 21f), Offset(33f, 16f), 1.3f)
                drawLine(green, Offset(28f, 21f), Offset(33f, 26f), 1.3f)
            }

            "Chen ER" -> {
                val navy = Color(0xFF12102E)
                val lavender = Color(0xFFE4E6F6)
                val yellow = Color(0xFFF6FCD2)
                // Left entity box + ● PK/FK and ○ common antennas
                drawLine(navy, Offset(9f, 18f), Offset(6f, 8f), 1.1f)
                drawCircle(navy, radius = 2.2f, center = Offset(5.5f, 7f))
                drawLine(navy, Offset(14f, 18f), Offset(16f, 8f), 1.1f)
                drawCircle(lavender, radius = 2.2f, center = Offset(16.5f, 7f))
                drawCircle(navy, radius = 2.2f, center = Offset(16.5f, 7f), style = Stroke(1.05f))
                drawRect(lavender, Offset(2f, 18f), Size(16f, 12f))
                drawRect(navy, Offset(2f, 18f), Size(16f, 12f), style = Stroke(1.2f))

                // Center diamond + bottom ○ antenna
                val d = Path().apply {
                    moveTo(28f, 16f)
                    lineTo(36f, 24f)
                    lineTo(28f, 32f)
                    lineTo(20f, 24f)
                    close()
                }
                drawLine(navy, Offset(28f, 32f), Offset(28f, 38f), 1.1f)
                drawCircle(lavender, radius = 2.1f, center = Offset(28f, 39.5f))
                drawCircle(navy, radius = 2.1f, center = Offset(28f, 39.5f), style = Stroke(1.05f))
                drawPath(d, yellow)
                drawPath(d, navy, style = Stroke(1.15f))

                // Right entity box + ● PK/FK antenna
                drawLine(navy, Offset(45f, 18f), Offset(43f, 8f), 1.1f)
                drawCircle(navy, radius = 2.2f, center = Offset(42.5f, 7f))
                drawRect(lavender, Offset(38f, 18f), Size(16f, 12f))
                drawRect(navy, Offset(38f, 18f), Size(16f, 12f), style = Stroke(1.2f))

                drawLine(navy, Offset(18f, 24f), Offset(20f, 24f), 1.2f)
                drawLine(navy, Offset(36f, 24f), Offset(38f, 24f), 1.2f)
            }

            "Use Case" -> {
                drawRoundRect(Color(0xFFF8FAFC), Offset(20f, 3f), Size(34f, 38f), CornerRadius(2f, 2f))
                drawRoundRect(Color(0xFFE2E8F0), Offset(20f, 3f), Size(34f, 7f), CornerRadius(2f, 2f))
                drawRoundRect(slate, Offset(20f, 3f), Size(34f, 38f), CornerRadius(2f, 2f), style = Stroke(1.3f))

                drawCircle(slate, radius = 3.2f, center = Offset(7f, 15f), style = Stroke(1.3f))
                drawLine(slate, Offset(7f, 18.2f), Offset(7f, 28f), 1.3f)
                drawLine(slate, Offset(3f, 22f), Offset(11f, 22f), 1.3f)
                drawLine(slate, Offset(7f, 28f), Offset(3.5f, 34f), 1.2f)
                drawLine(slate, Offset(7f, 28f), Offset(10.5f, 34f), 1.2f)

                drawOval(lightBlue, Offset(25f, 13f), Size(24f, 11f))
                drawOval(blue, Offset(25f, 13f), Size(24f, 11f), style = Stroke(1.2f))
                drawOval(lightBlue, Offset(25f, 27f), Size(24f, 10f))
                drawOval(blue, Offset(25f, 27f), Size(24f, 10f), style = Stroke(1.2f))

                drawLine(slate, Offset(11f, 21f), Offset(25f, 18.5f), 1.2f)
            }

            "Activity" -> {
                drawCircle(slate, radius = 3.5f, center = Offset(7f, h / 2))
                drawRoundRect(lightBlue, Offset(15f, h / 2 - 7f), Size(18f, 14f), CornerRadius(7f, 7f))
                drawRoundRect(blue, Offset(15f, h / 2 - 7f), Size(18f, 14f), CornerRadius(7f, 7f), style = Stroke(1.2f))
                val d = Path().apply {
                    moveTo(45f, h / 2 - 7f)
                    lineTo(52f, h / 2)
                    lineTo(45f, h / 2 + 7f)
                    lineTo(38f, h / 2)
                    close()
                }
                drawPath(d, Color(0xFFFEF3C7))
                drawPath(d, Color(0xFFCA8A04), style = Stroke(1.2f))
                drawLine(slate, Offset(10.5f, h / 2), Offset(15f, h / 2), 1.2f)
                drawLine(slate, Offset(33f, h / 2), Offset(38f, h / 2), 1.2f)
            }

            "Statechart" -> {
                drawRoundRect(lightBlue, Offset(4f, 12f), Size(20f, 18f), CornerRadius(6f, 6f))
                drawRoundRect(blue, Offset(4f, 12f), Size(20f, 18f), CornerRadius(6f, 6f), style = Stroke(1.2f))
                drawRoundRect(lightBlue, Offset(33f, 12f), Size(20f, 18f), CornerRadius(6f, 6f))
                drawRoundRect(blue, Offset(33f, 12f), Size(20f, 18f), CornerRadius(6f, 6f), style = Stroke(1.2f))
                drawLine(slate, Offset(24f, 21f), Offset(33f, 21f), 1.3f)
            }

            "Component" -> {
                drawRoundRect(lightBlue, Offset(4f, 10f), Size(23f, 24f), CornerRadius(3f, 3f))
                drawRoundRect(blue, Offset(4f, 10f), Size(23f, 24f), CornerRadius(3f, 3f), style = Stroke(1.3f))
                drawRect(Color.White, Offset(2f, 15f), Size(5f, 4f))
                drawRect(blue, Offset(2f, 15f), Size(5f, 4f), style = Stroke(1f))
                drawRect(Color.White, Offset(2f, 23f), Size(5f, 4f))
                drawRect(blue, Offset(2f, 23f), Size(5f, 4f), style = Stroke(1f))
                drawLine(slate, Offset(27f, 22f), Offset(37f, 22f), 1.2f)
                drawCircle(Color.White, radius = 3.5f, center = Offset(41f, 22f))
                drawCircle(blue, radius = 3.5f, center = Offset(41f, 22f), style = Stroke(1.3f))
                drawArc(slate, startAngle = 110f, sweepAngle = 140f, useCenter = false, topLeft = Offset(38f, 16.5f), size = Size(11f, 11f), style = Stroke(1.3f))
            }

            "Deployment" -> {
                drawRect(lightBlue, Offset(3f, 13f), Size(18f, 20f))
                drawRect(blue, Offset(3f, 13f), Size(18f, 20f), style = Stroke(1.2f))
                drawLine(blue, Offset(3f, 13f), Offset(7f, 9f), 1.1f)
                drawLine(blue, Offset(7f, 9f), Offset(25f, 9f), 1.1f)
                drawLine(blue, Offset(21f, 13f), Offset(25f, 9f), 1.1f)

                drawRect(Color(0xFFF1F5F9), Offset(33f, 15f), Size(17f, 18f))
                drawRect(slate, Offset(33f, 15f), Size(17f, 18f), style = Stroke(1.2f))
                drawLine(slate, Offset(21f, 23f), Offset(33f, 23f), 1.3f)
            }

            "Architecture" -> {
                val dash = PathEffect.dashPathEffect(floatArrayOf(3f, 2.5f))
                drawRoundRect(slate, Offset(2f, 4f), Size(52f, 36f), CornerRadius(3f, 3f), style = Stroke(1.1f, pathEffect = dash))
                drawRoundRect(lightBlue, Offset(6f, 12f), Size(19f, 20f), CornerRadius(3f, 3f))
                drawRoundRect(blue, Offset(6f, 12f), Size(19f, 20f), CornerRadius(3f, 3f), style = Stroke(1.2f))
                drawRoundRect(mint, Offset(33f, 13f), Size(17f, 19f), CornerRadius(3f, 3f))
                drawOval(mint, Offset(33f, 10f), Size(17f, 6f))
                drawOval(green, Offset(33f, 10f), Size(17f, 6f), style = Stroke(1.1f))
                drawLine(slate, Offset(25f, 22f), Offset(33f, 22f), 1.2f)
            }

            "Requirements" -> {
                drawRoundRect(Color.White, Offset(3f, 6f), Size(26f, 14f), CornerRadius(2f, 2f))
                drawRoundRect(slate, Offset(3f, 6f), Size(26f, 14f), CornerRadius(2f, 2f), style = Stroke(1.1f))
                drawRect(green, Offset(3f, 6f), Size(3.5f, 14f))

                drawRoundRect(Color.White, Offset(26f, 24f), Size(27f, 14f), CornerRadius(2f, 2f))
                drawRoundRect(blue, Offset(26f, 24f), Size(27f, 14f), CornerRadius(2f, 2f), style = Stroke(1.1f))
                drawRect(blue, Offset(26f, 24f), Size(3.5f, 14f))

                val dash = PathEffect.dashPathEffect(floatArrayOf(3f, 2.5f))
                drawLine(slate, Offset(29f, 13f), Offset(39f, 24f), 1.2f, pathEffect = dash)
            }

            else -> {
                drawRect(lightBlue, Offset(4f, 7f), Size(10f, 5f))
                drawRect(blue, Offset(4f, 7f), Size(10f, 5f), style = Stroke(1.1f))
                drawRect(lightBlue, Offset(4f, 12f), Size(20f, 22f))
                drawRect(blue, Offset(4f, 12f), Size(20f, 22f), style = Stroke(1.2f))

                drawRect(Color(0xFFF1F5F9), Offset(32f, 9f), Size(10f, 5f))
                drawRect(slate, Offset(32f, 9f), Size(10f, 5f), style = Stroke(1.1f))
                drawRect(Color(0xFFF8FAFC), Offset(32f, 14f), Size(20f, 20f))
                drawRect(slate, Offset(32f, 14f), Size(20f, 20f), style = Stroke(1.2f))

                val dash = PathEffect.dashPathEffect(floatArrayOf(3f, 2.5f))
                drawLine(slate, Offset(24f, 23f), Offset(32f, 23f), 1.2f, pathEffect = dash)
            }
        }
    }
}
