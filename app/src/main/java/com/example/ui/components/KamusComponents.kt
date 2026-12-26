package com.example.ui.components

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.SubdirectoryArrowRight
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.EntrySummary
import com.example.data.model.InflectionRedirect
import com.example.data.model.SearchTier
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.theme.LocalKamusColors

@Composable
fun LanguageBadge(
    isEnglish: Boolean,
    modifier: Modifier = Modifier,
) {
    val kamusColors = LocalKamusColors.current
    val bg = if (isEnglish) kamusColors.enBadgeBg else kamusColors.idBadgeBg
    val fg = if (isEnglish) kamusColors.enBadgeFg else kamusColors.idBadgeFg
    Surface(
        modifier = modifier,
        color = bg,
        shape = RoundedCornerShape(6.dp),
    ) {
        Text(
            text = if (isEnglish) "EN" else "ID",
            color = fg,
            style = MaterialTheme.typography.labelSmall,
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
        )
    }
}

@Composable
fun PosTag(
    pos: String,
    modifier: Modifier = Modifier,
) {
    val strings = LocalAppStrings.current
    Text(
        text = strings.posLabel(pos),
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        style = MaterialTheme.typography.bodySmall.copy(fontStyle = FontStyle.Italic),
        modifier = modifier,
    )
}

@Composable
fun SubtleTagPill(
    text: String,
    modifier: Modifier = Modifier,
    isAccent: Boolean = false,
) {
    val bg = if (isAccent) {
        MaterialTheme.colorScheme.secondaryContainer
    } else {
        MaterialTheme.colorScheme.surfaceContainerHigh
    }
    val fg = if (isAccent) {
        MaterialTheme.colorScheme.onSecondaryContainer
    } else {
        MaterialTheme.colorScheme.onSurfaceVariant
    }
    Surface(
        modifier = modifier,
        color = bg,
        shape = RoundedCornerShape(6.dp),
    ) {
        Text(
            text = text,
            color = fg,
            style = MaterialTheme.typography.labelSmall,
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
        )
    }
}

@Composable
fun InflectionRedirectCard(
    redirect: InflectionRedirect,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val kamusColors = LocalKamusColors.current
    val strings = LocalAppStrings.current

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("redirect_card_${redirect.surface}")
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick),
        color = kamusColors.redirectBg,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, kamusColors.redirectBorder),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .defaultMinSize(minHeight = 64.dp)
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .background(kamusColors.redirectFg.copy(alpha = 0.14f), CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Rounded.SubdirectoryArrowRight,
                    contentDescription = null,
                    tint = kamusColors.redirectFg,
                    modifier = Modifier.size(20.dp),
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(
                        text = redirect.surface,
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = kamusColors.redirectFg,
                    )
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                        contentDescription = null,
                        tint = kamusColors.redirectFg,
                        modifier = Modifier.size(14.dp),
                    )
                    Surface(
                        color = kamusColors.redirectFg.copy(alpha = 0.14f),
                        shape = RoundedCornerShape(6.dp),
                    ) {
                        Text(
                            text = redirect.formTag,
                            style = MaterialTheme.typography.labelSmall,
                            color = kamusColors.redirectFg,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                        )
                    }
                    Text(
                        text = "${strings.searchRedirectPrefix} ${redirect.rootEntry.headword}",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = kamusColors.redirectFg,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = redirect.rootEntry.shortGloss,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.85f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            LanguageBadge(isEnglish = redirect.rootEntry.isEnglish)
        }
    }
}

@Composable
fun EntryResultRow(
    entry: EntrySummary,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    flat: Boolean = false,
    trailingContent: (@Composable () -> Unit)? = null,
) {
    val strings = LocalAppStrings.current
    val rowContent: @Composable () -> Unit = {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .defaultMinSize(minHeight = if (flat) 68.dp else 64.dp)
                .padding(
                    horizontal = if (flat) 4.dp else 16.dp,
                    vertical = if (flat) 14.dp else 12.dp,
                ),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = entry.headword,
                        style = if (flat) {
                            MaterialTheme.typography.titleLarge.copy(
                                fontSize = 20.sp,
                                lineHeight = 26.sp,
                                fontWeight = FontWeight.SemiBold,
                            )
                        } else {
                            MaterialTheme.typography.titleMedium
                        },
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    LanguageBadge(isEnglish = entry.isEnglish)
                    PosTag(pos = entry.pos)
                    if (entry.isHomograph) {
                        SubtleTagPill(text = strings.searchHomographTag, isAccent = true)
                    } else if (entry.tier == SearchTier.FTS_FALLBACK) {
                        SubtleTagPill(text = strings.searchFtsTag)
                    } else if (entry.tier == SearchTier.TYPO_SUGGESTION) {
                        SubtleTagPill(text = strings.searchTypoTag)
                    }
                }
                Spacer(modifier = Modifier.height(if (flat) 5.dp else 3.dp))
                Text(
                    text = entry.shortGloss,
                    style = if (flat) {
                        MaterialTheme.typography.bodyLarge.copy(
                            fontSize = 17.sp,
                            lineHeight = 23.sp,
                        )
                    } else {
                        MaterialTheme.typography.bodyMedium
                    },
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = if (flat) 2 else 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            if (trailingContent != null) {
                trailingContent()
            } else {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f),
                    modifier = Modifier.size(22.dp),
                )
            }
        }
    }

    if (flat) {
        Box(
            modifier = modifier
                .fillMaxWidth()
                .testTag("entry_row_${entry.id}")
                .clip(RoundedCornerShape(12.dp))
                .clickable(onClick = onClick),
        ) {
            rowContent()
        }
    } else {
        Surface(
            modifier = modifier
                .fillMaxWidth()
                .testTag("entry_row_${entry.id}")
                .clip(RoundedCornerShape(16.dp))
                .clickable(onClick = onClick),
            color = MaterialTheme.colorScheme.surface,
            shape = RoundedCornerShape(16.dp),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        ) {
            rowContent()
        }
    }
}

@Composable
fun AnimatedSwapDirectionButton(
    swapTick: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val strings = LocalAppStrings.current
    val rotation by animateFloatAsState(
        targetValue = swapTick * 180f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMediumLow,
        ),
        label = "swap_direction_rotation",
    )
    Surface(
        modifier = modifier,
        color = MaterialTheme.colorScheme.primaryContainer,
        shape = CircleShape,
    ) {
        IconButton(
            onClick = onClick,
            modifier = Modifier.testTag("swap_direction_button"),
        ) {
            Icon(
                imageVector = Icons.Rounded.SwapHoriz,
                contentDescription = strings.searchSwapDesc,
                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                modifier = Modifier
                    .size(22.dp)
                    .graphicsLayer { rotationZ = rotation },
            )
        }
    }
}

@Composable
fun EmptyStateBlock(
    icon: ImageVector,
    title: String,
    body: String,
    modifier: Modifier = Modifier,
    action: (@Composable () -> Unit)? = null,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 32.dp, vertical = 40.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Box(
            modifier = Modifier
                .size(64.dp)
                .background(MaterialTheme.colorScheme.primaryContainer, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(30.dp),
            )
        }
        Spacer(modifier = Modifier.height(16.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center,
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = body,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
        if (action != null) {
            Spacer(modifier = Modifier.height(16.dp))
            action()
        }
    }
}
