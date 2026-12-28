package com.example.ui.components

import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.Ayah
import com.example.data.model.Surah
import com.example.ui.theme.QuranFontHelper.toUrduDigits

object QuranContinuousTextHelper {
    const val DEFAULT_CHUNK_SIZE = 12

    fun getAyahYOffset(layout: TextLayoutResult, annotated: AnnotatedString, ayahNumber: Int): Float? {
        val targetAnnotation = annotated.getStringAnnotations("ayah", 0, annotated.length)
            .firstOrNull { it.item == ayahNumber.toString() } ?: return null
        val line = layout.getLineForOffset(targetAnnotation.start)
        return layout.getLineTop(line)
    }

    fun getAyahAtY(layout: TextLayoutResult, annotated: AnnotatedString, y: Float): Int? {
        if (layout.lineCount == 0) return null
        val clampedY = y.coerceIn(0f, (layout.size.height - 1).coerceAtLeast(0).toFloat())
        val line = layout.getLineForVerticalPosition(clampedY)
        val charOffset = layout.getLineStart(line)
        val annotation = annotated.getStringAnnotations("ayah", charOffset, charOffset).firstOrNull()
            ?: annotated.getStringAnnotations("ayah", 0, annotated.length).lastOrNull { it.start <= charOffset }
        return annotation?.item?.toIntOrNull()
    }
}

private data class BuiltChunk(
    val annotated: AnnotatedString,
    val ayahRanges: Map<Int, IntRange>
)

@Composable
fun QuranContinuousText(
    surah: Surah,
    selectedAyahNumber: Int?,
    fontFamily: FontFamily,
    fontSizeSp: Int,
    textColor: Color,
    onAyahClick: (ayahNumber: Int) -> Unit,
    modifier: Modifier = Modifier,
    onTextLayoutReady: ((layoutResult: TextLayoutResult, annotatedString: AnnotatedString) -> Unit)? = null
) {
    QuranContinuousTextChunk(
        verses = surah.verses,
        selectedAyahNumber = selectedAyahNumber,
        fontFamily = fontFamily,
        fontSizeSp = fontSizeSp,
        textColor = textColor,
        onAyahClick = onAyahClick,
        modifier = modifier,
        testTagValue = "continuous_quran_text",
        onTextLayoutReady = onTextLayoutReady
    )
}

@Composable
fun QuranContinuousTextChunk(
    verses: List<Ayah>,
    selectedAyahNumber: Int?,
    fontFamily: FontFamily,
    fontSizeSp: Int,
    textColor: Color,
    onAyahClick: (ayahNumber: Int) -> Unit,
    modifier: Modifier = Modifier,
    testTagValue: String = "continuous_quran_text",
    onTextLayoutReady: ((layoutResult: TextLayoutResult, annotatedString: AnnotatedString) -> Unit)? = null
) {
    var textLayoutResult by remember { mutableStateOf<TextLayoutResult?>(null) }
    val ayahMarkerColor = MaterialTheme.colorScheme.secondary

    // Build the immutable base AnnotatedString and ayah offset table ONCE per chunk/size/color.
    val builtChunk = remember(verses, ayahMarkerColor, fontSizeSp) {
        val ranges = HashMap<Int, IntRange>(verses.size)
        val markerStyle = SpanStyle(
            color = ayahMarkerColor,
            fontWeight = FontWeight.Bold,
            fontSize = (fontSizeSp * 0.78).sp
        )
        val annotated = buildAnnotatedString {
            verses.forEachIndexed { index, ayah ->
                val start = length
                pushStringAnnotation(tag = "ayah", annotation = ayah.id.toString())

                // Verified IndoPak Arabic Ayah Text (unmodified)
                append(ayah.text)
                append(' ')

                // Inline Ayah Marker (Ornate Arabic parenthesis + Urdu digit)
                pushStyle(markerStyle)
                append("﴿${ayah.id.toUrduDigits()}﴾")
                pop()

                pop()
                ranges[ayah.id] = start until length

                if (index < verses.lastIndex) {
                    append(' ')
                }
            }
        }
        BuiltChunk(annotated = annotated, ayahRanges = ranges)
    }

    // Apply selection highlight lazily without rebuilding the base AnnotatedString.
    val highlightRange = if (selectedAyahNumber != null) builtChunk.ayahRanges[selectedAyahNumber] else null
    val displayText = remember(builtChunk, highlightRange, ayahMarkerColor) {
        if (highlightRange == null) {
            builtChunk.annotated
        } else {
            val builder = AnnotatedString.Builder(builtChunk.annotated)
            builder.addStyle(
                SpanStyle(background = ayahMarkerColor.copy(alpha = 0.28f)),
                highlightRange.first,
                highlightRange.last + 1
            )
            builder.toAnnotatedString()
        }
    }

    val textStyle = remember(fontFamily, fontSizeSp, textColor) {
        TextStyle(
            fontFamily = fontFamily,
            fontSize = fontSizeSp.sp,
            lineHeight = (fontSizeSp * 2.05).sp,
            letterSpacing = 0.sp,
            color = textColor,
            textAlign = TextAlign.Start,
            textDirection = TextDirection.Rtl
        )
    }

    val latestAnnotated by rememberUpdatedState(builtChunk.annotated)
    val latestOnAyahClick by rememberUpdatedState(onAyahClick)

    // Force Right-To-Left layout for authentic Arabic flow
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        Text(
            text = displayText,
            onTextLayout = { layout ->
                textLayoutResult = layout
                onTextLayoutReady?.invoke(layout, builtChunk.annotated)
            },
            style = textStyle,
            modifier = modifier
                .fillMaxWidth()
                .testTag(testTagValue)
                .pointerInput(Unit) {
                    detectTapGestures { tapPosition ->
                        val layout = textLayoutResult ?: return@detectTapGestures
                        val offset = layout.getOffsetForPosition(tapPosition)
                        val annotations = latestAnnotated.getStringAnnotations(
                            tag = "ayah",
                            start = offset,
                            end = offset
                        )
                        annotations.firstOrNull()?.item?.toIntOrNull()?.let { ayahNum ->
                            latestOnAyahClick(ayahNum)
                        }
                    }
                }
        )
    }
}
