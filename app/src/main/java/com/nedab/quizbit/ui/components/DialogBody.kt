package com.nedab.quizbit.ui.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

/**
 * Dialog body that stays readable at ANY system font size: content scrolls and the dialog
 * is height-capped, so long texts (CSV template, import preview, conflict, about) never
 * overflow the screen (user request 2026-11-29: Popup-Größen prüfen).
 */
@Composable
fun DialogBody(
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(
        modifier = modifier
            .verticalScroll(rememberScrollState())
            .heightIn(max = 440.dp),
        content = content,
    )
}
