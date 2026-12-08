package com.example.komposearkiv.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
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
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.isSecondaryPressed
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.komposearkiv.core.model.EaDiagram
import com.example.komposearkiv.core.model.EaElement
import com.example.komposearkiv.core.model.EaPackage
import com.example.komposearkiv.i18n.str
import com.example.komposearkiv.settings.LocalAppUiFontFamily
import com.example.komposearkiv.theme.ArkivColors
import com.example.komposearkiv.ui.icons.FluentRibbonIcon
import com.example.komposearkiv.ui.icons.FluentRibbonIconKind

/**
 * Intercepts secondary mouse button (right-click) presses on desktop Compose components,
 * consuming the event so nested tree rows do not also fire the outer empty-area context menu.
 */
@Composable
fun Modifier.onSecondaryClick(onRightClick: (Offset) -> Unit): Modifier {
    val latestCallback by rememberUpdatedState(onRightClick)
    return this.pointerInput(Unit) {
        awaitEachGesture {
            val event = awaitPointerEvent(PointerEventPass.Main)
            if (event.type == PointerEventType.Press &&
                event.buttons.isSecondaryPressed &&
                event.changes.none { it.isConsumed }
            ) {
                val pos = event.changes.firstOrNull()?.position ?: Offset.Zero
                event.changes.forEach { it.consume() }
                latestCallback(pos)
            }
        }
    }
}

sealed interface BrowserNamePromptState {
    data class CreateSubpackage(
        val parentPackageId: Int,
        val parentPackageName: String,
        val suggestedName: String,
    ) : BrowserNamePromptState

    data class RenamePackage(
        val pkg: EaPackage,
    ) : BrowserNamePromptState

    data class RenameDiagram(
        val diagram: EaDiagram,
    ) : BrowserNamePromptState
}

/**
 * Right-click context menu anchored to a Folder / Package row in the Project Browser.
 * Creating a folder from here always nests it inside [pkg].
 */
@Composable
fun PackageFolderContextMenu(
    expanded: Boolean,
    pkg: EaPackage,
    isNodeExpanded: Boolean,
    offset: DpOffset = DpOffset.Zero,
    onDismiss: () -> Unit,
    onCreateNamedSubpackage: () -> Unit,
    onQuickCreateSubpackage: () -> Unit,
    onNewDiagramHere: () -> Unit,
    onRenamePackage: () -> Unit,
    onToggleExpand: () -> Unit,
    onDeletePackage: () -> Unit,
) {
    val isPrincipalRoot = pkg.parentId == 0
    DropdownMenu(
        expanded = expanded,
        onDismissRequest = onDismiss,
        offset = offset,
        modifier = Modifier.background(Color.White),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(Color(0xFFF8FAFC))
                .padding(horizontal = 12.dp, vertical = 6.dp),
        ) {
            Text(
                text = pkg.name,
                fontSize = 11.5.sp,
                fontWeight = FontWeight.SemiBold,
                color = ArkivColors.TitleBlue,
            )
            Text(
                text = if (isPrincipalRoot) {
                    str("ctx_principal_root_pkg")
                } else {
                    str("ctx_subpackage_folder")
                },
                fontSize = 9.5.sp,
                color = ArkivColors.TextMuted,
            )
        }
        HorizontalDivider(color = ArkivColors.DividerHairline)

        DropdownMenuItem(
            leadingIcon = { FluentRibbonIcon(FluentRibbonIconKind.AddPackage, ArkivColors.AccentBlue) },
            text = {
                Text(
                    str("ctx_new_subfolder_named"),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                )
            },
            onClick = {
                onDismiss()
                onCreateNamedSubpackage()
            },
        )
        DropdownMenuItem(
            leadingIcon = { FluentRibbonIcon(FluentRibbonIconKind.AddPackage, ArkivColors.TextSecondary) },
            text = {
                Text(
                    str("ctx_quick_subpackage_here"),
                    fontSize = 12.sp,
                )
            },
            onClick = {
                onDismiss()
                onQuickCreateSubpackage()
            },
        )
        DropdownMenuItem(
            leadingIcon = { FluentRibbonIcon(FluentRibbonIconKind.AddDiagram, ArkivColors.AccentBlue) },
            text = {
                Text(
                    str("ctx_new_diagram_in_folder"),
                    fontSize = 12.sp,
                )
            },
            onClick = {
                onDismiss()
                onNewDiagramHere()
            },
        )
        HorizontalDivider(color = ArkivColors.DividerHairline)
        DropdownMenuItem(
            leadingIcon = { FluentRibbonIcon(FluentRibbonIconKind.EditRename, ArkivColors.TextSecondary) },
            text = { Text(str("ctx_rename_folder"), fontSize = 12.sp) },
            onClick = {
                onDismiss()
                onRenamePackage()
            },
        )
        DropdownMenuItem(
            leadingIcon = { FluentRibbonIcon(FluentRibbonIconKind.BrowserTree, ArkivColors.TextSecondary) },
            text = {
                Text(
                    if (isNodeExpanded) str("ctx_collapse_folder") else str("ctx_expand_folder"),
                    fontSize = 12.sp,
                )
            },
            onClick = {
                onDismiss()
                onToggleExpand()
            },
        )
        if (!isPrincipalRoot) {
            HorizontalDivider(color = ArkivColors.DividerHairline)
            DropdownMenuItem(
                leadingIcon = { FluentRibbonIcon(FluentRibbonIconKind.DeleteTrash, ArkivColors.RedFlag) },
                text = {
                    Text(
                        str("ctx_delete_folder"),
                        fontSize = 12.sp,
                        color = ArkivColors.RedFlag,
                    )
                },
                onClick = {
                    onDismiss()
                    onDeletePackage()
                },
            )
        }
    }
}

/**
 * Right-click context menu when clicking OUTSIDE any folder on the Project Browser surface.
 * Guarantees that any created package/subpackage is ALWAYS nested inside [principalRootPackage].
 */
@Composable
fun BrowserEmptyAreaContextMenu(
    expanded: Boolean,
    principalRootPackage: EaPackage?,
    offset: DpOffset = DpOffset.Zero,
    onDismiss: () -> Unit,
    onCreateNamedSubpackageUnderRoot: () -> Unit,
    onQuickSubpackageUnderRoot: () -> Unit,
    onNewDiagramUnderRoot: () -> Unit,
    onExpandAll: () -> Unit,
    onCollapseSubpackages: () -> Unit,
) {
    val rootName = principalRootPackage?.name ?: str("ctx_principal_root_pkg")
    DropdownMenu(
        expanded = expanded,
        onDismissRequest = onDismiss,
        offset = offset,
        modifier = Modifier.background(Color.White),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(Color(0xFFF8FAFC))
                .padding(horizontal = 12.dp, vertical = 6.dp),
        ) {
            Text(
                text = str("ctx_root_nesting_header", rootName),
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                color = ArkivColors.TitleBlue,
            )
            Text(
                text = str("ctx_root_nesting_subtitle"),
                fontSize = 9.5.sp,
                color = ArkivColors.TextMuted,
            )
        }
        HorizontalDivider(color = ArkivColors.DividerHairline)

        DropdownMenuItem(
            leadingIcon = { FluentRibbonIcon(FluentRibbonIconKind.AddPackage, ArkivColors.AccentBlue) },
            text = {
                Text(
                    str("ctx_new_folder_in_root", rootName),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                )
            },
            onClick = {
                onDismiss()
                onCreateNamedSubpackageUnderRoot()
            },
        )
        DropdownMenuItem(
            leadingIcon = { FluentRibbonIcon(FluentRibbonIconKind.AddPackage, ArkivColors.TextSecondary) },
            text = {
                Text(
                    str("ctx_quick_subpackage_in_root", rootName),
                    fontSize = 12.sp,
                )
            },
            onClick = {
                onDismiss()
                onQuickSubpackageUnderRoot()
            },
        )
        DropdownMenuItem(
            leadingIcon = { FluentRibbonIcon(FluentRibbonIconKind.AddDiagram, ArkivColors.AccentBlue) },
            text = {
                Text(
                    str("ctx_new_diagram_in_root", rootName),
                    fontSize = 12.sp,
                )
            },
            onClick = {
                onDismiss()
                onNewDiagramUnderRoot()
            },
        )
        HorizontalDivider(color = ArkivColors.DividerHairline)
        DropdownMenuItem(
            leadingIcon = { FluentRibbonIcon(FluentRibbonIconKind.BrowserTree, ArkivColors.TextSecondary) },
            text = { Text(str("ctx_expand_all_folders"), fontSize = 12.sp) },
            onClick = {
                onDismiss()
                onExpandAll()
            },
        )
        DropdownMenuItem(
            leadingIcon = { FluentRibbonIcon(FluentRibbonIconKind.BrowserTree, ArkivColors.TextMuted) },
            text = { Text(str("ctx_collapse_subfolders"), fontSize = 12.sp) },
            onClick = {
                onDismiss()
                onCollapseSubpackages()
            },
        )
    }
}

@Composable
fun BrowserDiagramContextMenu(
    expanded: Boolean,
    diagram: EaDiagram,
    onDismiss: () -> Unit,
    onOpenDiagram: () -> Unit,
    onRenameDiagram: () -> Unit,
    onDeleteDiagram: () -> Unit,
) {
    DropdownMenu(
        expanded = expanded,
        onDismissRequest = onDismiss,
        modifier = Modifier.background(Color.White),
    ) {
        DropdownMenuItem(
            leadingIcon = { FluentRibbonIcon(FluentRibbonIconKind.AddDiagram, ArkivColors.AccentBlue) },
            text = { Text(str("ctx_open_diagram"), fontSize = 12.sp, fontWeight = FontWeight.Medium) },
            onClick = {
                onDismiss()
                onOpenDiagram()
            },
        )
        DropdownMenuItem(
            leadingIcon = { FluentRibbonIcon(FluentRibbonIconKind.EditRename, ArkivColors.TextSecondary) },
            text = { Text(str("ctx_rename_diagram"), fontSize = 12.sp) },
            onClick = {
                onDismiss()
                onRenameDiagram()
            },
        )
        HorizontalDivider(color = ArkivColors.DividerHairline)
        DropdownMenuItem(
            leadingIcon = { FluentRibbonIcon(FluentRibbonIconKind.DeleteTrash, ArkivColors.RedFlag) },
            text = { Text(str("ctx_delete_diagram"), fontSize = 12.sp, color = ArkivColors.RedFlag) },
            onClick = {
                onDismiss()
                onDeleteDiagram()
            },
        )
    }
}

@Composable
fun BrowserElementContextMenu(
    expanded: Boolean,
    element: EaElement,
    canPlaceOnDiagram: Boolean,
    onDismiss: () -> Unit,
    onSelectInspect: () -> Unit,
    onPlaceOnDiagram: () -> Unit,
) {
    DropdownMenu(
        expanded = expanded,
        onDismissRequest = onDismiss,
        modifier = Modifier.background(Color.White),
    ) {
        DropdownMenuItem(
            leadingIcon = { FluentRibbonIcon(FluentRibbonIconKind.PropertiesSliders, ArkivColors.AccentBlue) },
            text = { Text(str("ctx_inspect_properties"), fontSize = 12.sp, fontWeight = FontWeight.Medium) },
            onClick = {
                onDismiss()
                onSelectInspect()
            },
        )
        if (canPlaceOnDiagram) {
            DropdownMenuItem(
                leadingIcon = { FluentRibbonIcon(FluentRibbonIconKind.AddElement, ArkivColors.AccentBlue) },
                text = { Text(str("ctx_place_on_diagram"), fontSize = 12.sp) },
                onClick = {
                    onDismiss()
                    onPlaceOnDiagram()
                },
            )
        }
    }
}

/**
 * Compact auto-focused Fluent modal prompt for naming a new subfolder/subpackage
 * or renaming an existing folder/diagram (Enter confirms immediately, Escape cancels).
 */
@Composable
fun FluentBrowserNameDialog(
    prompt: BrowserNamePromptState,
    onConfirm: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    val initialText = when (prompt) {
        is BrowserNamePromptState.CreateSubpackage -> prompt.suggestedName
        is BrowserNamePromptState.RenamePackage -> prompt.pkg.name
        is BrowserNamePromptState.RenameDiagram -> prompt.diagram.name
    }
    var field by remember(prompt) {
        mutableStateOf(TextFieldValue(initialText, TextRange(0, initialText.length)))
    }
    val focusRequester = remember { FocusRequester() }
    val uiFont = LocalAppUiFontFamily.current

    LaunchedEffect(prompt) {
        runCatching { focusRequester.requestFocus() }
    }

    val title = when (prompt) {
        is BrowserNamePromptState.CreateSubpackage -> str("dlg_create_nested_folder")
        is BrowserNamePromptState.RenamePackage -> str("dlg_rename_folder")
        is BrowserNamePromptState.RenameDiagram -> str("dlg_rename_diagram")
    }
    val subtitle = when (prompt) {
        is BrowserNamePromptState.CreateSubpackage -> str("dlg_nested_inside", prompt.parentPackageName)
        is BrowserNamePromptState.RenamePackage -> str("dlg_repo_pkg_name")
        is BrowserNamePromptState.RenameDiagram -> str("dlg_diagram_title")
    }

    val commit = {
        val cleaned = field.text.trim()
        if (cleaned.isNotEmpty()) {
            onConfirm(cleaned)
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            modifier = Modifier.width(390.dp),
            shape = RoundedCornerShape(8.dp),
            color = Color.White,
            border = BorderStroke(1.dp, Color(0xFFCBD5E1)),
            shadowElevation = 14.dp,
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(40.dp)
                        .background(ArkivColors.MicaTitleBar)
                        .padding(horizontal = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    FluentRibbonIcon(
                        kind = if (prompt is BrowserNamePromptState.CreateSubpackage) {
                            FluentRibbonIconKind.AddPackage
                        } else {
                            FluentRibbonIconKind.EditRename
                        },
                        tint = ArkivColors.FluentSkyIndicator,
                        modifier = Modifier.size(15.dp),
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = title,
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Color.White,
                        modifier = Modifier.weight(1f),
                    )
                    Text(
                        text = "✕",
                        fontSize = 12.sp,
                        color = Color(0xFFCBD5E1),
                        modifier = Modifier.clickable(onClick = onDismiss).padding(4.dp),
                    )
                }

                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Text(subtitle, fontSize = 11.sp, color = ArkivColors.TextMuted)

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(32.dp)
                            .clip(RoundedCornerShape(5.dp))
                            .background(Color(0xFFF8FAFC))
                            .border(1.5.dp, ArkivColors.AccentBlue, RoundedCornerShape(5.dp))
                            .padding(horizontal = 10.dp),
                        contentAlignment = Alignment.CenterStart,
                    ) {
                        BasicTextField(
                            value = field,
                            onValueChange = { field = it },
                            singleLine = true,
                            textStyle = TextStyle(
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.Medium,
                                color = ArkivColors.TextPrimary,
                                fontFamily = uiFont,
                            ),
                            cursorBrush = SolidColor(ArkivColors.AccentBlue),
                            modifier = Modifier
                                .fillMaxWidth()
                                .focusRequester(focusRequester)
                                .desktopTextFieldDeleteSupport(
                                    value = field,
                                    onValueChange = { field = it },
                                    onEnter = commit,
                                    onEscape = onDismiss,
                                ),
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(5.dp))
                                .border(1.dp, ArkivColors.ControlBorder, RoundedCornerShape(5.dp))
                                .clickable(onClick = onDismiss)
                                .padding(horizontal = 12.dp, vertical = 5.dp),
                        ) {
                            Text(str("btn_cancel"), fontSize = 11.5.sp, color = ArkivColors.TextSecondary)
                        }
                        Spacer(Modifier.width(8.dp))
                        val enabled = field.text.trim().isNotEmpty()
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(5.dp))
                                .background(if (enabled) ArkivColors.AccentBlue else ArkivColors.DisabledButtonBg)
                                .clickable(enabled = enabled, onClick = commit)
                                .padding(horizontal = 14.dp, vertical = 5.dp),
                        ) {
                            Text(
                                text = if (prompt is BrowserNamePromptState.CreateSubpackage) {
                                    str("btn_create_folder")
                                } else {
                                    str("btn_save")
                                },
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = if (enabled) Color.White else ArkivColors.TextDisabled,
                            )
                        }
                    }
                }
            }
        }
    }
}
