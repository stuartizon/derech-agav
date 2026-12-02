package com.derechagav.onboarding

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.derechagav.R
import com.derechagav.ui.theme.BougainvilleaDark
import com.derechagav.ui.theme.BougainvilleaMist
import com.derechagav.ui.theme.DerechAgavTheme
import com.derechagav.ui.theme.Ink
import com.derechagav.ui.theme.InkMuted
import com.derechagav.ui.theme.InkSubtle
import com.derechagav.ui.theme.Sand
import com.derechagav.ui.theme.Sea
import com.derechagav.ui.theme.SeaMist
import com.derechagav.ui.theme.SkyTop
import com.derechagav.ui.theme.SunshineDark
import com.derechagav.ui.theme.SunshineMist

@Composable
fun OnboardingScreen(onGetStarted: () -> Unit, modifier: Modifier = Modifier) {
    Column(modifier = modifier.fillMaxSize().background(Sand)) {
        // The beach illustration sits just above the text, both at the bottom. On a tall screen the sky above
        // it stretches to fill the space; on a short one everything scrolls.
        BoxWithConstraints(modifier = Modifier.weight(1f)) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .heightIn(min = maxHeight)
                    .background(SkyTop),
                verticalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(modifier = Modifier.statusBarsPadding().padding(start = 24.dp, end = 24.dp, top = 22.dp)) {
                    Text(
                        text = stringResource(R.string.app_name),
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = Ink,
                    )
                    Text(
                        text = stringResource(R.string.onboarding_tagline),
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Medium,
                        color = Ink,
                    )
                }

                Column(modifier = Modifier.background(Sand)) {
                    // Decorative: the name above says what the screen is. Its bottom edge fades into Sand.
                    Image(
                        painter = painterResource(R.drawable.onboarding_hero),
                        contentDescription = null,
                        contentScale = ContentScale.FillWidth,
                        modifier = Modifier.fillMaxWidth().testTag("onboarding illustration"),
                    )

                    Column(
                        modifier = Modifier.padding(horizontal = 24.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp),
                    ) {
                        Text(
                            text = stringResource(R.string.onboarding_title),
                            style = MaterialTheme.typography.headlineMedium,
                            color = Ink,
                        )
                        Text(
                            text = stringResource(R.string.onboarding_body),
                            style = MaterialTheme.typography.bodyLarge,
                            color = InkMuted,
                        )
                    }

                    Column(
                        modifier = Modifier.padding(start = 24.dp, end = 24.dp, top = 28.dp, bottom = 16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        FeatureRow(R.drawable.ic_headphones, BougainvilleaDark, BougainvilleaMist, R.string.onboarding_feature_autoplay)
                        FeatureRow(R.drawable.ic_location, Sea, SeaMist, R.string.onboarding_feature_location)
                        FeatureRow(R.drawable.ic_download, SunshineDark, SunshineMist, R.string.onboarding_feature_offline)
                    }
                }
            }
        }

        Column(
            modifier = Modifier
                .navigationBarsPadding()
                .padding(start = 24.dp, end = 24.dp, bottom = 24.dp, top = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            // Material's filled button, pink from the theme.
            Button(
                onClick = onGetStarted,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 56.dp),
            ) {
                Text(stringResource(R.string.onboarding_get_started))
            }
            Text(
                text = stringResource(R.string.onboarding_no_account),
                style = MaterialTheme.typography.bodySmall,
                color = InkSubtle,
                textAlign = TextAlign.Center,
            )
        }
    }
}

@Composable
private fun FeatureRow(
    @DrawableRes icon: Int,
    iconTint: Color,
    iconBackground: Color,
    @StringRes text: Int,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(CircleShape)
                .background(iconBackground),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                painter = painterResource(icon),
                contentDescription = null,
                tint = iconTint,
                modifier = Modifier.size(20.dp),
            )
        }
        Text(
            text = stringResource(text),
            style = MaterialTheme.typography.bodyMedium,
            color = Ink,
        )
    }
}

@Preview(showBackground = true, widthDp = 390, heightDp = 844)
@Composable
private fun OnboardingScreenPreview() {
    DerechAgavTheme { OnboardingScreen(onGetStarted = {}) }
}
