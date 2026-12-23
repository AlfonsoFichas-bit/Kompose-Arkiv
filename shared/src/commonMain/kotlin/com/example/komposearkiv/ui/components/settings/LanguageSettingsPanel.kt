package com.example.komposearkiv.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.komposearkiv.i18n.AppLanguage
import com.example.komposearkiv.i18n.str
import com.example.komposearkiv.theme.ArkivColors

@Composable
internal fun LanguageSettingsPanel(
    currentLanguage: AppLanguage,
    onSelectLanguage: (AppLanguage) -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                text = str("settings_lang_heading"),
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
                color = ArkivColors.TextPrimary,
            )
            Text(
                text = str("settings_lang_desc"),
                fontSize = 11.5.sp,
                lineHeight = 16.sp,
                color = ArkivColors.TextMuted,
            )
        }

        // Dynamically rendered from AppLanguage.entries + each language's strings.xml metadata!
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            AppLanguage.entries.reversed().forEach { langOpt ->
                LanguageChoiceCard(
                    badge = langOpt.badge,
                    title = langOpt.str("lang_display_name"),
                    subtitle = langOpt.str("lang_standard_subtitle"),
                    examples = langOpt.str("lang_terminology_examples"),
                    selected = currentLanguage == langOpt,
                    onClick = { onSelectLanguage(langOpt) },
                    modifier = Modifier.weight(1f),
                )
            }
        }

        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(6.dp),
            color = Color(0xFFF8FAFC),
            border = BorderStroke(1.dp, ArkivColors.PaneBorder),
        ) {
            Column(
                modifier = Modifier.padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(5.dp),
            ) {
                Text(
                    text = str("settings_xml_arch_title"),
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = ArkivColors.TitleBlue,
                )
                Text(
                    text = str("settings_xml_arch_body"),
                    fontSize = 11.sp,
                    lineHeight = 15.sp,
                    color = ArkivColors.TextSecondary,
                )
            }
        }
    }
}

@Composable
private fun LanguageChoiceCard(
    badge: String,
    title: String,
    subtitle: String,
    examples: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(8.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(8.dp),
        color = if (selected) ArkivColors.SelectionBlueSubtle else Color.White,
        border = BorderStroke(
            width = if (selected) 1.5.dp else 1.dp,
            color = if (selected) ArkivColors.AccentBlue else ArkivColors.ControlBorder,
        ),
    ) {
        Column(
            modifier = Modifier.padding(13.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(4.dp))
                        .background(if (selected) ArkivColors.AccentBlue else Color(0xFFE2E8F0))
                        .padding(horizontal = 7.dp, vertical = 2.dp),
                ) {
                    Text(
                        text = badge,
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (selected) Color.White else ArkivColors.TextSecondary,
                    )
                }
                Spacer(Modifier.width(8.dp))
                Text(
                    text = title,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = ArkivColors.TextPrimary,
                    modifier = Modifier.weight(1f),
                )
                if (selected) {
                    Box(
                        modifier = Modifier
                            .size(9.dp)
                            .clip(CircleShape)
                            .background(ArkivColors.AccentBlue),
                    )
                }
            }
            Text(subtitle, fontSize = 11.sp, fontWeight = FontWeight.Medium, color = ArkivColors.TextSecondary)
            Text(examples, fontSize = 10.sp, color = ArkivColors.TextMuted)
        }
    }
}
