package com.example.ui.components

import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.RadioButtonChecked
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.rounded.ChatBubble
import androidx.compose.material.icons.rounded.RadioButtonChecked
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.theme.JarvisThemeTokens

enum class JarvisDestination(
    val route: String,
    @param:StringRes val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
) {
    CORE(
        route = "core",
        labelRes = R.string.nav_core,
        selectedIcon = Icons.Rounded.RadioButtonChecked,
        unselectedIcon = Icons.Outlined.RadioButtonChecked,
        testTag = "nav_tab_core"
    ),
    COMMS(
        route = "comms",
        labelRes = R.string.nav_comms,
        selectedIcon = Icons.Rounded.ChatBubble,
        unselectedIcon = Icons.Outlined.ChatBubbleOutline,
        testTag = "nav_tab_comms"
    ),
    SETTINGS(
        route = "settings",
        labelRes = R.string.nav_settings,
        selectedIcon = Icons.Rounded.Settings,
        unselectedIcon = Icons.Outlined.Settings,
        testTag = "nav_tab_settings"
    )
}

@Composable
fun JarvisBottomBar(
    currentRoute: String?,
    onNavigate: (JarvisDestination) -> Unit,
    modifier: Modifier = Modifier
) {
    val ext = JarvisThemeTokens.colors
    NavigationBar(
        modifier = modifier.drawBehind {
            drawLine(
                color = ext.borderActive.copy(alpha = 0.28f),
                start = Offset(0f, 0f),
                end = Offset(size.width, 0f),
                strokeWidth = 0.9.dp.toPx()
            )
        },
        containerColor = ext.voidBackground.copy(alpha = 0.94f),
        contentColor = ext.cyanGlow,
        tonalElevation = 0.dp
    ) {
        JarvisDestination.entries.forEach { dest ->
            val selected = currentRoute == dest.route
            NavigationBarItem(
                selected = selected,
                onClick = { onNavigate(dest) },
                modifier = Modifier.testTag(dest.testTag),
                icon = {
                    Icon(
                        imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                        contentDescription = stringResource(dest.labelRes),
                        modifier = Modifier.size(23.dp)
                    )
                },
                label = {
                    Text(
                        text = stringResource(dest.labelRes),
                        style = MaterialTheme.typography.labelMedium,
                        maxLines = 1
                    )
                },
                colors = NavigationBarItemDefaults.colors(
                    selectedIconColor = ext.cyanGlow,
                    selectedTextColor = ext.cyanGlow,
                    indicatorColor = ext.cyanGlow.copy(alpha = 0.14f),
                    unselectedIconColor = ext.textMuted,
                    unselectedTextColor = ext.textMuted
                )
            )
        }
    }
}

@Composable
fun JarvisNavRail(
    currentRoute: String?,
    onNavigate: (JarvisDestination) -> Unit,
    modifier: Modifier = Modifier
) {
    val ext = JarvisThemeTokens.colors
    NavigationRail(
        modifier = modifier
            .background(ext.voidBackground.copy(alpha = 0.95f))
            .border(0.75.dp, ext.borderSubtle.copy(alpha = 0.45f)),
        containerColor = Color.Transparent,
        contentColor = ext.cyanGlow
    ) {
        Spacer(modifier = Modifier.height(16.dp))
        JarvisDestination.entries.forEach { dest ->
            val selected = currentRoute == dest.route
            NavigationRailItem(
                selected = selected,
                onClick = { onNavigate(dest) },
                modifier = Modifier.testTag(dest.testTag),
                icon = {
                    Icon(
                        imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                        contentDescription = stringResource(dest.labelRes),
                        modifier = Modifier.size(24.dp)
                    )
                },
                label = {
                    Text(
                        text = stringResource(dest.labelRes),
                        style = MaterialTheme.typography.labelMedium,
                        maxLines = 1
                    )
                },
                colors = NavigationRailItemDefaults.colors(
                    selectedIconColor = ext.cyanGlow,
                    selectedTextColor = ext.cyanGlow,
                    indicatorColor = ext.cyanGlow.copy(alpha = 0.14f),
                    unselectedIconColor = ext.textMuted,
                    unselectedTextColor = ext.textMuted
                )
            )
            Spacer(modifier = Modifier.height(8.dp))
        }
    }
}
