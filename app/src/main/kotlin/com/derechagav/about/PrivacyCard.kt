package com.derechagav.about

import androidx.compose.foundation.layout.padding
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.derechagav.R
import com.derechagav.ui.theme.BrandFontFamily
import com.derechagav.ui.theme.InkMuted
import com.derechagav.ui.theme.SandTonal

/** What stays on the phone, and the app's source code, going to [onSourceCode]. */
@Composable
fun PrivacyCard(onSourceCode: () -> Unit, modifier: Modifier = Modifier) {
    AboutCard(title = stringResource(R.string.about_privacy), modifier = modifier) {
        Text(
            text = stringResource(R.string.about_privacy_body),
            fontFamily = BrandFontFamily,
            fontSize = 13.sp,
            lineHeight = 18.sp,
            color = InkMuted,
            modifier = Modifier.padding(bottom = 10.dp),
        )
        HorizontalDivider(color = SandTonal)
        AboutRow(stringResource(R.string.about_source_code), onClick = onSourceCode)
    }
}
