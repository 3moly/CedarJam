package com.moly3.cedarjam.core.ui.uikit

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.moly3.cedarjam.core.ui.compositions.LocalAppTheme

/**
 * Word-level ruby text (L7): a small [reading] centred above a [base] word —
 * furigana for Japanese (日本語 / にほんご), pinyin for Chinese, IPA for any language.
 *
 * This is *word-level* ruby (the whole reading sits over the whole word), not
 * per-character alignment, which keeps it robust and script-agnostic. When [reading]
 * is null/blank it degrades to a plain [base] line, so callers can pass the
 * `pronunciation` field unconditionally.
 */
@Composable
fun RubyText(
    base: String,
    reading: String?,
    modifier: Modifier = Modifier,
    baseFontSize: TextUnit = 22.sp,
    baseFontWeight: FontWeight? = null,
    baseColor: Color = Color.Unspecified,
    rubyColor: Color = LocalAppTheme.current.colors.secondaryFont,
    textAlign: TextAlign = TextAlign.Center,
) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(1.dp),
    ) {
        reading?.takeIf { it.isNotBlank() }?.let {
            CJText(
                text = it,
                // Ruby is conventionally ~half the base glyph height.
                fontSize = (baseFontSize.value * 0.52f).sp,
                color = rubyColor,
                textAlign = textAlign,
            )
        }
        CJText(
            text = base,
            fontSize = baseFontSize,
            fontWeight = baseFontWeight,
            color = baseColor,
            textAlign = textAlign,
        )
    }
}
