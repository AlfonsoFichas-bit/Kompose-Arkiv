package com.example.komposearkiv

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.komposearkiv.model.MailListTab
import com.example.komposearkiv.model.NavRailDestination
import com.example.komposearkiv.model.OutlookSampleData
import com.example.komposearkiv.model.RibbonTab
import com.example.komposearkiv.theme.OutlookColors
import com.example.komposearkiv.theme.OutlookTheme
import com.example.komposearkiv.ui.components.OutlookCommandHeader
import com.example.komposearkiv.ui.components.OutlookComposePane
import com.example.komposearkiv.ui.components.OutlookFolderPane
import com.example.komposearkiv.ui.components.OutlookMessageListPane
import com.example.komposearkiv.ui.components.OutlookNavRail
import com.example.komposearkiv.ui.components.OutlookTitleBar

@Composable
@Preview
fun App(
    onMinimize: () -> Unit = {},
    onMaximize: () -> Unit = {},
    onClose: () -> Unit = {},
    titleBarWrapper: @Composable (@Composable () -> Unit) -> Unit = { content -> content() },
) {
    OutlookTheme {
        var searchQuery by remember { mutableStateOf("") }
        var selectedNav by remember { mutableStateOf(NavRailDestination.Mail) }
        var selectedRibbonTab by remember { mutableStateOf(RibbonTab.Home) }
        var showFolderPane by remember { mutableStateOf(true) }
        var expandedFolderGroups by remember {
            mutableStateOf(
                OutlookSampleData.folderGroups
                    .filter { it.initiallyExpanded }
                    .map { it.id }
                    .toSet(),
            )
        }
        var selectedFolderId by remember { mutableStateOf("main_inbox") }
        var selectedListTab by remember { mutableStateOf(MailListTab.Focused) }
        var selectedMessageId by remember { mutableStateOf("mona") }

        var toText by remember { mutableStateOf("") }
        var subjectText by remember { mutableStateOf("") }
        var copilotPrompt by remember { mutableStateOf("") }

        val visibleMessages = remember(selectedListTab, searchQuery) {
            OutlookSampleData.messages.filter { msg ->
                val tabMatch = when (selectedListTab) {
                    MailListTab.Focused -> msg.isFocused
                    MailListTab.Other -> !msg.isFocused
                }
                val queryMatch = searchQuery.isBlank() ||
                    msg.sender.contains(searchQuery, ignoreCase = true) ||
                    msg.subject.contains(searchQuery, ignoreCase = true) ||
                    msg.preview.contains(searchQuery, ignoreCase = true)
                tabMatch && queryMatch
            }
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(OutlookColors.ShellHeaderBackground),
        ) {
            titleBarWrapper {
                OutlookTitleBar(
                    searchQuery = searchQuery,
                    onSearchQueryChange = { searchQuery = it },
                    onMinimize = onMinimize,
                    onMaximize = onMaximize,
                    onClose = onClose,
                )
            }

            Row(modifier = Modifier.weight(1f)) {
                OutlookNavRail(
                    selectedDestination = selectedNav,
                    onSelectDestination = { selectedNav = it },
                )

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(topStart = 10.dp))
                        .background(Color(0xFFF5F7FB)),
                ) {
                    OutlookCommandHeader(
                        selectedTab = selectedRibbonTab,
                        onSelectTab = { selectedRibbonTab = it },
                        onToggleFolderPane = { showFolderPane = !showFolderPane },
                        onNewMailClick = {
                            toText = ""
                            subjectText = ""
                            copilotPrompt = ""
                        },
                    )

                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .padding(start = 6.dp, end = 8.dp, top = 8.dp, bottom = 8.dp),
                    ) {
                        if (showFolderPane) {
                            OutlookFolderPane(
                                groups = OutlookSampleData.folderGroups,
                                expandedGroupIds = expandedFolderGroups,
                                selectedFolderId = selectedFolderId,
                                onToggleGroup = { groupId ->
                                    expandedFolderGroups = if (groupId in expandedFolderGroups) {
                                        expandedFolderGroups - groupId
                                    } else {
                                        expandedFolderGroups + groupId
                                    }
                                },
                                onSelectFolder = { selectedFolderId = it.id },
                            )
                            Spacer(Modifier.width(4.dp))
                        }

                        OutlookMessageListPane(
                            selectedTab = selectedListTab,
                            onSelectTab = { selectedListTab = it },
                            messages = visibleMessages,
                            selectedMessageId = selectedMessageId,
                            onSelectMessage = { selectedMessageId = it.id },
                        )

                        Spacer(Modifier.width(8.dp))

                        OutlookComposePane(
                            toText = toText,
                            onToTextChange = { toText = it },
                            subjectText = subjectText,
                            onSubjectTextChange = { subjectText = it },
                            copilotPrompt = copilotPrompt,
                            onCopilotPromptChange = { copilotPrompt = it },
                            onSendClick = {
                                toText = ""
                                subjectText = ""
                                copilotPrompt = ""
                            },
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }
        }
    }
}
