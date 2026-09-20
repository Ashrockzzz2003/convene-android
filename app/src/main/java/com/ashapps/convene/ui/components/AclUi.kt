package com.ashapps.convene.ui.components

import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import com.ashapps.convene.ui.theme.ConveneSpacing

/** Visual dim for ACL-unavailable controls (still visible, not interactive). */
fun Modifier.aclDimmed(available: Boolean, dimAlpha: Float = 0.42f): Modifier =
    if (available) this else this.alpha(dimAlpha)

@Composable
fun AclLockedHint(
    message: String = "Not available for your role",
    modifier: Modifier = Modifier,
) {
    Text(
        text = message,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = modifier.padding(top = ConveneSpacing.xxs),
    )
}
