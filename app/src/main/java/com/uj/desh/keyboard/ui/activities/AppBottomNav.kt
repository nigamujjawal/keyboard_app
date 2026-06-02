package com.uj.desh.ui.activities

import android.content.Context
import android.content.Intent
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.uj.desh.R

// Tab index constants
const val NAV_TAB_HOME     = 0
const val NAV_TAB_THEMES   = 1
const val NAV_TAB_SETTINGS = 2

/**
 * Shared bottom navigation bar used by Home / Theme / Settings screens.
 *
 * Active tab → solid teal pill behind icon (white icon) + bold teal label.
 * Inactive tabs → grey icon + grey label (no pill).
 */
@Composable
fun AppBottomNav(
    selectedTab: Int,
    context: Context
) {
    // Teal accent matching the screenshot
    val teal = Color(0xFF5BB5A8)
    val grey = Color(0xFF9E9E9E)

    NavigationBar(
        containerColor = Color.White,
        tonalElevation = 0.dp
    ) {

        /* ── Home / Layouts ───────────────────────────────── */
        NavigationBarItem(
            selected = selectedTab == NAV_TAB_HOME,
            onClick = {
                if (selectedTab != NAV_TAB_HOME) {
                    context.startActivity(
                        Intent(context, HomeActivity::class.java)
                            .addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP)
                    )
                }
            },
            icon = {
                Icon(
                    imageVector=Icons.Outlined.Home,
                    contentDescription = "Home",
                    modifier = Modifier.size(24.dp)
                )
            },
            label = {
                Text(
                    text = "Home",
                    fontSize = 12.sp,
                    fontWeight = if (selectedTab == NAV_TAB_HOME) FontWeight.Bold else FontWeight.Normal
                )
            },
            colors = NavigationBarItemDefaults.colors(
                selectedIconColor   = Color.White,
                selectedTextColor   = teal,
                indicatorColor      = teal,
                unselectedIconColor = grey,
                unselectedTextColor = grey
            )
        )

        /* ── Themes ───────────────────────────────────────── */
        NavigationBarItem(
            selected = selectedTab == NAV_TAB_THEMES,
            onClick = {
                if (selectedTab != NAV_TAB_THEMES) {
                    context.startActivity(
                        Intent(context, ThemeActivity::class.java)
                            .addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP)
                    )
                }
            },
            icon = {
                Icon(
                    imageVector = Icons.Outlined.Palette,
                    contentDescription = "Themes",
                    modifier = Modifier.size(24.dp)
                )
            },
            label = {
                Text(
                    text = "Themes",
                    fontSize = 12.sp,
                    fontWeight = if (selectedTab == NAV_TAB_THEMES) FontWeight.Bold else FontWeight.Normal
                )
            },
            colors = NavigationBarItemDefaults.colors(
                selectedIconColor   = Color.White,
                selectedTextColor   = teal,
                indicatorColor      = teal,
                unselectedIconColor = grey,
                unselectedTextColor = grey
            )
        )

        /* ── Settings ─────────────────────────────────────── */
        NavigationBarItem(
            selected = selectedTab == NAV_TAB_SETTINGS,
            onClick = {
                if (selectedTab != NAV_TAB_SETTINGS) {
                    context.startActivity(
                        Intent(context, SettingsActivity::class.java)
                            .addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP)
                    )
                }
            },
            icon = {
                Icon(
                    imageVector = Icons.Outlined.Settings,
                    contentDescription = "Settings",
                    modifier = Modifier.size(24.dp)
                )
            },
            label = {
                Text(
                    text = "Settings",
                    fontSize = 12.sp,
                    fontWeight = if (selectedTab == NAV_TAB_SETTINGS) FontWeight.Bold else FontWeight.Normal
                )
            },
            colors = NavigationBarItemDefaults.colors(
                selectedIconColor   = Color.White,
                selectedTextColor   = teal,
                indicatorColor      = teal,
                unselectedIconColor = grey,
                unselectedTextColor = grey
            )
        )
    }
}
