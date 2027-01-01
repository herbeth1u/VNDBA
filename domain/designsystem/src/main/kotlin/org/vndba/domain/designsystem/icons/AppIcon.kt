package org.vndba.domain.designsystem.icons

import androidx.annotation.DrawableRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import org.vndba.domain.designsystem.R
import org.vndba.domain.designsystem.preview.PreviewSurface

/**
 * The closed set of icons of the app (lot L1). Each one is a Material Symbols vector (Apache-2.0) stored as a vector
 * drawable of this module. There is no icon library: a new icon is added here, with a decision of the owner.
 *
 * `Clear` and `Close` share one glyph and differ by meaning: `Clear` empties a text field, `Close` dismisses a surface.
 */
enum class AppIcon(
    @param:DrawableRes val resId: Int,
) {
    MyVnList(R.drawable.ds_ic_list),
    Search(R.drawable.ds_ic_search),
    Explore(R.drawable.ds_ic_explore),
    Settings(R.drawable.ds_ic_settings),
    Back(R.drawable.ds_ic_arrow_back),
    Clear(R.drawable.ds_ic_close),
    Close(R.drawable.ds_ic_close),
    Error(R.drawable.ds_ic_error),
    Offline(R.drawable.ds_ic_cloud_off),
    Info(R.drawable.ds_ic_info),
    Visibility(R.drawable.ds_ic_visibility),
    VisibilityOff(R.drawable.ds_ic_visibility_off),
    Filter(R.drawable.ds_ic_filter_list),
    Sort(R.drawable.ds_ic_sort),
    Minus(R.drawable.ds_ic_minus),
    Plus(R.drawable.ds_ic_plus),
    Download(R.drawable.ds_ic_download),
    Share(R.drawable.ds_ic_share),
    Tune(R.drawable.ds_ic_tune),
    ;

    @Composable
    fun painter(): Painter = painterResource(resId)
}

@PreviewLightDark
@Composable
private fun AppIconSetPreview() {
    PreviewSurface {
        FlowRow(
            modifier = Modifier.padding(16.dp),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            AppIcon.entries.forEach { Icon(painter = it.painter(), contentDescription = it.name) }
        }
    }
}
