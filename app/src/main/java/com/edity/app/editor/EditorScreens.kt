package com.edity.app.editor

import androidx.compose.runtime.Composable
import com.edity.app.nav.EditorRoute

/** group C: which screen draws which route */
@Composable
fun EditorScreens(route: EditorRoute) = when (route) {
    EditorRoute.Projects -> ProjectsScreen()
    is EditorRoute.Editor -> EditorScreen(route)
    is EditorRoute.Export -> ExportScreen(route)
}
