package com.example.ui.navigation

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material.icons.outlined.Build
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.MoreHoriz
import androidx.compose.material.icons.outlined.PlayCircle
import androidx.compose.ui.graphics.vector.ImageVector

enum class PrimaryTab(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
) {
    FILES("files", "Files", Icons.Filled.Folder, Icons.Outlined.Folder),
    PLAYER("player", "Player", Icons.Filled.PlayCircle, Icons.Outlined.PlayCircle),
    TOOLS("tools", "Tools", Icons.Filled.Build, Icons.Outlined.Build),
    MORE("more", "More", Icons.Filled.MoreHoriz, Icons.Outlined.MoreHoriz)
}

object StudioRoutes {
    const val FILES = "files"
    const val PLAYER = "player"
    const val TOOLS = "tools"
    const val MORE = "more"
    const val PHOTO_GALLERY = "photo_gallery"
    const val PDF_READER = "pdf_reader"
    const val CLEAN_READER = "clean_reader"
    const val STORAGE_ANALYZER = "storage_analyzer"
    const val CATEGORIES = "categories"
    const val SEARCH = "search"
    const val VIEWER_INSPECTOR = "viewer_inspector"
    const val CONVERTER = "converter"
    const val AI_ASSISTANT = "ai_assistant"
    const val WORKSPACES = "workspaces"
    const val JOBS = "jobs"
    const val SETTINGS = "settings"
    const val HELP_ABOUT = "help_about"
}
