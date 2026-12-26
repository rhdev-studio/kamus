package com.example.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.i18n.LocalAppStrings
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Gemini / AI Studio-inspired floating rounded bottom composer card with a
 * smooth diffused ambient blue glow blooming softly behind and beneath it
 * (not just a sharp animated outline).
 */
@Composable
fun GeminiBottomSearchBar(
    query: String,
    isSearching: Boolean,
    showTranslateButton: Boolean,
    isTranslating: Boolean,
    onQueryChange: (String) -> Unit,
    onClear: () -> Unit,
    onSubmit: () -> Unit,
    onTranslateClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val strings = LocalAppStrings.current
    val interactionSource = remember { MutableInteractionSource() }
    val isFocused by interactionSource.collectIsFocusedAsState()
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f

    // Smooth continuous phase driving softly drifting ambient radial glow orbs
    val infiniteTransition = rememberInfiniteTransition(label = "ambient_glow_motion")
    val phase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 7200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "glow_phase",
    )
    val breathe by infiniteTransition.animateFloat(
        initialValue = 0.88f,
        targetValue = 1.12f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 3600, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "glow_breathe",
    )

    // Smoothly intensify glow when focused, typing, searching, or translating
    val glowIntensity by animateFloatAsState(
        targetValue = when {
            isSearching || isTranslating -> 1.0f
            showTranslateButton -> 0.90f
            isFocused -> 0.86f
            query.isNotEmpty() -> 0.65f
            else -> 0.36f
        },
        animationSpec = tween(durationMillis = 520, easing = FastOutSlowInEasing),
        label = "glow_intensity",
    )

    val subtleBorderAlpha by animateFloatAsState(
        targetValue = when {
            isFocused -> 0.36f
            query.isNotEmpty() -> 0.24f
            else -> 0.14f
        },
        animationSpec = tween(320),
        label = "surface_border_alpha",
    )

    val cardColor by animateColorAsState(
        targetValue = if (isFocused) {
            if (isDark) Color(0xFF1F232C) else Color(0xFFFFFFFF)
        } else {
            if (isDark) Color(0xFF1B1F27) else Color(0xFFFFFFFF)
        },
        animationSpec = tween(260),
        label = "composer_card_bg",
    )

    val translateBg by animateColorAsState(
        targetValue = MaterialTheme.colorScheme.primary,
        animationSpec = tween(220),
        label = "translate_bg",
    )

    val translateTint by animateColorAsState(
        targetValue = MaterialTheme.colorScheme.onPrimary,
        animationSpec = tween(220),
        label = "translate_tint",
    )

    val cardTopRadius by animateDpAsState(
        targetValue = if (isFocused || query.isNotEmpty()) 28.dp else 26.dp,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "composer_radius",
    )

    val primary = MaterialTheme.colorScheme.primary
    val glowAzure = if (isDark) Color(0xFF3B82F6) else Color(0xFF60A5FA)
    val glowCyan = if (isDark) Color(0xFF22D3EE) else Color(0xFF38BDF8)
    val glowIndigo = if (isDark) Color(0xFF6366F1) else Color(0xFF818CF8)

    val baseAlpha = if (isDark) 0.42f else 0.28f

    Box(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .imePadding()
            .padding(horizontal = 14.dp, vertical = 10.dp),
    ) {
        // Multi-layered diffused ambient glow Canvas blooming smoothly behind the card
        Canvas(
            modifier = Modifier
                .matchParentSize()
                .padding(horizontal = 2.dp),
        ) {
            val w = size.width
            val h = size.height
            val eff = baseAlpha * glowIntensity

            // Orb 1: Deep cobalt drifting smoothly left <-> center-right
            val c1 = Offset(
                x = w * (0.28f + 0.18f * sin(phase)),
                y = h * (0.55f + 0.16f * cos(phase * 0.9f)),
            )
            val r1 = (w * 0.52f) * breathe
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        glowAzure.copy(alpha = eff * 1.0f),
                        glowAzure.copy(alpha = eff * 0.45f),
                        Color.Transparent,
                    ),
                    center = c1,
                    radius = r1,
                ),
                radius = r1,
                center = c1,
            )

            // Orb 2: Luminous sky-cyan drifting opposite phase
            val c2 = Offset(
                x = w * (0.72f + 0.16f * cos(phase + 1.1f)),
                y = h * (0.48f + 0.18f * sin(phase * 1.1f)),
            )
            val r2 = (w * 0.46f) * (2f - breathe * 0.92f)
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        glowCyan.copy(alpha = eff * 0.78f),
                        glowCyan.copy(alpha = eff * 0.30f),
                        Color.Transparent,
                    ),
                    center = c2,
                    radius = r2,
                ),
                radius = r2,
                center = c2,
            )

            // Orb 3: Soft indigo halo anchoring the center depth
            val c3 = Offset(
                x = w * (0.5f + 0.12f * sin(phase * 0.7f + 2.2f)),
                y = h * (0.62f + 0.1f * cos(phase)),
            )
            val r3 = (w * 0.58f) * breathe
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        glowIndigo.copy(alpha = eff * 0.62f),
                        glowIndigo.copy(alpha = eff * 0.22f),
                        Color.Transparent,
                    ),
                    center = c3,
                    radius = r3,
                ),
                radius = r3,
                center = c3,
            )
        }

        // Clean Spacious Rounded Composer Card (matching reference screenshot)
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp, vertical = 4.dp)
                .border(
                    width = 1.dp,
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            primary.copy(alpha = subtleBorderAlpha),
                            MaterialTheme.colorScheme.outlineVariant.copy(alpha = if (isDark) 0.55f else 0.75f),
                        ),
                    ),
                    shape = RoundedCornerShape(cardTopRadius),
                ),
            shape = RoundedCornerShape(cardTopRadius),
            color = cardColor,
            shadowElevation = if (isDark) 8.dp else 4.dp,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                primary.copy(alpha = 0.045f * glowIntensity),
                                Color.Transparent,
                            ),
                        ),
                    )
                    .padding(start = 18.dp, end = 10.dp, top = 16.dp, bottom = 10.dp),
            ) {
                // Top Row: Clean spacious text input with larger placeholder/input font
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(end = 8.dp),
                    contentAlignment = Alignment.CenterStart,
                ) {
                    if (query.isEmpty()) {
                        Text(
                            text = strings.searchPlaceholder,
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontSize = 18.sp,
                                lineHeight = 24.sp,
                                fontWeight = androidx.compose.ui.text.font.FontWeight.Normal,
                            ),
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.78f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    BasicTextField(
                        value = query,
                        onValueChange = onQueryChange,
                        singleLine = true,
                        interactionSource = interactionSource,
                        textStyle = MaterialTheme.typography.titleMedium.copy(
                            fontSize = 18.sp,
                            lineHeight = 24.sp,
                            fontWeight = androidx.compose.ui.text.font.FontWeight.Normal,
                            color = MaterialTheme.colorScheme.onSurface,
                        ),
                        cursorBrush = SolidColor(primary),
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                        keyboardActions = KeyboardActions(onSearch = { onSubmit() }),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("search_input"),
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Bottom Action Row inside Composer Card (clear + conditional online translate button)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.End,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        AnimatedVisibility(
                            visible = query.isNotEmpty(),
                            enter = fadeIn(tween(150)) + scaleIn(spring(stiffness = Spring.StiffnessMedium)),
                            exit = fadeOut(tween(120)) + scaleOut(tween(120)),
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = if (isDark) Color(0xFF282E3B) else Color(0xFFEDF1F8),
                            ) {
                                IconButton(
                                    onClick = onClear,
                                    modifier = Modifier.testTag("clear_search_button"),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Close,
                                        contentDescription = strings.searchClearDesc,
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                            }
                        }

                        // Online Translate Button (shown ONLY when offline result is not found or translating)
                        AnimatedVisibility(
                            visible = showTranslateButton || isTranslating,
                            enter = fadeIn(tween(180)) + scaleIn(spring(stiffness = Spring.StiffnessMedium)),
                            exit = fadeOut(tween(130)) + scaleOut(tween(130)),
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = translateBg,
                            ) {
                                IconButton(
                                    onClick = onTranslateClick,
                                    enabled = !isTranslating,
                                    modifier = Modifier.testTag("online_translate_button"),
                                ) {
                                    if (isTranslating) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(18.dp),
                                            strokeWidth = 2.dp,
                                            color = translateTint,
                                        )
                                    } else {
                                        Icon(
                                            imageVector = Icons.Rounded.Translate,
                                            contentDescription = strings.translateOnlineDesc,
                                            tint = translateTint,
                                            modifier = Modifier.size(20.dp),
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * Soft breathing radial glow behind the centered Kamus emblem on the idle home canvas.
 */
@Composable
fun AmbientLogoGlow(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val infiniteTransition = rememberInfiniteTransition(label = "hero_logo_glow")
    val pulse by infiniteTransition.animateFloat(
        initialValue = 0.85f,
        targetValue = 1.15f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 4200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "logo_glow_pulse",
    )
    val blue = if (isDark) Color(0xFF3B82F6) else Color(0xFF60A5FA)
    val cyan = if (isDark) Color(0xFF38BDF8) else Color(0xFF93C5FD)

    Box(
        modifier = modifier,
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val center = Offset(size.width / 2f, size.height / 2f)
            val baseR = size.minDimension * 0.48f * pulse
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        blue.copy(alpha = if (isDark) 0.34f else 0.24f),
                        cyan.copy(alpha = if (isDark) 0.14f else 0.10f),
                        Color.Transparent,
                    ),
                    center = center,
                    radius = baseR,
                ),
                radius = baseR,
                center = center,
            )
        }
        content()
    }
}
