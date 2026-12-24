package com.example.komposearkiv.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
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
import com.example.komposearkiv.diagram.canvas.ConnectorRoutingMode
import com.example.komposearkiv.diagram.canvas.DiagramAlignmentAction
import com.example.komposearkiv.diagram.theme.DiagramVisualTheme
import com.example.komposearkiv.diagram.typography.DiagramFontSpec
import com.example.komposearkiv.i18n.LocalAppLanguage
import com.example.komposearkiv.i18n.UmlTerminology
import com.example.komposearkiv.model.EaPerspective
import com.example.komposearkiv.model.ElementStylePreset
import com.example.komposearkiv.model.EngineeringSubTab
import com.example.komposearkiv.model.RibbonTab
import com.example.komposearkiv.theme.ArkivColors
import com.example.komposearkiv.workspace.RibbonActionAvailability

@Composable
fun ArkivCommandHeader(
    selectedTab: RibbonTab,
    onSelectTab: (RibbonTab) -> Unit,
    projectName: String = "",
    activePerspective: EaPerspective = EaPerspective.AllPerspectives,
    onOpenStartPage: () -> Unit = {},
    onOpenArkClick: () -> Unit = {},
    onNewProjectClick: () -> Unit = {},
    onSaveDirectArkClick: () -> Unit = {},
    onSaveArkClick: () -> Unit = {},
    onCloseProjectClick: () -> Unit = {},
    onOpenSettingsClick: () -> Unit = {},
    onExitAppClick: () -> Unit = {},
    onAddPackageClick: () -> Unit = {},
    onOpenDiagramLauncher: () -> Unit = {},
    onCreateDiagramOfType: (String) -> Unit = {},
    onAddPrimaryElementClick: () -> Unit = {},
    onOpenSpecificationManager: () -> Unit = {},
    onNavigateMatrixClick: () -> Unit = {},
    onNavigateSqlClick: () -> Unit = {},
    onOpenEngineeringSubTab: (EngineeringSubTab) -> Unit = {},
    onUndoClick: () -> Unit = {},
    onRedoClick: () -> Unit = {},
    onDeleteClick: () -> Unit = {},
    onCopyClick: () -> Unit = {},
    onPasteNewClick: () -> Unit = {},
    onPasteLinkClick: () -> Unit = {},
    onDuplicateClick: () -> Unit = {},
    onSelectPointerClick: () -> Unit = {},
    diagramFontSpec: DiagramFontSpec = DiagramFontSpec.DEFAULT,
    onDiagramFontSpecChange: (DiagramFontSpec) -> Unit = {},
    diagramTheme: DiagramVisualTheme = DiagramVisualTheme.DEFAULT,
    onSelectDiagramTheme: (DiagramVisualTheme) -> Unit = {},
    activeStylePreset: ElementStylePreset = ElementStylePreset.Default,
    onApplyStylePreset: (ElementStylePreset) -> Unit = {},
    onApplyFillColor: (Int) -> Unit = {},
    onApplyBorderColor: (Int) -> Unit = {},
    onApplyFontColor: (Int) -> Unit = {},
    onApplyBorderWidth: (Int) -> Unit = {},
    onAlignAction: (DiagramAlignmentAction) -> Unit = {},
    routingMode: ConnectorRoutingMode = ConnectorRoutingMode.Orthogonal,
    onSelectRoutingMode: (ConnectorRoutingMode) -> Unit = {},
    onAutoLayoutClick: (directionLr: Boolean) -> Unit = {},
    onExportPngClick: () -> Unit = {},
    onExportSvgClick: () -> Unit = {},
    onQuickGenerateCode: (String) -> Unit = {},
    onToggleBrowserPane: () -> Unit = {},
    onToggleToolboxPane: () -> Unit = {},
    onTogglePropertiesPane: () -> Unit = {},
    onToggleStressClick: () -> Unit = {},
    onResetZoomClick: () -> Unit = {},
    onToggleLanguage: () -> Unit = {},
    showBrowserPane: Boolean = true,
    showToolboxPane: Boolean = true,
    showPropertiesPane: Boolean = true,
    showMinimap: Boolean = true,
    canTransformToPhysicalErd: Boolean = false,
    onToggleMinimap: () -> Unit = {},
    onTransformMdaClick: () -> Unit = {},
    onFindInDiagramsClick: () -> Unit = {},
    stressTestActive: Boolean = false,
    hasSelection: Boolean = false,
    availability: RibbonActionAvailability = RibbonActionAvailability.NO_PROJECT_OPEN,
    modifier: Modifier = Modifier,
) {
    val lang = LocalAppLanguage.current
    val colorPalette = rememberRibbonColorPalette(lang)

    Column(modifier = modifier.fillMaxWidth()) {
        // 1. Dark Mica Ribbon Tab Strip (#191D26) with EA-style Application Quick-Access Icon Button on the left
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(31.dp)
                .background(ArkivColors.MicaRibbonTabStrip),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            RibbonAppQuickMenuButton(
                projectName = projectName,
                lang = lang,
                availability = availability,
                onOpenStartPage = onOpenStartPage,
                onNewProjectClick = onNewProjectClick,
                onOpenArkClick = onOpenArkClick,
                onSaveDirectArkClick = onSaveDirectArkClick,
                onSaveArkClick = onSaveArkClick,
                onCloseProjectClick = onCloseProjectClick,
                onOpenDiagramLauncher = onOpenDiagramLauncher,
                onNavigateSqlClick = onNavigateSqlClick,
                onExportPngClick = onExportPngClick,
                onExportSvgClick = onExportSvgClick,
                onOpenEngineeringSubTab = onOpenEngineeringSubTab,
                onOpenSettingsClick = onOpenSettingsClick,
                onToggleLanguage = onToggleLanguage,
                onExitAppClick = onExitAppClick,
                modifier = Modifier.padding(start = 10.dp, end = 6.dp),
            )
            Box(
                modifier = Modifier
                    .width(1.dp)
                    .height(16.dp)
                    .background(Color(0xFF334155)),
            )
            HorizontalGestureScrollStrip(
                modifier = Modifier
                    .weight(1f)
                    .height(31.dp),
                edgeSurfaceColor = ArkivColors.MicaRibbonTabStrip,
                chevronTint = Color(0xFFE2E8F0),
                chevronPillBackground = Color(0xFF283548),
                contentPadding = PaddingValues(start = 6.dp, end = 12.dp),
                verticalAlignment = Alignment.Bottom,
                horizontalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                RibbonTab.entries.forEach { tab ->
                    val isSelected = tab == selectedTab
                    val tabHasActiveActions = availability.hasAnyEnabledActionInTab(tab)
                    Column(
                        modifier = Modifier
                            .clip(RoundedCornerShape(topStart = 4.dp, topEnd = 4.dp))
                            .background(if (isSelected) Color(0xFF252D3D) else Color.Transparent)
                            .clickable { onSelectTab(tab) }
                            .padding(start = 11.dp, end = 11.dp, top = 5.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Text(
                            text = UmlTerminology.ribbonTabLabel(tab, lang),
                            fontSize = 12.sp,
                            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                            color = when {
                                isSelected -> Color.White
                                tabHasActiveActions -> Color(0xFFCBD5E1)
                                else -> Color(0xFF7C8BA1)
                            },
                        )
                        Spacer(Modifier.height(4.dp))
                        Box(
                            modifier = Modifier
                                .width(26.dp)
                                .height(2.5.dp)
                                .background(
                                    color = if (isSelected) ArkivColors.FluentSkyIndicator else Color.Transparent,
                                    shape = RoundedCornerShape(2.dp),
                                ),
                        )
                    }
                }
            }
        }

        // 2. Single-Line White Fluent Action Ribbon (42.dp)
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .height(42.dp),
            color = ArkivColors.SurfaceWhite,
            shadowElevation = 1.dp,
        ) {
            Column {
                HorizontalGestureScrollStrip(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    resetKey = selectedTab,
                    edgeSurfaceColor = ArkivColors.SurfaceWhite,
                    chevronTint = Color(0xFF334155),
                    chevronPillBackground = Color(0xFFE2E8F0),
                    contentPadding = PaddingValues(horizontal = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    when (selectedTab) {
                        RibbonTab.Start -> StartRibbonTabContent(
                            availability = availability,
                            showBrowserPane = showBrowserPane,
                            showToolboxPane = showToolboxPane,
                            showPropertiesPane = showPropertiesPane,
                            onOpenStartPage = onOpenStartPage,
                            onOpenArkClick = onOpenArkClick,
                            onNewProjectClick = onNewProjectClick,
                            onOpenDiagramLauncher = onOpenDiagramLauncher,
                            onSaveDirectArkClick = onSaveDirectArkClick,
                            onSaveArkClick = onSaveArkClick,
                            onCloseProjectClick = onCloseProjectClick,
                            onExportPngClick = onExportPngClick,
                            onExportSvgClick = onExportSvgClick,
                            onNavigateSqlClick = onNavigateSqlClick,
                            onToggleBrowserPane = onToggleBrowserPane,
                            onToggleToolboxPane = onToggleToolboxPane,
                            onTogglePropertiesPane = onTogglePropertiesPane,
                            onOpenSettingsClick = onOpenSettingsClick,
                        )

                        RibbonTab.Design -> DesignRibbonTabContent(
                            lang = lang,
                            availability = availability,
                            activePerspective = activePerspective,
                            hasSelection = hasSelection,
                            showToolboxPane = showToolboxPane,
                            diagramFontSpec = diagramFontSpec,
                            diagramTheme = diagramTheme,
                            canTransformToPhysicalErd = canTransformToPhysicalErd,
                            onNavigateSqlClick = onNavigateSqlClick,
                            onFindInDiagramsClick = onFindInDiagramsClick,
                            onAddPackageClick = onAddPackageClick,
                            onOpenDiagramLauncher = onOpenDiagramLauncher,
                            onCreateDiagramOfType = onCreateDiagramOfType,
                            onAddPrimaryElementClick = onAddPrimaryElementClick,
                            onOpenSpecificationManager = onOpenSpecificationManager,
                            onToggleToolboxPane = onToggleToolboxPane,
                            onDiagramFontSpecChange = onDiagramFontSpecChange,
                            onSelectDiagramTheme = onSelectDiagramTheme,
                            onNavigateMatrixClick = onNavigateMatrixClick,
                            onTransformMdaClick = onTransformMdaClick,
                            onUndoClick = onUndoClick,
                            onRedoClick = onRedoClick,
                            onCopyClick = onCopyClick,
                            onPasteNewClick = onPasteNewClick,
                            onPasteLinkClick = onPasteLinkClick,
                            onDuplicateClick = onDuplicateClick,
                            onDeleteClick = onDeleteClick,
                        )

                        RibbonTab.Layout -> LayoutRibbonTabContent(
                            lang = lang,
                            availability = availability,
                            showMinimap = showMinimap,
                            diagramFontSpec = diagramFontSpec,
                            diagramTheme = diagramTheme,
                            activeStylePreset = activeStylePreset,
                            routingMode = routingMode,
                            colorPalette = colorPalette,
                            onUndoClick = onUndoClick,
                            onRedoClick = onRedoClick,
                            onSelectPointerClick = onSelectPointerClick,
                            onToggleMinimap = onToggleMinimap,
                            onDiagramFontSpecChange = onDiagramFontSpecChange,
                            onSelectDiagramTheme = onSelectDiagramTheme,
                            onApplyStylePreset = onApplyStylePreset,
                            onApplyFillColor = onApplyFillColor,
                            onApplyBorderColor = onApplyBorderColor,
                            onApplyFontColor = onApplyFontColor,
                            onApplyBorderWidth = onApplyBorderWidth,
                            onAlignAction = onAlignAction,
                            onSelectRoutingMode = onSelectRoutingMode,
                            onAutoLayoutClick = onAutoLayoutClick,
                        )

                        RibbonTab.Develop -> DevelopRibbonTabContent(
                            availability = availability,
                            canTransformToPhysicalErd = canTransformToPhysicalErd,
                            onOpenEngineeringSubTab = onOpenEngineeringSubTab,
                            onQuickGenerateCode = onQuickGenerateCode,
                            onTransformMdaClick = onTransformMdaClick,
                        )

                        RibbonTab.Publish -> PublishRibbonTabContent(
                            availability = availability,
                            onExportPngClick = onExportPngClick,
                            onExportSvgClick = onExportSvgClick,
                            onOpenEngineeringSubTab = onOpenEngineeringSubTab,
                        )

                        RibbonTab.Simulate -> SimulateRibbonTabContent(
                            availability = availability,
                            onOpenEngineeringSubTab = onOpenEngineeringSubTab,
                            onCreateDiagramOfType = onCreateDiagramOfType,
                        )

                        RibbonTab.Specialize -> SpecializeRibbonTabContent(
                            availability = availability,
                            onOpenEngineeringSubTab = onOpenEngineeringSubTab,
                        )

                        RibbonTab.Construct -> ConstructRibbonTabContent(
                            availability = availability,
                            onOpenSpecificationManager = onOpenSpecificationManager,
                            onCreateDiagramOfType = onCreateDiagramOfType,
                            onNavigateMatrixClick = onNavigateMatrixClick,
                        )

                        RibbonTab.Execute -> ExecuteRibbonTabContent(
                            availability = availability,
                            stressTestActive = stressTestActive,
                            onOpenEngineeringSubTab = onOpenEngineeringSubTab,
                            onNavigateSqlClick = onNavigateSqlClick,
                            onToggleStressClick = onToggleStressClick,
                        )

                        RibbonTab.Configure -> ConfigureRibbonTabContent(
                            lang = lang,
                            availability = availability,
                            diagramTheme = diagramTheme,
                            onSelectDiagramTheme = onSelectDiagramTheme,
                            onOpenSettingsClick = onOpenSettingsClick,
                            onSaveDirectArkClick = onSaveDirectArkClick,
                            onSaveArkClick = onSaveArkClick,
                            onCloseProjectClick = onCloseProjectClick,
                            onOpenEngineeringSubTab = onOpenEngineeringSubTab,
                            onResetZoomClick = onResetZoomClick,
                            onToggleLanguage = onToggleLanguage,
                        )
                    }
                }
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(1.dp)
                        .background(ArkivColors.PaneBorder),
                )
            }
        }
    }
}
