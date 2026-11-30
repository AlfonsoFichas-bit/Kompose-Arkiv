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
import androidx.compose.foundation.text.BasicTextField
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
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.komposearkiv.core.data.EaSqlQueryEngine
import com.example.komposearkiv.core.data.ModelRepository
import com.example.komposearkiv.core.data.SqlQueryResult
import com.example.komposearkiv.theme.ArkivColors

@Composable
fun SqlModelSearchPane(
    repo: ModelRepository,
    modelRevision: Int,
    modifier: Modifier = Modifier,
) {
    val presets = listOf(
        "All Classes" to "SELECT Object_ID, Name, Object_Type, Stereotype, Package_ID FROM t_object WHERE Object_Type = 'Class' ORDER BY Name;",
        "All Elements" to "SELECT Object_ID, Name, Object_Type, Stereotype, Status FROM t_object ORDER BY Object_ID;",
        "Connectors" to "SELECT Connector_ID, Connector_Type, Name, Start_Object_ID, End_Object_ID FROM t_connector;",
        "Diagrams" to "SELECT Diagram_ID, Name, Diagram_Type, Package_ID FROM t_diagram;",
        "Tagged Values" to "SELECT PropertyID, Object_ID, Property, Value FROM t_objectproperties;",
        "Packages" to "SELECT Package_ID, Name, Parent_ID, UMLVersion FROM t_package ORDER BY Parent_ID;",
    )

    var sqlText by remember { mutableStateOf(presets.first().second) }
    var result by remember(modelRevision) { mutableStateOf(EaSqlQueryEngine.execute(repo, sqlText)) }

    Surface(
        modifier = modifier.fillMaxSize(),
        shape = RoundedCornerShape(8.dp),
        color = ArkivColors.SurfaceWhite,
        border = BorderStroke(1.dp, ArkivColors.PaneBorder),
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    text = "SQL Model Search",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = ArkivColors.TextPrimary,
                )
                Spacer(Modifier.width(8.dp))
                presets.forEach { (label, query) ->
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(4.dp))
                            .background(ArkivColors.SurfaceSubtle)
                            .border(1.dp, ArkivColors.ControlBorder, RoundedCornerShape(4.dp))
                            .clickable {
                                sqlText = query
                                result = EaSqlQueryEngine.execute(repo, query)
                            }
                            .padding(horizontal = 8.dp, vertical = 4.dp),
                    ) {
                        Text(label, fontSize = 11.sp, color = ArkivColors.TextSecondary)
                    }
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(52.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(Color(0xFFF8FAFC))
                        .border(1.dp, ArkivColors.ControlBorder, RoundedCornerShape(6.dp))
                        .padding(10.dp),
                ) {
                    BasicTextField(
                        value = sqlText,
                        onValueChange = { sqlText = it },
                        textStyle = TextStyle(
                            fontFamily = FontFamily.Monospace,
                            fontSize = 12.sp,
                            color = ArkivColors.TextPrimary,
                        ),
                        cursorBrush = SolidColor(ArkivColors.AccentBlue),
                        modifier = Modifier.fillMaxSize(),
                    )
                }

                Box(
                    modifier = Modifier
                        .height(36.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(ArkivColors.AccentBlue)
                        .clickable { result = EaSqlQueryEngine.execute(repo, sqlText) }
                        .padding(horizontal = 16.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text("Run SQL", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = Color.White)
                }
            }

            HorizontalDivider(color = ArkivColors.DividerHairline)

            if (result.error != null) {
                Text(
                    text = result.error!!,
                    fontSize = 12.sp,
                    color = Color(0xFFDC2626),
                    modifier = Modifier.padding(14.dp),
                )
            } else {
                SqlResultsTable(result = result, modifier = Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun SqlResultsTable(
    result: SqlQueryResult,
    modifier: Modifier = Modifier,
) {
    val hScroll = rememberScrollState()
    val vScroll = rememberScrollState()

    Column(modifier = modifier.fillMaxWidth()) {
        Text(
            text = "${result.rows.size} row(s)",
            fontSize = 11.sp,
            color = ArkivColors.TextMuted,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
        )
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(vScroll)
                .horizontalScroll(hScroll)
                .padding(horizontal = 14.dp, vertical = 4.dp),
        ) {
            // Header
            Row {
                result.columns.forEach { col ->
                    Box(
                        modifier = Modifier
                            .width(150.dp)
                            .height(30.dp)
                            .background(ArkivColors.SurfaceSubtle)
                            .border(0.5.dp, ArkivColors.PaneBorder)
                            .padding(horizontal = 8.dp),
                        contentAlignment = Alignment.CenterStart,
                    ) {
                        Text(col, fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold, color = ArkivColors.TextPrimary)
                    }
                }
            }
            // Rows
            result.rows.forEach { row ->
                Row {
                    row.forEach { cell ->
                        Box(
                            modifier = Modifier
                                .width(150.dp)
                                .height(28.dp)
                                .border(0.5.dp, ArkivColors.PaneBorder)
                                .padding(horizontal = 8.dp),
                            contentAlignment = Alignment.CenterStart,
                        ) {
                            Text(
                                text = cell,
                                fontSize = 11.5.sp,
                                color = ArkivColors.TextSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }
        }
    }
}
