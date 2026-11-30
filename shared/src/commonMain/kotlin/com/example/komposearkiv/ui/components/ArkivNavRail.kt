package com.example.komposearkiv.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.example.komposearkiv.model.NavRailDestination
import com.example.komposearkiv.theme.ArkivColors
import com.example.komposearkiv.ui.icons.NavRailVectorIcon

@Composable
fun ArkivNavRail(
    selectedDestination: NavRailDestination,
    onSelectDestination: (NavRailDestination) -> Unit,
    modifier: Modifier = Modifier,
) {
    val activeDestinations = listOf(
        NavRailDestination.Mail,      // Diagram Editor
        NavRailDestination.OrgChart,  // Relationship Matrix
        NavRailDestination.Feed,      // SQL Search
        NavRailDestination.ToDo,      // Scripting, Docs & Code
    )

    Column(
        modifier = modifier
            .width(46.dp)
            .fillMaxHeight()
            .background(ArkivColors.ShellBackground)
            .padding(top = 6.dp, bottom = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        activeDestinations.forEach { destination ->
            val selected = destination == selectedDestination
            Row(
                modifier = Modifier
                    .width(38.dp)
                    .height(34.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(if (selected) ArkivColors.SurfaceWhite else Color.Transparent)
                    .clickable { onSelectDestination(destination) },
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .width(3.dp)
                        .height(16.dp)
                        .background(
                            color = if (selected) ArkivColors.AccentBlue else Color.Transparent,
                            shape = RoundedCornerShape(2.dp),
                        ),
                )
                Box(
                    modifier = Modifier.weight(1f),
                    contentAlignment = Alignment.Center,
                ) {
                    NavRailVectorIcon(
                        destination = destination,
                        selected = selected,
                        modifier = Modifier.size(18.dp),
                    )
                }
                Spacer(Modifier.width(3.dp))
            }
        }
    }
}
