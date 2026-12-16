package com.edity.app.design

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.edity.app.R
import com.edity.app.core.generated.Labels

/** the mark of TikTok, Instagram … by the key the API uses. Draws nothing for one it does not know. [named] when no word beside it says which */
@Composable
fun PlatformIcon(platform: String, modifier: Modifier = Modifier, size: Dp = 20.dp, named: Boolean = false) {
    val picture = when (platform) {
        "tiktok" -> R.drawable.platform_tiktok
        "instagram" -> R.drawable.platform_instagram
        "youtube" -> R.drawable.platform_youtube
        "facebook" -> R.drawable.platform_facebook
        "lemon8" -> R.drawable.platform_lemon8
        "shopee" -> R.drawable.platform_shopee
        "x" -> R.drawable.platform_x
        else -> return
    }
    Image(painterResource(picture), if (named) Labels.platforms[platform] else null, modifier.size(size).clip(Corner.tag))
}
