package com.example.ui.navigation

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Category
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material.icons.outlined.Category
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.MoreHoriz
import androidx.compose.material.icons.outlined.PlayCircle
import androidx.compose.ui.graphics.vector.ImageVector

enum class PrimaryTab(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
) {
    HOME("home", "Home", Icons.Filled.Home, Icons.Outlined.Home),
    FILES("files", "Files", Icons.Filled.Folder, Icons.Outlined.Folder),
    CATEGORIES("categories", "Categories", Icons.Filled.Category, Icons.Outlined.Category),
    PLAYER("player", "Player", Icons.Filled.PlayCircle, Icons.Outlined.PlayCircle),
    MORE("more", "More", Icons.Filled.MoreHoriz, Icons.Outlined.MoreHoriz)
}

object StudioRoutes {
    const val HOME = "home"
    const val FILES = "files"
    const val CATEGORIES = "categories"
    const val PLAYER = "player"
    const val MORE = "more"
    const val SEARCH = "search"
    const val FORMAT_MATRIX = "format_matrix"
    const val VIEWER_INSPECTOR = "viewer_inspector"
    const val CONVERTER = "converter"
    const val AI_ASSISTANT = "ai_assistant"
    const val WORKSPACES = "workspaces"
    const val JOBS = "jobs"
    const val SETTINGS = "settings"
    const val HELP_ABOUT = "help_about"
}
