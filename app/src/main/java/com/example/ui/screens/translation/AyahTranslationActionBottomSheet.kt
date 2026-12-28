package com.example.ui.screens.translation

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import com.example.ui.theme.QuranFontHelper.toUrduDigits
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.AyahWithTranslation
import com.example.data.model.SurahWithTranslation

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AyahTranslationActionBottomSheet(
    surah: SurahWithTranslation,
    ayah: AyahWithTranslation,
    isBookmarked: Boolean,
    arabicFont: FontFamily,
    urduFont: FontFamily,
    onDismiss: () -> Unit,
    onToggleBookmark: () -> Unit,
    onMarkLastRead: () -> Unit
) {
    val context = LocalContext.current
    val sheetState = rememberModalBottomSheetState()

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
        containerColor = MaterialTheme.colorScheme.surface,
        modifier = Modifier.testTag("translation_ayah_action_bottom_sheet")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 8.dp)
        ) {
            // Header: Surah and Ayah information
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                BoxBadge(text = "${ayah.ayahId}")
                Spacer(modifier = Modifier.width(12.dp))
                Column {
                    Text(
                        text = "${surah.transliteration} • Ayah ${ayah.ayahId}",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Juz ${ayah.juz} • ${surah.name} • اردو ترجمہ",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Verified Arabic Ayah and Clean Translation Preview Card
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                        Text(
                            text = ayah.arabicText,
                            fontFamily = arabicFont,
                            fontSize = 22.sp,
                            lineHeight = 40.sp,
                            letterSpacing = 0.sp,
                            textAlign = TextAlign.Start,
                            style = MaterialTheme.typography.bodyLarge.copy(textDirection = TextDirection.Rtl),
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    Spacer(modifier = Modifier.height(12.dp))
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f))
                    Spacer(modifier = Modifier.height(12.dp))

                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                        Text(
                            text = ayah.displayTranslation,
                            fontFamily = urduFont,
                            fontSize = 16.sp,
                            lineHeight = 32.sp,
                            letterSpacing = 0.sp,
                            textAlign = TextAlign.Start,
                            style = MaterialTheme.typography.bodyMedium.copy(textDirection = TextDirection.Rtl),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(20.dp))
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
            Spacer(modifier = Modifier.height(16.dp))

            // Action Buttons
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // 1. Bookmark Action
                ActionButton(
                    icon = if (isBookmarked) Icons.Default.Bookmark else Icons.Default.BookmarkBorder,
                    label = if (isBookmarked) "Saved" else "Bookmark",
                    modifier = Modifier.weight(1f).testTag("action_translation_bookmark_button"),
                    onClick = {
                        onToggleBookmark()
                    }
                )

                // 2. Copy Action
                ActionButton(
                    icon = Icons.Default.ContentCopy,
                    label = "Copy",
                    modifier = Modifier.weight(1f).testTag("action_translation_copy_button"),
                    onClick = {
                        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                        val copyText = buildString {
                            append(ayah.arabicText)
                            append(" ﴿")
                            append(ayah.ayahId.toUrduDigits())
                            append("﴾\n\n")
                            append(ayah.displayTranslation)
                            append("\n\n— سورة ${surah.name} (${surah.transliteration} [${surah.id}:${ayah.ayahId}])")
                            append("\nاردو ترجمہ: مولانا محمد جوناگڑھی (QuranEnc.com)")
                        }
                        val clip = ClipData.newPlainText("Quran Ayah with Translation", copyText)
                        clipboard.setPrimaryClip(clip)
                        Toast.makeText(context, "Ayah and translation copied", Toast.LENGTH_SHORT).show()
                        onDismiss()
                    }
                )

                // 3. Share Action
                ActionButton(
                    icon = Icons.Default.Share,
                    label = "Share",
                    modifier = Modifier.weight(1f).testTag("action_translation_share_button"),
                    onClick = {
                        val shareText = buildString {
                            append(ayah.arabicText)
                            append(" ﴿")
                            append(ayah.ayahId.toUrduDigits())
                            append("﴾\n\n")
                            append(ayah.displayTranslation)
                            append("\n\n— سورة ${surah.name} (${surah.transliteration} [${surah.id}:${ayah.ayahId}])")
                            append("\nاردو ترجمہ: مولانا محمد جوناگڑھی (QuranEnc.com)\nQuran Kareem")
                        }
                        val shareIntent = Intent(Intent.ACTION_SEND).apply {
                            type = "text/plain"
                            putExtra(Intent.EXTRA_TEXT, shareText)
                        }
                        context.startActivity(Intent.createChooser(shareIntent, "Share Quran Ayah with Translation"))
                        onDismiss()
                    }
                )

                // 4. Mark Last Read Action
                ActionButton(
                    icon = Icons.AutoMirrored.Filled.MenuBook,
                    label = "Last Read",
                    modifier = Modifier.weight(1f).testTag("action_translation_last_read_button"),
                    onClick = {
                        onMarkLastRead()
                        Toast.makeText(context, "Saved as Last Read (Translation)", Toast.LENGTH_SHORT).show()
                        onDismiss()
                    }
                )
            }

            Spacer(modifier = Modifier.height(28.dp))
        }
    }
}

@Composable
private fun BoxBadge(text: String) {
    androidx.compose.foundation.layout.Box(
        modifier = Modifier
            .size(36.dp)
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.primaryContainer),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelLarge.copy(
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
        )
    }
}

@Composable
private fun ActionButton(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    OutlinedButton(
        onClick = onClick,
        shape = RoundedCornerShape(12.dp),
        contentPadding = PaddingValues(horizontal = 4.dp, vertical = 8.dp),
        modifier = modifier
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier.padding(vertical = 2.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                modifier = Modifier.size(20.dp)
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = label,
                fontSize = 11.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
