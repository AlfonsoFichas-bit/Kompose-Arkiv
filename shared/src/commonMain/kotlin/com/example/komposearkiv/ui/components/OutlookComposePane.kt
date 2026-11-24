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
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.komposearkiv.theme.OutlookColors
import com.example.komposearkiv.ui.icons.ChevronDownIcon
import com.example.komposearkiv.ui.icons.CopilotLogo
import com.example.komposearkiv.ui.icons.MicrophoneIcon
import com.example.komposearkiv.ui.icons.PaperclipIcon
import com.example.komposearkiv.ui.icons.PromptOptionsFrameIcon
import com.example.komposearkiv.ui.icons.SearchMagnifierIcon
import com.example.komposearkiv.ui.icons.SendPaperPlaneIcon

@Composable
fun OutlookComposePane(
    toText: String,
    onToTextChange: (String) -> Unit,
    subjectText: String,
    onSubjectTextChange: (String) -> Unit,
    copilotPrompt: String,
    onCopilotPromptChange: (String) -> Unit,
    onSendClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val canSend = toText.isNotBlank() || subjectText.isNotBlank() || copilotPrompt.isNotBlank()

    Surface(
        modifier = modifier.fillMaxHeight(),
        shape = RoundedCornerShape(8.dp),
        color = OutlookColors.SurfaceWhite,
        shadowElevation = 1.dp,
        border = BorderStroke(1.dp, OutlookColors.PaneBorder),
    ) {
        Column(modifier = Modifier.fillMaxHeight()) {
            // Row 1: Send split button + From: kat@contoso.com + right icons
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .padding(horizontal = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                SendSplitButton(enabled = canSend, onClick = onSendClick)

                Spacer(Modifier.width(12.dp))

                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(4.dp))
                        .clickable { }
                        .padding(horizontal = 6.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "From: kat@contoso.com",
                        fontSize = 12.5.sp,
                        color = OutlookColors.TextSecondary,
                    )
                    Spacer(Modifier.width(6.dp))
                    ChevronDownIcon(modifier = Modifier.size(9.dp))
                }

                Spacer(Modifier.weight(1f))

                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(4.dp))
                        .clickable { }
                        .padding(horizontal = 6.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    SearchMagnifierIcon(
                        tint = OutlookColors.TextMuted,
                        modifier = Modifier.size(14.dp),
                    )
                    Spacer(Modifier.width(4.dp))
                    ChevronDownIcon(modifier = Modifier.size(8.dp))
                }
            }
            HorizontalDivider(thickness = 1.dp, color = OutlookColors.DividerHairline)

            // Row 2: To button + Recipient field + Cc Bcc
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(46.dp)
                    .padding(horizontal = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(4.dp))
                        .border(1.dp, OutlookColors.ControlBorder, RoundedCornerShape(4.dp))
                        .background(OutlookColors.SurfaceWhite)
                        .clickable { }
                        .padding(horizontal = 14.dp, vertical = 5.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = "To",
                        fontSize = 12.sp,
                        color = OutlookColors.TextPrimary,
                    )
                }

                Spacer(Modifier.width(10.dp))

                BasicTextField(
                    value = toText,
                    onValueChange = onToTextChange,
                    singleLine = true,
                    textStyle = TextStyle(
                        fontSize = 12.5.sp,
                        color = OutlookColors.TextPrimary,
                    ),
                    cursorBrush = SolidColor(OutlookColors.OutlookBlue),
                    modifier = Modifier.weight(1f),
                )

                Row(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "Cc",
                        fontSize = 12.sp,
                        color = OutlookColors.TextMuted,
                        modifier = Modifier.clickable { },
                    )
                    Text(
                        text = "Bcc",
                        fontSize = 12.sp,
                        color = OutlookColors.TextMuted,
                        modifier = Modifier.clickable { },
                    )
                }
            }
            HorizontalDivider(thickness = 1.dp, color = OutlookColors.DividerHairline)

            // Row 3: Add a subject + Draft saved at 11:00 AM
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(46.dp)
                    .padding(horizontal = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(modifier = Modifier.weight(1f)) {
                    if (subjectText.isEmpty()) {
                        Text(
                            text = "Add a subject",
                            fontSize = 13.5.sp,
                            color = OutlookColors.TextMuted,
                        )
                    }
                    BasicTextField(
                        value = subjectText,
                        onValueChange = onSubjectTextChange,
                        singleLine = true,
                        textStyle = TextStyle(
                            fontSize = 13.5.sp,
                            color = OutlookColors.TextPrimary,
                        ),
                        cursorBrush = SolidColor(OutlookColors.OutlookBlue),
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                Spacer(Modifier.width(12.dp))
                Text(
                    text = "Draft saved at 11:00 AM",
                    fontSize = 11.sp,
                    color = OutlookColors.TextSubtle,
                )
            }
            HorizontalDivider(thickness = 1.dp, color = OutlookColors.DividerHairline)

            // Compose Body with Draft with Copilot floating card
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .padding(horizontal = 16.dp, vertical = 22.dp),
            ) {
                DraftWithCopilotCard(
                    prompt = copilotPrompt,
                    onPromptChange = { if (it.length <= 2000) onCopilotPromptChange(it) },
                    onGenerateClick = onSendClick,
                )
            }
        }
    }
}

@Composable
private fun SendSplitButton(
    enabled: Boolean,
    onClick: () -> Unit,
) {
    val bgColor = if (enabled) OutlookColors.OutlookBlue else OutlookColors.DisabledButtonBg
    val borderColor = if (enabled) OutlookColors.OutlookBlue else OutlookColors.DisabledButtonBorder
    val fgColor = if (enabled) Color.White else OutlookColors.TextDisabled

    Row(
        modifier = Modifier
            .height(29.dp)
            .clip(RoundedCornerShape(4.dp))
            .background(bgColor)
            .border(1.dp, borderColor, RoundedCornerShape(4.dp)),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .fillMaxHeight()
                .clickable(enabled = enabled, onClick = onClick)
                .padding(horizontal = 14.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = "Send",
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
                color = fgColor,
            )
        }
        Box(
            modifier = Modifier
                .width(1.dp)
                .height(17.dp)
                .background(if (enabled) Color.White.copy(alpha = 0.3f) else OutlookColors.DividerHairline),
        )
        Box(
            modifier = Modifier
                .fillMaxHeight()
                .clickable(enabled = enabled) { }
                .padding(horizontal = 7.dp),
            contentAlignment = Alignment.Center,
        ) {
            ChevronDownIcon(
                tint = fgColor,
                modifier = Modifier.size(9.dp),
            )
        }
    }
}

@Composable
private fun DraftWithCopilotCard(
    prompt: String,
    onPromptChange: (String) -> Unit,
    onGenerateClick: () -> Unit,
) {
    val shape = RoundedCornerShape(10.dp)

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .shadow(
                elevation = 8.dp,
                shape = shape,
                ambientColor = Color.Black.copy(alpha = 0.14f),
                spotColor = Color.Black.copy(alpha = 0.14f),
            )
            .clip(shape)
            .background(OutlookColors.SurfaceWhite)
            .border(1.dp, OutlookColors.PaneBorder, shape)
            .drawWithContent {
                drawContent()
                // Signature Copilot rainbow gradient along the bottom rounded edge
                val radius = 10.dp.toPx()
                val strokeWidth = 2.4.dp.toPx()
                val inset = strokeWidth / 2f
                val w = size.width
                val h = size.height

                val bottomEdge = Path().apply {
                    moveTo(inset, h - radius)
                    quadraticTo(inset, h - inset, radius, h - inset)
                    lineTo(w - radius, h - inset)
                    quadraticTo(w - inset, h - inset, w - inset, h - radius)
                }
                drawPath(
                    path = bottomEdge,
                    brush = Brush.horizontalGradient(
                        colors = OutlookColors.CopilotGradient,
                        startX = 0f,
                        endX = w,
                    ),
                    style = Stroke(width = strokeWidth, cap = StrokeCap.Round),
                )
            }
            .padding(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 16.dp),
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // Card Header
            Row(verticalAlignment = Alignment.CenterVertically) {
                CopilotLogo(modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(9.dp))
                Text(
                    text = "Draft with Copilot",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = OutlookColors.TextPrimary,
                )
            }

            Spacer(Modifier.height(12.dp))

            // Prompt input area
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(88.dp)
                    .clip(RoundedCornerShape(7.dp))
                    .background(OutlookColors.CopilotInputBackground)
                    .border(1.dp, Color(0xFFEDF0F5), RoundedCornerShape(7.dp))
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.SpaceBetween,
            ) {
                BasicTextField(
                    value = prompt,
                    onValueChange = onPromptChange,
                    textStyle = TextStyle(
                        fontSize = 12.5.sp,
                        color = OutlookColors.TextPrimary,
                    ),
                    cursorBrush = SolidColor(OutlookColors.OutlookBlue),
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "${prompt.length}/2000",
                        fontSize = 11.5.sp,
                        color = OutlookColors.TextSubtle,
                    )

                    Spacer(Modifier.weight(1f))

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        PaperclipIcon(
                            modifier = Modifier
                                .size(15.dp)
                                .clickable { },
                        )
                        PromptOptionsFrameIcon(
                            modifier = Modifier
                                .size(15.dp)
                                .clickable { },
                        )
                        MicrophoneIcon(
                            modifier = Modifier
                                .size(15.dp)
                                .clickable { },
                        )
                        SendPaperPlaneIcon(
                            tint = if (prompt.isNotBlank()) OutlookColors.OutlookBlue else OutlookColors.TextSecondary,
                            modifier = Modifier
                                .size(15.dp)
                                .clickable(onClick = onGenerateClick),
                        )
                    }
                }
            }
        }
    }
}
