@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package com.metrolist.shared.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.DropdownMenuPopupPositionProvider
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MenuAnchorPosition
import androidx.compose.material3.MenuDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.window.PopupProperties
import com.metrolist.shared.ui.theme.currentAppearanceLocals
import androidx.compose.material3.DropdownMenu as MaterialDropdownMenu
import androidx.compose.material3.DropdownMenuPopup as MaterialDropdownMenuPopup

@Composable
fun DropdownMenu(
    expanded: Boolean,
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    offset: DpOffset = DpOffset.Zero,
    scrollState: ScrollState = rememberScrollState(),
    nativeActions: Boolean = false,
    properties: PopupProperties = MenuDefaults.DefaultMenuProperties,
    shape: Shape = MenuDefaults.shape,
    containerColor: Color = MenuDefaults.containerColor,
    tonalElevation: Dp = MenuDefaults.TonalElevation,
    shadowElevation: Dp = MenuDefaults.ShadowElevation,
    border: BorderStroke? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    if (nativeActions && LocalDropdownPresenter.current != null) {
        if (expanded) NativeActions(onDismissRequest, content)
        return
    }
    val appearanceLocals = currentAppearanceLocals()
    MaterialDropdownMenu(
        expanded = expanded,
        onDismissRequest = onDismissRequest,
        modifier = modifier,
        offset = offset,
        scrollState = scrollState,
        properties = properties,
        shape = shape,
        containerColor = containerColor,
        tonalElevation = tonalElevation,
        shadowElevation = shadowElevation,
        border = border,
    ) {
        CompositionLocalProvider(*appearanceLocals) { content() }
    }
}

@Composable
fun DropdownMenuPopup(
    expanded: Boolean,
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    popupPositionProvider: DropdownMenuPopupPositionProvider =
        MenuDefaults.rememberDropdownMenuPopupPositionProvider(MenuAnchorPosition.Below),
    nativeActions: Boolean = false,
    properties: PopupProperties = MenuDefaults.DefaultMenuProperties,
    content: @Composable ColumnScope.() -> Unit,
) {
    if (nativeActions && LocalDropdownPresenter.current != null) {
        if (expanded) NativeActions(onDismissRequest, content)
        return
    }
    val appearanceLocals = currentAppearanceLocals()
    MaterialDropdownMenuPopup(
        expanded = expanded,
        onDismissRequest = onDismissRequest,
        modifier = modifier,
        popupPositionProvider = popupPositionProvider,
        properties = properties,
    ) {
        CompositionLocalProvider(*appearanceLocals) { content() }
    }
}

internal class DropdownOption(
    val title: String,
    val subtitle: String? = null,
    val enabled: Boolean = true,
    val selected: Boolean = false,
    val invoke: () -> Unit,
)

internal interface DropdownPresenter {
    @Composable
    fun Present(
        options: List<DropdownOption>,
        dismiss: () -> Unit,
    )
}

internal val LocalDropdownPresenter = staticCompositionLocalOf<DropdownPresenter?> { null }
private val LocalDropdownOptions = staticCompositionLocalOf<MutableList<DropdownOption>?> { null }

// Compose the same conditional actions as the original menu, without mounting a second popup.
@Composable
private fun NativeActions(
    dismiss: () -> Unit,
    content: @Composable ColumnScope.() -> Unit,
) {
    val options = remember { mutableStateListOf<DropdownOption>() }
    CompositionLocalProvider(LocalDropdownOptions provides options) {
        Layout(content = { Column(content = content) }) { _, _ -> layout(0, 0) {} }
    }
    if (options.isNotEmpty()) LocalDropdownPresenter.current?.Present(options.toList(), dismiss)
}

@Composable
internal fun DropdownAction(
    title: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    shape: Shape? = null,
    leadingIcon: (@Composable () -> Unit)? = null,
) {
    val options = LocalDropdownOptions.current
    if (options != null) {
        val click by rememberUpdatedState(onClick)
        DisposableEffect(options, title, enabled) {
            val entry = DropdownOption(title, enabled = enabled) { click() }
            options.add(entry)
            onDispose { options.remove(entry) }
        }
    } else if (shape == null) {
        DropdownMenuItem(text = { Text(title) }, onClick = onClick, modifier = modifier, enabled = enabled, leadingIcon = leadingIcon)
    } else {
        DropdownMenuItem(text = {
            Text(title)
        }, onClick = onClick, modifier = modifier, enabled = enabled, shape = shape, leadingIcon = leadingIcon)
    }
}
