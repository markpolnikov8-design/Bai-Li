package com.example.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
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
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.HskLevel
import com.example.ui.theme.InterFontFamily
import com.example.ui.theme.LiBaiTheme
import com.example.ui.theme.NotoSerifScFontFamily
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * High-contrast, GPU-cached procedural bamboo/xuan paper background.
 * Pre-renders the warm organic gradient, aged edge depth, and subtle fiber grain into an
 * ImageBitmap once per layout size so scrolling and tab transitions stay locked at 60fps.
 */
fun Modifier.bambooPaperBackground(): Modifier = composed {
    val colors = LiBaiTheme.colors
    val base = colors.bambooBackground
    val warmHighlight = if (colors.isDark) Color(0xFF26211B) else Color(0xFFFAF3E2)
    val edgeTea = if (colors.isDark) Color(0xFF14110E) else Color(0xFFE2D3B3)
    val darkGrain = if (colors.isDark) Color(0xFFE6DCC8) else Color(0xFF4A4236)
    val lightFiber = if (colors.isDark) Color(0xFF3A332A) else Color(0xFFFFFDF7)

    this.drawWithCache {
        val w = size.width.toInt().coerceAtLeast(1)
        val h = size.height.toInt().coerceAtLeast(1)
        val cachedBitmap = ImageBitmap(w, h)
        val canvas = Canvas(cachedBitmap)
        val drawScope = CanvasDrawScope()

        val verticalGradient = Brush.verticalGradient(
            0f to warmHighlight,
            0.48f to base,
            1f to edgeTea
        )
        val radialGlow = Brush.radialGradient(
            colors = listOf(
                warmHighlight.copy(alpha = if (colors.isDark) 0.25f else 0.45f),
                Color.Transparent
            ),
            center = Offset(size.width * 0.5f, size.height * 0.25f),
            radius = maxOf(size.width, size.height) * 0.72f
        )

        var seed = 42197L
        fun nextFloat(): Float {
            seed = (seed * 1103515245L + 12345L) and 0x7fffffffL
            return (seed % 10000L) / 10000f
        }

        drawScope.draw(
            density = this,
            layoutDirection = layoutDirection,
            canvas = canvas,
            size = size
        ) {
            drawRect(brush = verticalGradient)
            drawRect(brush = radialGlow)

            // Crisp micro-flecks & delicate bamboo paper fibers (bounded alpha for razor-sharp text)
            for (i in 0 until 140) {
                val pos = Offset(nextFloat() * size.width, nextFloat() * size.height)
                val radius = 0.6f + nextFloat() * 1.4f
                val alpha = if (colors.isDark) 0.026f else 0.036f
                drawCircle(
                    color = darkGrain.copy(alpha = alpha),
                    radius = radius,
                    center = pos
                )
            }
            for (i in 0 until 45) {
                val x = nextFloat() * size.width
                val y = nextFloat() * size.height
                val angle = nextFloat() * (PI.toFloat() * 2f)
                val len = 10f + nextFloat() * 22f
                val end = Offset(x + cos(angle) * len, y + sin(angle) * len)
                drawLine(
                    color = darkGrain.copy(alpha = 0.030f),
                    start = Offset(x, y),
                    end = end,
                    strokeWidth = 0.9f
                )
            }
            for (i in 0 until 24) {
                val x = nextFloat() * size.width
                val y = nextFloat() * size.height
                val angle = nextFloat() * (PI.toFloat() * 2f)
                val len = 12f + nextFloat() * 18f
                drawLine(
                    color = lightFiber.copy(alpha = if (colors.isDark) 0.04f else 0.08f),
                    start = Offset(x, y),
                    end = Offset(x + cos(angle) * len, y + sin(angle) * len),
                    strokeWidth = 0.8f
                )
            }
        }

        onDrawBehind {
            drawImage(cachedBitmap)
        }
    }
}

/**
 * Traditional Chinese square cinnabar stone seal stamp (印章).
 */
@Composable
fun CinnabarSealEmblem(
    text: String = "李\n白",
    modifier: Modifier = Modifier,
    size: Dp = 36.dp,
    fontSizeSp: Float = 11f,
    highlighted: Boolean = false
) {
    val colors = LiBaiTheme.colors
    val scale by animateFloatAsState(
        targetValue = if (highlighted) 1.12f else 1f,
        animationSpec = spring(dampingRatio = 0.5f, stiffness = 400f),
        label = "sealScale"
    )
    Box(
        modifier = modifier
            .size(size)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(RoundedCornerShape(4.dp))
            .background(colors.cinnabarSeal)
            .padding(2.dp)
            .border(
                width = 0.8.dp,
                color = colors.ivoryXuanCard.copy(alpha = 0.72f),
                shape = RoundedCornerShape(2.5.dp)
            ),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            color = colors.ivoryXuanCard,
            fontFamily = NotoSerifScFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = fontSizeSp.sp,
            lineHeight = (fontSizeSp + 1f).sp
        )
    }
}

/**
 * Small rectangular seal badge for HSK levels.
 */
@Composable
fun HskSealBadge(
    level: HskLevel,
    modifier: Modifier = Modifier
) {
    val colors = LiBaiTheme.colors
    val isHighLevel = level == HskLevel.HSK_7_9 || level == HskLevel.EXTRA
    val badgeColor = when (level) {
        HskLevel.HSK_7_9 -> colors.ochreGold
        HskLevel.EXTRA -> colors.mineralIndigo
        else -> colors.cinnabarSeal
    }
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(4.dp),
        color = badgeColor.copy(alpha = 0.12f),
        border = BorderStroke(1.dp, badgeColor.copy(alpha = 0.6f))
    ) {
        Text(
            text = level.label,
            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
            color = if (isHighLevel && colors.isDark) badgeColor else badgeColor,
            fontFamily = InterFontFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = 11.sp,
            maxLines = 1
        )
    }
}

/**
 * Traditional Chinese book-frame card (书框) with thin corner brackets and Ivory Xuan Paper surface.
 */
@Composable
fun BookFrameCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    cornerLength: Dp = 12.dp,
    bracketColor: Color? = null,
    containerColor: Color? = null,
    content: @Composable BoxScope.() -> Unit
) {
    val colors = LiBaiTheme.colors
    val resolvedContainer = containerColor ?: colors.ivoryXuanCard
    val resolvedBracket = bracketColor ?: colors.cinnabarSeal.copy(alpha = 0.45f)
    val shape = RoundedCornerShape(12.dp)

    val clickMod = if (onClick != null) {
        Modifier
            .clip(shape)
            .clickable(onClick = onClick)
    } else {
        Modifier.clip(shape)
    }

    Box(
        modifier = modifier
            .then(clickMod)
            .background(resolvedContainer, shape)
            .border(1.dp, colors.borderHairline, shape)
            .drawBehind {
                val inset = 6.dp.toPx()
                val len = cornerLength.toPx()
                val stroke = 1.2.dp.toPx()
                val w = size.width
                val h = size.height

                // Top-left
                drawPath(
                    path = Path().apply {
                        moveTo(inset, inset + len)
                        lineTo(inset, inset)
                        lineTo(inset + len, inset)
                    },
                    color = resolvedBracket,
                    style = Stroke(width = stroke, cap = StrokeCap.Square)
                )
                // Top-right
                drawPath(
                    path = Path().apply {
                        moveTo(w - inset - len, inset)
                        lineTo(w - inset, inset)
                        lineTo(w - inset, inset + len)
                    },
                    color = resolvedBracket,
                    style = Stroke(width = stroke, cap = StrokeCap.Square)
                )
                // Bottom-left
                drawPath(
                    path = Path().apply {
                        moveTo(inset, h - inset - len)
                        lineTo(inset, h - inset)
                        lineTo(inset + len, h - inset)
                    },
                    color = resolvedBracket,
                    style = Stroke(width = stroke, cap = StrokeCap.Square)
                )
                // Bottom-right
                drawPath(
                    path = Path().apply {
                        moveTo(w - inset - len, h - inset)
                        lineTo(w - inset, h - inset)
                        lineTo(w - inset, h - inset - len)
                    },
                    color = resolvedBracket,
                    style = Stroke(width = stroke, cap = StrokeCap.Square)
                )
            }
    ) {
        content()
    }
}

/**
 * Accessible 48dp touch-target speaker button.
 */
@Composable
fun SpeakerIconButton(
    onClick: () -> Unit,
    contentDescriptionText: String = "Озвучить слово",
    modifier: Modifier = Modifier,
    tint: Color? = null
) {
    val colors = LiBaiTheme.colors
    IconButton(
        onClick = onClick,
        modifier = modifier.semantics {
            contentDescription = contentDescriptionText
        }
    ) {
        Icon(
            imageVector = Icons.AutoMirrored.Rounded.VolumeUp,
            contentDescription = contentDescriptionText,
            tint = tint ?: colors.cinnabarSeal,
            modifier = Modifier.size(22.dp)
        )
    }
}

/**
 * Renders pinyin with optional tone colors (1st muted red, 2nd ochre-green, 3rd indigo, 4th plum, neutral gray).
 */
@Composable
fun PinyinText(
    pinyin: String,
    toneColorsEnabled: Boolean,
    style: TextStyle,
    modifier: Modifier = Modifier,
    maxLines: Int = Int.MAX_VALUE
) {
    val colors = LiBaiTheme.colors
    val annotated = remember(pinyin, toneColorsEnabled, colors.isDark) {
        if (!toneColorsEnabled) {
            AnnotatedString(pinyin)
        } else {
            buildAnnotatedString {
                // Split into word/punctuation tokens preserving spaces
                val tokens = Regex("""([^\s/·,.;!?]+|[\s/·,.;!?]+)""").findAll(pinyin)
                for (match in tokens) {
                    val token = match.value
                    if (token.isBlank() || token.length == 1 && token[0] in "/·,.;!?") {
                        withStyle(SpanStyle(color = colors.dilutedInk)) {
                            append(token)
                        }
                    } else {
                        // Split multi-syllable pinyin roughly by tone vowels or render syllable chunks
                        val syllables = splitPinyinSyllables(token)
                        for (syl in syllables) {
                            val tone = detectTone(syl)
                            val toneColor = when (tone) {
                                1 -> colors.tone1
                                2 -> colors.tone2
                                3 -> colors.tone3
                                4 -> colors.tone4
                                else -> colors.tone5
                            }
                            withStyle(SpanStyle(color = toneColor)) {
                                append(syl)
                            }
                        }
                    }
                }
            }
        }
    }

    Text(
        text = annotated,
        style = if (toneColorsEnabled) style else style.copy(color = colors.dilutedInk),
        modifier = modifier,
        maxLines = maxLines,
        overflow = TextOverflow.Ellipsis
    )
}

private fun detectTone(syllable: String): Int {
    for (ch in syllable) {
        when (ch) {
            'ā', 'ē', 'ī', 'ō', 'ū', 'ǖ', 'Ā', 'Ē', 'Ī', 'Ō', 'Ū', 'Ǖ' -> return 1
            'á', 'é', 'í', 'ó', 'ú', 'ǘ', 'Á', 'É', 'Í', 'Ó', 'Ú', 'Ǘ' -> return 2
            'ǎ', 'ě', 'ǐ', 'ǒ', 'ǔ', 'ǚ', 'Ǎ', 'Ě', 'Ǐ', 'Ǒ', 'Ǔ', 'Ǚ' -> return 3
            'à', 'è', 'ì', 'ò', 'ù', 'ǜ', 'À', 'È', 'Ì', 'Ò', 'Ù', 'Ǜ' -> return 4
        }
    }
    return 5
}

private val TONE_MARKS = setOf(
    'ā', 'ē', 'ī', 'ō', 'ū', 'ǖ', 'Ā', 'Ē', 'Ī', 'Ō', 'Ū', 'Ǖ',
    'á', 'é', 'í', 'ó', 'ú', 'ǘ', 'Á', 'É', 'Í', 'Ó', 'Ú', 'Ǘ',
    'ǎ', 'ě', 'ǐ', 'ǒ', 'ǔ', 'ǚ', 'Ǎ', 'Ě', 'Ǐ', 'Ǒ', 'Ǔ', 'Ǚ',
    'à', 'è', 'ì', 'ò', 'ù', 'ǜ', 'À', 'È', 'Ì', 'Ò', 'Ù', 'Ǜ'
)

/**
 * Splits a continuous pinyin token like "yuèliang" or "péngyou" into syllables around tone marks
 * and apostrophes so each syllable can be tinted accurately.
 */
private fun splitPinyinSyllables(token: String): List<String> {
    if (token.contains('\'')) {
        return token.split('\'').filter { it.isNotEmpty() }
    }
    // Check if there are multiple tone marks or trailing neutral syllables
    val result = mutableListOf<String>()
    var start = 0
    var i = 0
    val initials = setOf('b', 'p', 'm', 'f', 'd', 't', 'n', 'l', 'g', 'k', 'h', 'j', 'q', 'x', 'z', 'c', 's', 'r', 'y', 'w')
    var seenToneInCurrent = false
    while (i < token.length) {
        val c = token[i]
        if (c in TONE_MARKS) {
            if (seenToneInCurrent) {
                // Find boundary before current syllable's initial
                var splitIdx = i
                while (splitIdx > start + 1 && token[splitIdx - 1].lowercaseChar() !in initials) {
                    splitIdx--
                }
                if (splitIdx > start && token[splitIdx - 1].lowercaseChar() in initials) {
                    // Include 'zh','ch','sh'
                    if (splitIdx - 2 >= start && token[splitIdx - 1].lowercaseChar() == 'h' &&
                        token[splitIdx - 2].lowercaseChar() in setOf('z', 'c', 's')
                    ) {
                        splitIdx -= 2
                    } else {
                        splitIdx -= 1
                    }
                }
                if (splitIdx > start) {
                    result.add(token.substring(start, splitIdx))
                    start = splitIdx
                }
            }
            seenToneInCurrent = true
        }
        i++
    }
    if (start < token.length) {
        result.add(token.substring(start))
    }
    return if (result.isEmpty()) listOf(token) else result
}

/**
 * Correct Russian pluralization for words ("1 слово", "2 слова", "5 слов").
 */
fun formatRussianWordCount(count: Int): String {
    val absCount = kotlin.math.abs(count)
    val mod100 = absCount % 100
    val mod10 = absCount % 10
    val noun = when {
        mod100 in 11..14 -> "слов"
        mod10 == 1 -> "слово"
        mod10 in 2..4 -> "слова"
        else -> "слов"
    }
    return "$count $noun"
}

fun formatRussianListCount(count: Int): String {
    val absCount = kotlin.math.abs(count)
    val mod100 = absCount % 100
    val mod10 = absCount % 10
    val noun = when {
        mod100 in 11..14 -> "списков"
        mod10 == 1 -> "список"
        mod10 in 2..4 -> "списка"
        else -> "списков"
    }
    return "$count $noun"
}

/**
 * Subtle calligraphic divider with a tiny diamond ornament in the center.
 */
@Composable
fun LiteratiDivider(modifier: Modifier = Modifier) {
    val colors = LiBaiTheme.colors
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        Box(
            modifier = Modifier
                .weight(1f)
                .height(1.dp)
                .background(colors.borderHairline.copy(alpha = 0.7f))
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = "❖",
            color = colors.cinnabarSeal.copy(alpha = 0.65f),
            fontSize = 10.sp
        )
        Spacer(modifier = Modifier.width(8.dp))
        Box(
            modifier = Modifier
                .weight(1f)
                .height(1.dp)
                .background(colors.borderHairline.copy(alpha = 0.7f))
        )
    }
}
