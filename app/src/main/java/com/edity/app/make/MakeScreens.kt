package com.edity.app.make

import androidx.compose.runtime.Composable
import com.edity.app.make.home.HomeScreen
import com.edity.app.nav.MakeRoute

/** group B: which screen draws which route */
@Composable
fun MakeScreens(route: MakeRoute) = when (route) {
    MakeRoute.Home -> HomeScreen()
    MakeRoute.Tools -> ToolsScreen()
    is MakeRoute.Studio -> StudioScreen(route)
    MakeRoute.StudioCut -> StudioCutScreen()
    MakeRoute.MyStyles -> MyStylesScreen()
    is MakeRoute.StylePack -> StylePackScreen(route)
    is MakeRoute.StyleShare -> StyleShareScreen(route)
    MakeRoute.Images -> ImagesScreen()
    is MakeRoute.Templates -> TemplatesScreen(route)
    is MakeRoute.TemplateDetail -> TemplateDetailScreen(route)
    MakeRoute.TemplateNew -> TemplateNewScreen()
    is MakeRoute.Openings -> OpeningsScreen(route)
    is MakeRoute.Lemon8 -> Lemon8Screen(route)
}
