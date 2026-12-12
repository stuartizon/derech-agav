package com.derechagav.about

import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.sp
import com.derechagav.R
import com.derechagav.ui.theme.BrandFontFamily
import com.derechagav.ui.theme.InkMuted

/** What stays on the phone. */
@Composable
fun PrivacyCard(modifier: Modifier = Modifier) {
    AboutCard(title = stringResource(R.string.about_privacy), modifier = modifier) {
        Text(
            text = stringResource(R.string.about_privacy_body),
            fontFamily = BrandFontFamily,
            fontSize = 13.sp,
            lineHeight = 18.sp,
            color = InkMuted,
        )
    }
}
