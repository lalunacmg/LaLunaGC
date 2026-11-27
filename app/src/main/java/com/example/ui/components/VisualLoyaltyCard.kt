package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.animateIntAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AddCircle
import androidx.compose.material.icons.filled.CardGiftcard
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.LocalCafe
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.MenuCatalog
import com.example.data.UserProfile
import com.example.ui.theme.LunaBorder
import com.example.ui.theme.LunaCard
import com.example.ui.theme.LunaCardElevated
import com.example.ui.theme.LunaEmberEnd
import com.example.ui.theme.LunaEmberMid
import com.example.ui.theme.LunaEmberStart
import com.example.ui.theme.LunaEmerald
import com.example.ui.theme.LunaGold
import com.example.ui.theme.LunaGoldLight
import com.example.ui.theme.LunaGreen
import com.example.ui.theme.LunaMessenger
import com.example.ui.theme.LunaOrange
import com.example.ui.theme.LunaOrangeDeep
import com.example.ui.theme.LunaOrangeLight
import com.example.ui.theme.LunaSurfaceDark
import com.example.ui.theme.LunaTextMuted
import com.example.ui.theme.LunaTextPrimary
import com.example.ui.theme.LunaTextSecondary

@Composable
fun LaLunaVisualLoyaltyCard(
    profile: UserProfile?,
    isCloudSynced: Boolean,
    isUpdatingPoints: Boolean = false,
    compactDashboard: Boolean = false,
    onCardClick: (() -> Unit)? = null,
    onCollectStamp: (() -> Unit)? = null,
    onRedeemFreeDrink: (() -> Unit)? = null,
    onEditDetails: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val goal = MenuCatalog.POINTS_FOR_FREE_DRINK
    val points = (profile?.loyaltyPoints ?: 0L).toInt().coerceAtLeast(0)
    val totalEarned = (profile?.totalPointsEarned ?: 0L).toInt().coerceAtLeast(0)
    val redeemedCount = (profile?.freeDrinksRedeemed ?: 0L).toInt().coerceAtLeast(0)
    val filledStamps = points.coerceAtMost(goal)
    val remaining = (goal - points).coerceAtLeast(0)
    val unlocked = points >= goal
    val hasStampeeLinked = profile != null && profile.loyaltyActive && profile.loyaltyMemberId.isNotBlank()
    val memberName = profile?.loyaltyName?.ifBlank { profile.name }?.ifBlank { "LaLuna Guest" } ?: "LaLuna Guest"
    val memberId = profile?.loyaltyMemberId?.ifBlank { "NOT LINKED" } ?: "NOT LINKED"
    val tierLabel = profile?.loyaltyTierLabel ?: "EMBER MEMBER"

    val animatedPoints by animateIntAsState(
        targetValue = points,
        animationSpec = tween(durationMillis = 450, easing = FastOutSlowInEasing),
        label = "loyalty_points_count"
    )
    val animatedProgress by animateFloatAsState(
        targetValue = (points.toFloat() / goal.toFloat()).coerceIn(0f, 1f),
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessLow
        ),
        label = "loyalty_progress_bar"
    )

    val infiniteTransition = rememberInfiniteTransition(label = "loyalty_glow")
    val glowPulse by infiniteTransition.animateFloat(
        initialValue = 0.22f,
        targetValue = 0.44f,
        animationSpec = infiniteRepeatable(
            animation = tween(2200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "glowPulse"
    )

    val borderBrush = Brush.linearGradient(
        colors = if (unlocked) {
            listOf(LunaEmerald, LunaGold, LunaOrangeLight, LunaEmerald)
        } else {
            listOf(LunaGold.copy(alpha = 0.72f), LunaOrange.copy(alpha = 0.55f), LunaBorder, LunaGreen.copy(alpha = 0.5f))
        }
    )

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .then(
                if (onCardClick != null) Modifier.clickable(onClick = onCardClick) else Modifier
            )
            .testTag(if (compactDashboard) "dashboard_visual_loyalty_card" else "full_visual_loyalty_card"),
        shape = RoundedCornerShape(24.dp),
        color = Color.Transparent,
        border = BorderStroke(if (unlocked) 1.6.dp else 1.2.dp, borderBrush),
        shadowElevation = 10.dp
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.linearGradient(
                        colors = listOf(
                            Color(0xFF281408),
                            LunaEmberMid,
                            Color(0xFF141816),
                            LunaEmberEnd
                        ),
                        start = Offset(0f, 0f),
                        end = Offset(900f, 700f)
                    )
                )
                .drawBehind {
                    // Ambient warm ember glow top-right
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                (if (unlocked) LunaEmerald else LunaGold).copy(alpha = glowPulse),
                                Color.Transparent
                            ),
                            center = Offset(size.width * 0.92f, size.height * 0.08f),
                            radius = size.width * 0.58f
                        ),
                        radius = size.width * 0.58f,
                        center = Offset(size.width * 0.92f, size.height * 0.08f)
                    )
                    // Ambient green highlight bottom-left
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                LunaGreen.copy(alpha = glowPulse * 0.55f),
                                Color.Transparent
                            ),
                            center = Offset(size.width * 0.06f, size.height * 0.95f),
                            radius = size.width * 0.48f
                        ),
                        radius = size.width * 0.48f,
                        center = Offset(size.width * 0.06f, size.height * 0.95f)
                    )
                    // Subtle metallic concentric arc watermark
                    drawCircle(
                        color = LunaGold.copy(alpha = 0.07f),
                        radius = size.height * 0.58f,
                        center = Offset(size.width * 0.96f, size.height * 0.35f),
                        style = Stroke(width = 2.dp.toPx())
                    )
                }
                .padding(if (compactDashboard) 16.dp else 20.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(if (compactDashboard) 12.dp else 16.dp)) {
                // Top Brand & Tier / Sync Row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.laluna_logo_horizontal),
                            contentDescription = stringResource(R.string.cd_brand_logo),
                            contentScale = ContentScale.Fit,
                            modifier = Modifier.height(if (compactDashboard) 22.dp else 28.dp)
                        )
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        // Tier Badge
                        Surface(
                            shape = CircleShape,
                            color = LunaGold.copy(alpha = 0.16f),
                            border = BorderStroke(1.dp, LunaGold.copy(alpha = 0.45f))
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.WorkspacePremium,
                                    contentDescription = null,
                                    tint = LunaGoldLight,
                                    modifier = Modifier.size(12.dp)
                                )
                                Text(
                                    text = tierLabel,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = LunaGoldLight
                                )
                            }
                        }

                        // Sync / Active Pill
                        Surface(
                            shape = CircleShape,
                            color = if (isCloudSynced) LunaGreen.copy(alpha = 0.22f) else LunaCardElevated,
                            border = BorderStroke(
                                1.dp,
                                if (isCloudSynced) LunaEmerald.copy(alpha = 0.55f) else LunaBorder
                            )
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                if (isCloudSynced) {
                                    Icon(
                                        imageVector = Icons.Filled.CloudDone,
                                        contentDescription = null,
                                        tint = LunaEmerald,
                                        modifier = Modifier.size(11.dp)
                                    )
                                }
                                Text(
                                    text = if (isCloudSynced) "SYNCED" else "LOCAL",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = if (isCloudSynced) LunaEmerald else LunaTextSecondary
                                )
                            }
                        }
                    }
                }

                // Hero Progress Metric Row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Bottom
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = if (unlocked) "REWARD READY TO CLAIM" else "FREE DRINK PROGRESS",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.ExtraBold,
                            color = if (unlocked) LunaEmerald else LunaOrangeLight,
                            letterSpacing = 1.2.sp
                        )
                        Text(
                            text = buildAnnotatedString {
                                if (unlocked) {
                                    withStyle(SpanStyle(color = LunaEmerald, fontWeight = FontWeight.ExtraBold)) {
                                        append("FREE DRINK UNLOCKED!")
                                    }
                                    append(" Tap ")
                                    withStyle(SpanStyle(color = Color.White, fontWeight = FontWeight.ExtraBold)) {
                                        append("CLAIM")
                                    }
                                    append(" to enjoy.")
                                } else if (points == 0) {
                                    append("Collect ")
                                    withStyle(SpanStyle(color = LunaGoldLight, fontWeight = FontWeight.ExtraBold)) {
                                        append("$goal POINTS")
                                    }
                                    append(" to unlock a ")
                                    withStyle(SpanStyle(color = Color.White, fontWeight = FontWeight.ExtraBold)) {
                                        append("FREE DRINK")
                                    }
                                    append("!")
                                } else {
                                    append("Only ")
                                    withStyle(SpanStyle(color = LunaGoldLight, fontWeight = FontWeight.ExtraBold)) {
                                        append("$remaining MORE ${if (remaining == 1) "POINT" else "POINTS"}")
                                    }
                                    append(" until your ")
                                    withStyle(SpanStyle(color = Color.White, fontWeight = FontWeight.ExtraBold)) {
                                        append("FREE DRINK")
                                    }
                                    append("!")
                                }
                            },
                            style = if (compactDashboard) MaterialTheme.typography.bodyMedium else MaterialTheme.typography.bodyLarge,
                            color = LunaTextSecondary
                        )
                    }

                    Spacer(modifier = Modifier.width(12.dp))

                    // Big Animated Points Counter
                    Row(verticalAlignment = Alignment.Bottom) {
                        Text(
                            text = "$animatedPoints",
                            fontSize = if (compactDashboard) 32.sp else 40.sp,
                            lineHeight = if (compactDashboard) 34.sp else 42.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = if (unlocked) LunaEmerald else Color.White,
                            modifier = Modifier.testTag("loyalty_points_readout")
                        )
                        Text(
                            text = "/$goal",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = LunaTextSecondary,
                            modifier = Modifier.padding(bottom = 5.dp, start = 2.dp)
                        )
                    }
                }

                // 10-Stamp Visual Cup Grid (2 rows x 5 stamps on Full Card, 1 compact row of 10 or 2x5)
                if (compactDashboard) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        for (slot in 1..goal) {
                            val isFilled = slot <= filledStamps
                            val isGoalSlot = slot == goal
                            CompactStampDot(
                                isFilled = isFilled,
                                isGoalSlot = isGoalSlot,
                                isNext = slot == filledStamps + 1,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        for (rowIndex in 0..1) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                for (colIndex in 1..5) {
                                    val slot = rowIndex * 5 + colIndex
                                    val isFilled = slot <= filledStamps
                                    val isGoalSlot = slot == goal
                                    val isNext = slot == filledStamps + 1
                                    LoyaltyStampSlot(
                                        slotNumber = slot,
                                        isFilled = isFilled,
                                        isGoalSlot = isGoalSlot,
                                        isNext = isNext,
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                        }
                    }
                }

                // Glowing Linear Progress Bar
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(if (compactDashboard) 8.dp else 10.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.08f))
                            .border(0.5.dp, Color.White.copy(alpha = 0.12f), CircleShape)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(animatedProgress.coerceAtLeast(if (points > 0) 0.06f else 0f))
                                .height(if (compactDashboard) 8.dp else 10.dp)
                                .clip(CircleShape)
                                .background(
                                    Brush.horizontalGradient(
                                        colors = if (unlocked) {
                                            listOf(LunaGreen, LunaEmerald, LunaGoldLight)
                                        } else {
                                            listOf(LunaOrangeDeep, LunaOrange, LunaGold, LunaGoldLight)
                                        }
                                    )
                                )
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = buildAnnotatedString {
                                withStyle(SpanStyle(color = Color.White, fontWeight = FontWeight.Bold)) {
                                    append(memberName)
                                }
                                if (hasStampeeLinked) {
                                    append(" • ")
                                    withStyle(
                                        SpanStyle(
                                            color = LunaGoldLight,
                                            fontWeight = FontWeight.ExtraBold,
                                            fontFamily = FontFamily.Monospace
                                        )
                                    ) {
                                        append(memberId)
                                    }
                                }
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = LunaTextSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "${(animatedProgress * 100).toInt()}% TO FREE DRINK",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.ExtraBold,
                            color = if (unlocked) LunaEmerald else LunaGoldLight
                        )
                    }
                }

                // Footer Actions
                if (compactDashboard) {
                    HorizontalDivider(color = Color.White.copy(alpha = 0.08f))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = buildAnnotatedString {
                                append("Earn ")
                                withStyle(SpanStyle(color = LunaOrangeLight, fontWeight = FontWeight.ExtraBold)) {
                                    append("+1 PT")
                                }
                                append(" per drink ordered")
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = LunaTextSecondary
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = if (unlocked) "CLAIM NOW" else "OPEN CARD",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.ExtraBold,
                                color = if (unlocked) LunaEmerald else LunaOrangeLight
                            )
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                contentDescription = null,
                                tint = if (unlocked) LunaEmerald else LunaOrangeLight,
                                modifier = Modifier.size(14.dp)
                            )
                        }
                    }
                } else {
                    HorizontalDivider(color = Color.White.copy(alpha = 0.1f))

                    // Lifetime Stats Strip
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        LoyaltyStatPill(
                            label = "LIFETIME PTS",
                            value = "$totalEarned",
                            accent = LunaGoldLight,
                            modifier = Modifier.weight(1f)
                        )
                        LoyaltyStatPill(
                            label = "FREE DRINKS",
                            value = "$redeemedCount",
                            accent = LunaEmerald,
                            modifier = Modifier.weight(1f)
                        )
                        LoyaltyStatPill(
                            label = "STAMPEE ID",
                            value = if (hasStampeeLinked) memberId else "LINK",
                            accent = if (hasStampeeLinked) Color.White else LunaOrangeLight,
                            modifier = Modifier
                                .weight(1.15f)
                                .then(
                                    if (onEditDetails != null) {
                                        Modifier
                                            .clip(RoundedCornerShape(12.dp))
                                            .clickable(onClick = onEditDetails)
                                    } else {
                                        Modifier
                                    }
                                )
                        )
                    }

                    // Interactive Card Buttons (+1 Stamp / Claim Free Drink)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        if (onCollectStamp != null) {
                            OutlinedButton(
                                onClick = onCollectStamp,
                                enabled = !isUpdatingPoints,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("collect_stamp_button"),
                                shape = RoundedCornerShape(14.dp),
                                border = BorderStroke(1.2.dp, LunaOrangeLight.copy(alpha = 0.65f)),
                                colors = ButtonDefaults.outlinedButtonColors(
                                    containerColor = LunaOrange.copy(alpha = 0.14f),
                                    contentColor = Color.White
                                ),
                                contentPadding = PaddingValues(horizontal = 10.dp)
                            ) {
                                if (isUpdatingPoints) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(18.dp),
                                        color = LunaOrangeLight,
                                        strokeWidth = 2.dp
                                    )
                                } else {
                                    Icon(
                                        imageVector = Icons.Filled.AddCircle,
                                        contentDescription = null,
                                        tint = LunaOrangeLight,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = "+1 STAMP",
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                }
                            }
                        }

                        if (onRedeemFreeDrink != null) {
                            Button(
                                onClick = onRedeemFreeDrink,
                                enabled = unlocked && !isUpdatingPoints,
                                modifier = Modifier
                                    .weight(1.25f)
                                    .height(48.dp)
                                    .testTag("redeem_free_drink_button"),
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = LunaGreen,
                                    contentColor = Color.White,
                                    disabledContainerColor = Color.White.copy(alpha = 0.08f),
                                    disabledContentColor = LunaTextMuted
                                ),
                                contentPadding = PaddingValues(horizontal = 12.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.CardGiftcard,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = if (unlocked) "CLAIM FREE DRINK" else "NEED $remaining MORE",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.ExtraBold,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LoyaltyStampSlot(
    slotNumber: Int,
    isFilled: Boolean,
    isGoalSlot: Boolean,
    isNext: Boolean,
    modifier: Modifier = Modifier
) {
    val scale by animateFloatAsState(
        targetValue = if (isFilled) 1f else 0.96f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "stamp_scale_$slotNumber"
    )

    val borderColor by animateColorAsState(
        targetValue = when {
            isGoalSlot && isFilled -> LunaEmerald
            isFilled -> LunaGold
            isGoalSlot -> LunaGold.copy(alpha = 0.55f)
            isNext -> LunaOrangeLight.copy(alpha = 0.7f)
            else -> Color.White.copy(alpha = 0.14f)
        },
        label = "stamp_border_$slotNumber"
    )

    Column(
        modifier = modifier.scale(scale),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        Box(
            modifier = Modifier
                .size(46.dp)
                .clip(CircleShape)
                .background(
                    when {
                        isGoalSlot && isFilled -> Brush.linearGradient(listOf(LunaGreen, LunaEmerald))
                        isFilled -> Brush.linearGradient(listOf(LunaOrangeDeep, LunaOrange, LunaGold))
                        isGoalSlot -> Brush.linearGradient(
                            listOf(LunaGold.copy(alpha = 0.16f), LunaOrange.copy(alpha = 0.12f))
                        )
                        else -> Brush.linearGradient(
                            listOf(Color.White.copy(alpha = 0.05f), Color.White.copy(alpha = 0.03f))
                        )
                    }
                )
                .border(if (isFilled || isGoalSlot) 1.5.dp else 1.dp, borderColor, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            when {
                isGoalSlot -> {
                    Icon(
                        imageVector = Icons.Filled.CardGiftcard,
                        contentDescription = "Free Drink Reward Slot",
                        tint = if (isFilled) Color.White else LunaGoldLight,
                        modifier = Modifier.size(22.dp)
                    )
                }
                isFilled -> {
                    Icon(
                        imageVector = Icons.Filled.LocalCafe,
                        contentDescription = "Stamp $slotNumber Earned",
                        tint = Color.White,
                        modifier = Modifier.size(20.dp)
                    )
                }
                else -> {
                    Text(
                        text = "$slotNumber",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = if (isNext) LunaOrangeLight else LunaTextMuted
                    )
                }
            }
        }
        Text(
            text = if (isGoalSlot) "FREE" else if (isFilled) "✓" else "PT $slotNumber",
            style = MaterialTheme.typography.labelSmall,
            fontWeight = if (isGoalSlot || isFilled) FontWeight.ExtraBold else FontWeight.Medium,
            fontSize = 9.sp,
            color = when {
                isGoalSlot && isFilled -> LunaEmerald
                isGoalSlot -> LunaGoldLight
                isFilled -> LunaOrangeLight
                else -> LunaTextMuted
            }
        )
    }
}

@Composable
private fun CompactStampDot(
    isFilled: Boolean,
    isGoalSlot: Boolean,
    isNext: Boolean,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .height(26.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(
                when {
                    isGoalSlot && isFilled -> LunaEmerald
                    isFilled -> LunaOrange
                    isGoalSlot -> LunaGold.copy(alpha = 0.16f)
                    isNext -> LunaOrange.copy(alpha = 0.14f)
                    else -> Color.White.copy(alpha = 0.06f)
                }
            )
            .border(
                1.dp,
                when {
                    isGoalSlot && isFilled -> LunaEmerald
                    isFilled -> LunaGold.copy(alpha = 0.7f)
                    isGoalSlot -> LunaGold.copy(alpha = 0.55f)
                    isNext -> LunaOrangeLight.copy(alpha = 0.55f)
                    else -> Color.White.copy(alpha = 0.1f)
                },
                RoundedCornerShape(8.dp)
            ),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = when {
                isGoalSlot -> Icons.Filled.CardGiftcard
                isFilled -> Icons.Filled.LocalCafe
                else -> Icons.Filled.Star
            },
            contentDescription = null,
            tint = when {
                isFilled -> Color.White
                isGoalSlot -> LunaGoldLight
                isNext -> LunaOrangeLight.copy(alpha = 0.8f)
                else -> LunaTextMuted.copy(alpha = 0.4f)
            },
            modifier = Modifier.size(if (isGoalSlot || isFilled) 14.dp else 10.dp)
        )
    }
}

@Composable
private fun LoyaltyStatPill(
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        color = Color.Black.copy(alpha = 0.34f),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.08f))
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                fontSize = 9.sp,
                fontWeight = FontWeight.Bold,
                color = LunaTextSecondary,
                maxLines = 1
            )
            Text(
                text = value,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.ExtraBold,
                color = accent,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun FreeDrinkVoucherDialog(
    voucherCode: String,
    memberId: String?,
    onCopyCode: () -> Unit,
    onClaimOnMessenger: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = LunaCard,
        titleContentColor = Color.White,
        textContentColor = LunaTextPrimary,
        shape = RoundedCornerShape(24.dp),
        icon = {
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .clip(CircleShape)
                    .background(LunaGreen.copy(alpha = 0.2f))
                    .border(1.5.dp, LunaEmerald, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Filled.CheckCircle,
                    contentDescription = null,
                    tint = LunaEmerald,
                    modifier = Modifier.size(30.dp)
                )
            }
        },
        title = {
            Text(
                text = "FREE DRINK VOUCHER!",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.ExtraBold,
                color = Color.White,
                textAlign = TextAlign.Center
            )
        },
        text = {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = buildAnnotatedString {
                        append("Congrats! You redeemed ")
                        withStyle(SpanStyle(color = LunaGoldLight, fontWeight = FontWeight.ExtraBold)) {
                            append("10 POINTS")
                        }
                        append(" for ")
                        withStyle(SpanStyle(color = LunaEmerald, fontWeight = FontWeight.ExtraBold)) {
                            append("1 FREE SIGNATURE DRINK")
                        }
                        append(". Show this voucher at the bar or send it on Messenger!")
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = LunaTextSecondary,
                    textAlign = TextAlign.Center
                )

                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = LunaSurfaceDark,
                    border = BorderStroke(1.5.dp, LunaEmerald.copy(alpha = 0.65f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(vertical = 14.dp, horizontal = 16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = "VOUCHER CODE",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.ExtraBold,
                            color = LunaEmerald
                        )
                        Text(
                            text = voucherCode,
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.ExtraBold,
                            fontFamily = FontFamily.Monospace,
                            color = Color.White,
                            modifier = Modifier.testTag("redeemed_voucher_code")
                        )
                        if (!memberId.isNullOrBlank()) {
                            Text(
                                text = "Member ID: $memberId",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = LunaTextSecondary
                            )
                        }
                    }
                }

                Button(
                    onClick = onClaimOnMessenger,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("claim_voucher_messenger_button"),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = LunaMessenger,
                        contentColor = Color.White
                    )
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.Send,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "SEND VOUCHER ON MESSENGER",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = onCopyCode,
                modifier = Modifier.testTag("copy_voucher_code_button")
            ) {
                Icon(
                    imageVector = Icons.Filled.ContentCopy,
                    contentDescription = null,
                    tint = LunaOrangeLight,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text("COPY CODE", fontWeight = FontWeight.ExtraBold, color = LunaOrangeLight)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("DONE", fontWeight = FontWeight.Bold, color = LunaTextSecondary)
            }
        }
    )
}
