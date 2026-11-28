package com.derechagav.onboarding

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.derechagav.R
import com.derechagav.ui.theme.Beach
import com.derechagav.ui.theme.Bougainvillea
import com.derechagav.ui.theme.BougainvilleaDark
import com.derechagav.ui.theme.BougainvilleaMist
import com.derechagav.ui.theme.DerechAgavTheme
import com.derechagav.ui.theme.Ink
import com.derechagav.ui.theme.InkMuted
import com.derechagav.ui.theme.InkSubtle
import com.derechagav.ui.theme.Sand
import com.derechagav.ui.theme.Sea
import com.derechagav.ui.theme.SeaDark
import com.derechagav.ui.theme.SeaLight
import com.derechagav.ui.theme.SeaMist
import com.derechagav.ui.theme.Sunshine
import com.derechagav.ui.theme.SunshineDark
import com.derechagav.ui.theme.SunshineMist

@Composable
fun OnboardingScreen(onGetStarted: () -> Unit, modifier: Modifier = Modifier) {
    Column(modifier = modifier.fillMaxSize().background(Sand)) {
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState()),
        ) {
            OnboardingHero()

            Column(
                modifier = Modifier.padding(start = 24.dp, end = 24.dp, top = 24.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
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
                modifier = Modifier.padding(start = 24.dp, end = 24.dp, top = 18.dp, bottom = 16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                FeatureRow(R.drawable.ic_headphones, BougainvilleaDark, BougainvilleaMist, R.string.onboarding_feature_autoplay)
                FeatureRow(R.drawable.ic_location, Sea, SeaMist, R.string.onboarding_feature_location)
                FeatureRow(R.drawable.ic_download, SunshineDark, SunshineMist, R.string.onboarding_feature_offline)
            }
        }

        Column(
            modifier = Modifier
                .navigationBarsPadding()
                .padding(start = 24.dp, end = 24.dp, bottom = 24.dp, top = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Button(
                onClick = onGetStarted,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 54.dp),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = Bougainvillea,
                    contentColor = Color.White,
                ),
            ) {
                Text(
                    text = stringResource(R.string.onboarding_get_started),
                    style = MaterialTheme.typography.labelLarge,
                )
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

/** An illustrated Bauhaus street scene: sea, sun, beach, white buildings and a street sign. Decorative. */
@Composable
private fun OnboardingHero() {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(320.dp)
            .background(SeaLight),
    ) {
        // Sun
        Box(
            Modifier
                .align(Alignment.TopEnd)
                .padding(top = 70.dp, end = 36.dp)
                .size(96.dp)
                .clip(CircleShape)
                .background(Sunshine),
        )
        // Beach
        Box(
            Modifier
                .align(Alignment.BottomStart)
                .fillMaxWidth()
                .height(110.dp)
                .background(Beach),
        )
        // Buildings
        Row(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(start = 34.dp, bottom = 96.dp),
            horizontalArrangement = Arrangement.spacedBy(20.dp),
            verticalAlignment = Alignment.Bottom,
        ) {
            Building(width = 110, height = 120) { BandedWindows() }
            Building(width = 78, height = 150, archTop = true) {
                Box(
                    Modifier
                        .align(Alignment.TopCenter)
                        .padding(top = 22.dp)
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(Bougainvillea),
                )
            }
            Building(width = 96, height = 90) {
                Box(
                    Modifier
                        .align(Alignment.TopCenter)
                        .padding(top = 24.dp)
                        .size(width = 72.dp, height = 24.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(SeaMist),
                )
            }
        }
        // Street sign
        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 30.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(Sea)
                .padding(horizontal = 14.dp, vertical = 8.dp),
        ) {
            Text(
                text = stringResource(R.string.onboarding_street_sign),
                color = Color.White,
                fontSize = 12.sp,
                fontWeight = FontWeight.ExtraBold,
            )
        }
        // Brand
        Row(
            modifier = Modifier
                .statusBarsPadding()
                .padding(start = 16.dp, top = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Image(
                painter = painterResource(R.drawable.ic_logo),
                contentDescription = null,
                modifier = Modifier.size(40.dp),
            )
            Column {
                Text(
                    text = stringResource(R.string.app_name),
                    style = MaterialTheme.typography.titleMedium,
                    color = SeaDark,
                )
                Text(
                    text = stringResource(R.string.brand_tagline),
                    style = MaterialTheme.typography.bodySmall,
                    color = SeaDark,
                )
            }
        }
    }
}

@Composable
private fun Building(
    width: Int,
    height: Int,
    archTop: Boolean = false,
    content: @Composable BoxScope.() -> Unit,
) {
    val shape = if (archTop) {
        RoundedCornerShape(topStart = (width / 2).dp, topEnd = (width / 2).dp)
    } else {
        RoundedCornerShape(topStart = 6.dp, topEnd = 6.dp)
    }
    Box(
        modifier = Modifier
            .size(width = width.dp, height = height.dp)
            .clip(shape)
            .background(Color.White),
        content = content,
    )
}

@Composable
private fun BoxScope.BandedWindows() {
    Column(
        modifier = Modifier
            .align(Alignment.Center)
            .padding(horizontal = 12.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        repeat(3) {
            Spacer(
                Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .background(Sea),
            )
        }
    }
}

@Preview(showBackground = true, widthDp = 390, heightDp = 844)
@Composable
private fun OnboardingScreenPreview() {
    DerechAgavTheme { OnboardingScreen(onGetStarted = {}) }
}
