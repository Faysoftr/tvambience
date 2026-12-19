package com.faysoft.tvambience.ui.home

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.LocalCafe
import androidx.compose.material.icons.rounded.VolunteerActivism
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.tv.material3.Border
import androidx.tv.material3.Card
import androidx.tv.material3.CardDefaults
import androidx.tv.material3.ExperimentalTvMaterial3Api
import androidx.tv.material3.Glow
import androidx.tv.material3.Icon
import androidx.tv.material3.Text
import com.faysoft.tvambience.R
import com.faysoft.tvambience.billing.DonationStatus
import com.faysoft.tvambience.billing.DonationTier
import com.faysoft.tvambience.billing.DonationTierDisplay
import com.faysoft.tvambience.billing.DonationUiState
import com.faysoft.tvambience.ui.components.requestFocusSafely
import com.faysoft.tvambience.ui.components.themeNeonGlassSurface
import com.faysoft.tvambience.ui.theme.AmbienceColors
import com.faysoft.tvambience.ui.theme.contrastingOnAccent

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
fun HomeDonateModal(
    donationUiState: DonationUiState,
    accent: Color,
    onSelectTier: (DonationTier) -> Unit,
    modifier: Modifier = Modifier
) {
    val scrollState = rememberScrollState()
    val popularFocusRequester = remember { FocusRequester() }

    LaunchedEffect(Unit) {
        requestFocusSafely(popularFocusRequester)
    }

    Column(
        modifier = modifier
            .padding(18.dp)
            .width(736.dp)
            .heightIn(max = 496.dp)
            .themeNeonGlassSurface(
                accent = accent,
                cornerRadius = 24.dp,
                glowSpread = 16.dp,
                glowAlpha = 0.30f
            )
            .verticalScroll(scrollState)
            .padding(horizontal = 24.dp, vertical = 18.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Header
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.weight(1f)
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(accent.copy(alpha = 0.22f))
                        .border(1.dp, accent.copy(alpha = 0.55f), RoundedCornerShape(12.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.VolunteerActivism,
                        contentDescription = null,
                        tint = accent,
                        modifier = Modifier.size(21.dp)
                    )
                }
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.donate_modal_title),
                            color = AmbienceColors.OnSurface,
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (donationUiState.isSupporter) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                modifier = Modifier
                                    .clip(RoundedCornerShape(50))
                                    .background(accent.copy(alpha = 0.22f))
                                    .border(1.dp, accent.copy(alpha = 0.6f), RoundedCornerShape(50))
                                    .padding(horizontal = 8.dp, vertical = 2.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Favorite,
                                    contentDescription = null,
                                    tint = accent,
                                    modifier = Modifier.size(12.dp)
                                )
                                Text(
                                    text = stringResource(R.string.donate_supporter_badge),
                                    color = accent,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                    Text(
                        text = stringResource(R.string.donate_modal_subtitle),
                        color = AmbienceColors.SecondaryText,
                        fontSize = 12.sp,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Spacer(modifier = Modifier.width(12.dp))

            Text(
                text = stringResource(R.string.modal_back_close_hint),
                color = AmbienceColors.SecondaryText,
                fontSize = 11.sp,
                fontWeight = FontWeight.Medium,
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(AmbienceColors.GlassChip)
                    .border(1.dp, AmbienceColors.GlassBorderSubtle, RoundedCornerShape(8.dp))
                    .padding(horizontal = 10.dp, vertical = 5.dp)
            )
        }

        // Free-app appreciation & support notice
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(accent.copy(alpha = 0.14f))
                .border(1.dp, accent.copy(alpha = 0.45f), RoundedCornerShape(14.dp))
                .padding(horizontal = 14.dp, vertical = 10.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.Favorite,
                contentDescription = null,
                tint = accent,
                modifier = Modifier.size(18.dp)
            )
            Text(
                text = stringResource(R.string.donate_free_app_message),
                color = AmbienceColors.OnSurface,
                fontSize = 13.sp,
                lineHeight = 18.sp,
                fontWeight = FontWeight.Medium
            )
        }

        // 3 Equal-Width Donation Tier Cards
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            donationUiState.tiers.forEach { display ->
                val isInitialFocus = display.tier == DonationTier.WARM_SUPPORT
                DonationTierCard(
                    display = display,
                    accent = accent,
                    enabled = donationUiState.status != DonationStatus.PURCHASING,
                    isRecentlyThanked = donationUiState.status == DonationStatus.THANK_YOU &&
                        donationUiState.lastDonatedTier == display.tier,
                    modifier = Modifier
                        .weight(1f)
                        .then(
                            if (isInitialFocus) {
                                Modifier.focusRequester(popularFocusRequester)
                            } else {
                                Modifier
                            }
                        ),
                    onClick = { onSelectTier(display.tier) }
                )
            }
        }

        // Dynamic Billing Status / Thank-You Banner
        val statusText = statusBannerMessage(donationUiState.status)
        if (statusText != null) {
            val isPositive = donationUiState.status == DonationStatus.THANK_YOU ||
                donationUiState.status == DonationStatus.PENDING
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(
                        if (isPositive) accent.copy(alpha = 0.18f) else AmbienceColors.GlassChip
                    )
                    .border(
                        width = 1.dp,
                        color = if (isPositive) accent.copy(alpha = 0.65f) else AmbienceColors.GlassBorderSubtle,
                        shape = RoundedCornerShape(12.dp)
                    )
                    .padding(horizontal = 14.dp, vertical = 10.dp)
            ) {
                Icon(
                    imageVector = if (isPositive) Icons.Rounded.CheckCircle else Icons.Rounded.Info,
                    contentDescription = null,
                    tint = if (isPositive) accent else AmbienceColors.SecondaryText,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = statusText,
                    color = AmbienceColors.OnSurface,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium
                )
            }
        }

        // Trust / One-Time Purchase Note
        Text(
            text = stringResource(R.string.donate_footer_note),
            color = AmbienceColors.MutedText,
            fontSize = 11.sp
        )
    }
}

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
private fun DonationTierCard(
    display: DonationTierDisplay,
    accent: Color,
    enabled: Boolean,
    isRecentlyThanked: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    var isFocused by remember { mutableStateOf(false) }
    val tier = display.tier
    val shape = RoundedCornerShape(18.dp)
    val focusedInk = contrastingOnAccent(accent)

    val (icon, title, description) = when (tier) {
        DonationTier.COFFEE -> Triple(
            Icons.Rounded.LocalCafe,
            stringResource(R.string.donate_tier_small_title),
            stringResource(R.string.donate_tier_small_desc)
        )
        DonationTier.WARM_SUPPORT -> Triple(
            Icons.Rounded.Favorite,
            stringResource(R.string.donate_tier_medium_title),
            stringResource(R.string.donate_tier_medium_desc)
        )
        DonationTier.PATRON -> Triple(
            Icons.Rounded.AutoAwesome,
            stringResource(R.string.donate_tier_large_title),
            stringResource(R.string.donate_tier_large_desc)
        )
    }

    Card(
        onClick = { if (enabled) onClick() },
        modifier = modifier
            .height(194.dp)
            .onFocusChanged { isFocused = it.isFocused },
        shape = CardDefaults.shape(shape = shape),
        scale = CardDefaults.scale(focusedScale = 1.05f),
        glow = CardDefaults.glow(
            focusedGlow = Glow(
                elevationColor = accent.copy(alpha = 0.45f),
                elevation = 16.dp
            )
        ),
        border = CardDefaults.border(
            border = Border(
                border = BorderStroke(
                    width = if (tier.isPopular) 1.5.dp else 1.dp,
                    color = if (tier.isPopular) accent.copy(alpha = 0.65f) else AmbienceColors.GlassBorderSubtle
                ),
                shape = shape
            ),
            focusedBorder = Border(
                border = BorderStroke(2.5.dp, accent),
                shape = shape
            )
        ),
        colors = CardDefaults.colors(
            containerColor = if (tier.isPopular) {
                AmbienceColors.SurfaceElevated
            } else {
                AmbienceColors.Surface
            },
            focusedContainerColor = AmbienceColors.SurfaceVariant
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(if (isFocused) accent else accent.copy(alpha = 0.18f))
                        .border(1.dp, accent.copy(alpha = 0.55f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = if (isFocused) focusedInk else accent,
                        modifier = Modifier.size(20.dp)
                    )
                }

                if (tier.isPopular) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(accent)
                            .padding(horizontal = 9.dp, vertical = 3.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.donate_popular_badge),
                            color = focusedInk,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                } else if (isRecentlyThanked) {
                    Icon(
                        imageVector = Icons.Rounded.CheckCircle,
                        contentDescription = null,
                        tint = accent,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = title,
                    color = AmbienceColors.OnSurface,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = description,
                    color = AmbienceColors.SecondaryText,
                    fontSize = 12.sp,
                    lineHeight = 16.sp,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = display.formattedPrice,
                    color = if (isFocused || tier.isPopular) accent else AmbienceColors.OnSurface,
                    fontSize = 22.sp,
                    fontWeight = FontWeight.ExtraBold
                )
            }
        }
    }
}

@Composable
private fun statusBannerMessage(status: DonationStatus): String? = when (status) {
    DonationStatus.CONNECTING,
    DonationStatus.PURCHASING -> stringResource(R.string.donate_status_connecting)
    DonationStatus.THANK_YOU -> stringResource(R.string.donate_status_thank_you)
    DonationStatus.PENDING -> stringResource(R.string.donate_status_pending)
    DonationStatus.CANCELLED -> stringResource(R.string.donate_status_cancelled)
    DonationStatus.STORE_UNAVAILABLE -> stringResource(R.string.donate_status_unavailable)
    DonationStatus.ERROR -> stringResource(R.string.donate_status_error)
    DonationStatus.IDLE,
    DonationStatus.READY -> null
}
