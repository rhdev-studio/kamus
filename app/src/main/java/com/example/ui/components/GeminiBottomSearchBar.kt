package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.Canvas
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.i18n.LocalAppStrings
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Gemini / AI Studio-inspired floating rounded bottom composer card with a
 * smooth diffused ambient blue glow that plays once when the screen first loads
 * and then settles cleanly without continuous looping.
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

    val focusRequester = remember { FocusRequester() }
    val keyboardController = LocalSoftwareKeyboardController.current
    val windowInfo = LocalWindowInfo.current
    var hasAutoFocused by rememberSaveable { mutableStateOf(false) }

    // Open the soft keyboard immediately once the window is ready on first load
    LaunchedEffect(windowInfo) {
        if (!hasAutoFocused) {
            snapshotFlow { windowInfo.isWindowFocused }.first { it }
            hasAutoFocused = true
            runCatching { focusRequester.requestFocus() }
            keyboardController?.show()
        }
    }

    // One-shot intro glow animation: plays smoothly ONLY when the screen first loads
    var hasPlayedIntroGlow by rememberSaveable { mutableStateOf(false) }
    val phaseAnim = remember { Animatable(0f) }
    val glowEnvelope = remember { Animatable(0f) }
    val breatheAnim = remember { Animatable(0.92f) }

    LaunchedEffect(Unit) {
        if (!hasPlayedIntroGlow) {
            hasPlayedIntroGlow = true
            // Let the first frame/launch transition settle so the opening bloom is clearly seen
            delay(180)
            val driftJob = launch {
                phaseAnim.animateTo(
                    targetValue = (2f * PI).toFloat(),
                    animationSpec = tween(durationMillis = 4200, easing = LinearEasing),
                )
            }
            val breatheJob = launch {
                breatheAnim.animateTo(
                    targetValue = 1.15f,
                    animationSpec = tween(durationMillis = 1900, easing = FastOutSlowInEasing),
                )
                breatheAnim.animateTo(
                    targetValue = 0.94f,
                    animationSpec = tween(durationMillis = 2100, easing = FastOutSlowInEasing),
                )
            }
            // Bloom in smoothly, linger gently, then fade completely out
            glowEnvelope.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 950, easing = FastOutSlowInEasing),
            )
            delay(1500)
            glowEnvelope.animateTo(
                targetValue = 0f,
                animationSpec = tween(durationMillis = 1600, easing = FastOutSlowInEasing),
            )
            driftJob.cancel()
            breatheJob.cancel()
        }
    }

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

    val baseAlpha = if (isDark) 0.50f else 0.38f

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
            val phase = phaseAnim.value
            val breathe = breatheAnim.value
            val glowIntensity = glowEnvelope.value
            val w = size.width
            val h = size.height
            val eff = baseAlpha * glowIntensity
            if (eff <= 0.004f) return@Canvas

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

        val outlineColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = if (isDark) 0.55f else 0.75f)
        // Clean Spacious Rounded Composer Card (glow shimmer & tint drawn strictly in Draw phase)
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp, vertical = 4.dp)
                .drawWithContent {
                    drawContent()
                    val strokePx = 1.dp.toPx()
                    val half = strokePx / 2f
                    val cornerPx = (cardTopRadius.toPx() - half).coerceAtLeast(0f)
                    val glowIntensity = glowEnvelope.value
                    drawRoundRect(
                        brush = Brush.verticalGradient(
                            colors = listOf(
                                primary.copy(alpha = (subtleBorderAlpha + 0.34f * glowIntensity).coerceAtMost(0.75f)),
                                outlineColor,
                            ),
                        ),
                        topLeft = Offset(half, half),
                        size = Size(size.width - strokePx, size.height - strokePx),
                        cornerRadius = CornerRadius(cornerPx, cornerPx),
                        style = Stroke(width = strokePx),
                    )
                },
            shape = RoundedCornerShape(cardTopRadius),
            color = cardColor,
            shadowElevation = if (isDark) 8.dp else 4.dp,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .drawBehind {
                        val glowIntensity = glowEnvelope.value
                        if (glowIntensity > 0.004f) {
                            drawRect(
                                brush = Brush.verticalGradient(
                                    colors = listOf(
                                        primary.copy(alpha = 0.045f * glowIntensity),
                                        Color.Transparent,
                                    ),
                                ),
                            )
                        }
                    }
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
                            .focusRequester(focusRequester)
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
 * Soft radial glow behind the centered Kamus emblem that blooms once on screen
 * first load and fades out smoothly without looping continuously.
 */
@Composable
fun AmbientLogoGlow(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    var hasPlayedLogoGlow by rememberSaveable { mutableStateOf(false) }
    val pulseAnim = remember { Animatable(0.86f) }
    val alphaAnim = remember { Animatable(0f) }

    LaunchedEffect(Unit) {
        if (!hasPlayedLogoGlow) {
            hasPlayedLogoGlow = true
            delay(180)
            val expandJob = launch {
                pulseAnim.animateTo(
                    targetValue = 1.16f,
                    animationSpec = tween(durationMillis = 3600, easing = FastOutSlowInEasing),
                )
            }
            alphaAnim.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 950, easing = FastOutSlowInEasing),
            )
            delay(1300)
            alphaAnim.animateTo(
                targetValue = 0f,
                animationSpec = tween(durationMillis = 1500, easing = FastOutSlowInEasing),
            )
            expandJob.cancel()
        }
    }

    val blue = if (isDark) Color(0xFF3B82F6) else Color(0xFF60A5FA)
    val cyan = if (isDark) Color(0xFF38BDF8) else Color(0xFF93C5FD)

    Box(
        modifier = modifier,
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val glowAlpha = alphaAnim.value
            if (glowAlpha <= 0.004f) return@Canvas
            val pulse = pulseAnim.value
            val center = Offset(size.width / 2f, size.height / 2f)
            val baseR = size.minDimension * 0.48f * pulse
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        blue.copy(alpha = (if (isDark) 0.40f else 0.30f) * glowAlpha),
                        cyan.copy(alpha = (if (isDark) 0.18f else 0.13f) * glowAlpha),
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
