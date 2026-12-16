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
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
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
        // The text sits at the bottom and the illustration fills the space above it. On a tall screen its sky
        // carries on upwards; on a shorter one the top of the sky is cut off, down to a minimum height, and
        // only below that does the screen scroll.
        BoxWithConstraints(modifier = Modifier.weight(1f)) {
            val density = LocalDensity.current
            var textHeight by remember { mutableStateOf(0.dp) }
            val minHeroHeight = WindowInsets.statusBars.asPaddingValues().calculateTopPadding() + 200.dp
            val heroHeight = maxOf(maxHeight - textHeight, minHeroHeight)

            Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(heroHeight)
                        .background(SkyTop),
                ) {
                    // Decorative: the name says what the screen is. Its bottom edge fades into Sand.
                    Image(
                        painter = painterResource(R.drawable.onboarding_hero),
                        contentDescription = null,
                        contentScale = ContentScale.FillWidth,
                        alignment = Alignment.BottomCenter,
                        modifier = Modifier.matchParentSize().testTag("onboarding illustration"),
                    )
                    Column(modifier = Modifier.statusBarsPadding().padding(start = 24.dp, end = 24.dp, top = 22.dp)) {
                        Text(
                            text = stringResource(R.string.app_name),
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.ExtraBold,
                            color = Ink,
                        )
                        Text(
                            text = stringResource(R.string.app_name_hebrew),
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Medium,
                            color = Ink,
                        )
                    }
                }

                Column(modifier = Modifier.onSizeChanged { textHeight = with(density) { it.height.toDp() } }) {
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
                        modifier = Modifier.padding(start = 24.dp, end = 24.dp, top = 20.dp, bottom = 16.dp),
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
                .padding(start = 24.dp, end = 24.dp, bottom = 24.dp, top = 8.dp),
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
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                listOf(R.string.onboarding_download, R.string.onboarding_no_account).forEach { line ->
                    Text(
                        text = stringResource(line),
                        style = MaterialTheme.typography.bodySmall,
                        color = InkSubtle,
                        textAlign = TextAlign.Center,
                    )
                }
            }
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
