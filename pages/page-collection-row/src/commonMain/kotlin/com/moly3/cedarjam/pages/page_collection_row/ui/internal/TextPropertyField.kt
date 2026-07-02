package com.moly3.cedarjam.pages.page_collection_row.ui.internal

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.isCtrlPressed
import androidx.compose.ui.input.pointer.isMetaPressed
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.moly3.cedarjam.core.ui.compositions.LocalAppTheme
import com.moly3.cedarjam.core.ui.uikit.CJText
import com.moly3.cedarjam.core.ui.uikit.CJTextField
import com.moly3.cedarjam.core.ui.uikit.NeumorphicShape
import com.moly3.cedarjam.core.domain.features.mdprops.WikiLinkSyntax
import com.moly3.cedarjam.core.ui.uikit.markdown_editor.v2.WikiLinkVisualTransformation

@Composable
fun TextPropertyField(
    placeholder: String,
    value: String,
    onSave: ((String) -> Unit)? = null,
    onWikiLinkClick: ((String) -> Unit)? = null,
    trailingAction: (@Composable () -> Unit)? = null
) {
    var textState by remember {
        mutableStateOf(TextFieldValue(value))
    }
    LaunchedEffect(value) {
        if (textState.text != value) {
            textState = textState.copy(text = value)
        }
    }
    val wikiRanges = remember(textState.text, onWikiLinkClick != null) {
        if (onWikiLinkClick == null) emptyList<WikiLinkSyntax.Match>() else WikiLinkSyntax.findAll(textState.text).toList()
    }
    var layout by remember { mutableStateOf<TextLayoutResult?>(null) }
    val linkColor = LocalAppTheme.current.primaryColor
    val isEditable = onSave != null
    val focusManager = LocalFocusManager.current
    var isFocused by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        CJText(
            text = placeholder.uppercase(),
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold,
            color = LocalAppTheme.current.colors.secondaryFont.copy(alpha = 0.8f)
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            NeumorphicShape(
                modifier = Modifier.weight(1f),
                isPressed = isEditable,
                buttonShape = RoundedCornerShape(8.dp),
                content = { _ ->
                    CJTextField(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 8.dp)
                            .onFocusChanged { focusState ->
                                if (isFocused && !focusState.isFocused) {
                                    onSave?.invoke(textState.text)
                                }
                                isFocused = focusState.isFocused
                            }
                            .then(
                                if (onWikiLinkClick != null && wikiRanges.isNotEmpty()) {
                                    Modifier.pointerInput(wikiRanges) {
                                        awaitPointerEventScope {
                                            while (true) {
                                                val event = awaitPointerEvent(PointerEventPass.Initial)
                                                if (event.type != PointerEventType.Press) continue
                                                val mods = event.keyboardModifiers
                                                if (!(mods.isCtrlPressed || mods.isMetaPressed)) continue
                                                val change = event.changes.firstOrNull() ?: continue
                                                val l = layout ?: continue
                                                val offset = l.getOffsetForPosition(change.position)
                                                val hit = wikiRanges.firstOrNull { offset in it.range }
                                                if (hit != null) {
                                                    change.consume()
                                                    onWikiLinkClick(hit.raw)
                                                }
                                            }
                                        }
                                    }
                                } else Modifier
                            ),
                        readOnly = !isEditable,
                        singleLine = true,
                        maxLines = 1,
                        value = textState,
                        imeAction = ImeAction.Done,
                        onAnyAction = {
                            onSave?.invoke(textState.text)
                            focusManager.clearFocus()
                        },
                        onValueChange = {
                            textState = it
                        },
                        visualTransformation = if (onWikiLinkClick != null) WikiLinkVisualTransformation(linkColor) else VisualTransformation.None,
                        onTextLayout = { layout = it }
                    )
                }
            )

            if (trailingAction != null) {
                trailingAction()
            }
        }
    }
}