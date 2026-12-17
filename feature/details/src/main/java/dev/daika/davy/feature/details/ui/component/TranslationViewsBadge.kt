package dev.daika.davy.feature.details.ui.component

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp
import dev.daika.davy.core.common.util.formatViews
import dev.daika.davy.core.ui.R

@Composable
internal fun TranslationViewsBadge(
    views: Long,
    contentColor: Color,
    textStyle: TextStyle,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Icon(
            imageVector = Icons.Outlined.Visibility,
            contentDescription = stringResource(R.string.cd_views),
            modifier = Modifier.size(14.dp),
            tint = contentColor,
        )
        Text(
            text = formatViews(views),
            style = textStyle,
            color = contentColor,
        )
    }
}
