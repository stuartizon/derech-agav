package com.derechagav.about

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.derechagav.R
import com.derechagav.ui.theme.BrandFontFamily
import com.derechagav.ui.theme.Ink
import com.derechagav.ui.theme.InkMuted

/**
 * Whether the stories, and their updates, may download on mobile data, with a switch. The whole
 * row toggles it, not only the switch, as in Android's own settings.
 */
@Composable
fun MobileDataRow(checked: Boolean, onCheckedChange: (Boolean) -> Unit, modifier: Modifier = Modifier) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .toggleable(value = checked, role = Role.Switch, onValueChange = onCheckedChange)
            .padding(vertical = 8.dp),
    ) {
        Column(Modifier.weight(1f)) {
            Text(
                text = stringResource(R.string.about_mobile_data),
                fontFamily = BrandFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 15.sp,
                color = Ink,
            )
            Text(
                text = stringResource(R.string.about_mobile_data_body),
                fontFamily = BrandFontFamily,
                fontSize = 13.sp,
                lineHeight = 18.sp,
                color = InkMuted,
                modifier = Modifier.padding(top = 2.dp),
            )
        }
        // The row takes the touches, so the switch only shows the setting.
        Switch(checked = checked, onCheckedChange = null)
    }
}
