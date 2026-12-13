package com.metrolist.shared.ui.mobile

import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.UIKitView
import com.metrolist.shared.ui.components.DropdownOption
import com.metrolist.shared.ui.components.DropdownPresenter
import platform.UIKit.UIView

class IosMenuItem internal constructor(
    val title: String,
    val subtitle: String?,
    val enabled: Boolean,
    val selected: Boolean,
)

class IosDropdown internal constructor(
    val items: List<IosMenuItem>,
    private val finish: (Int?) -> Unit,
) {
    fun select(index: Int) = finish(index)

    fun cancel() = finish(null)
}

internal class IosDropdownPresenter(
    private val create: (IosDropdown) -> UIView,
) : DropdownPresenter {
    @Composable
    override fun Present(
        options: List<DropdownOption>,
        dismiss: () -> Unit,
    ) {
        val onDismiss by rememberUpdatedState(dismiss)
        if (options.isEmpty()) {
            LaunchedEffect(Unit) { onDismiss() }
            return
        }
        UIKitView(
            factory = {
                val entries = options.map { IosMenuItem(it.title, it.subtitle, it.enabled, it.selected) }
                create(
                    IosDropdown(entries) { index ->
                        val selected = index?.let { options.getOrNull(it) }
                        onDismiss()
                        if (selected?.enabled == true) selected.invoke()
                    },
                )
            },
            modifier = Modifier.size(2.dp),
        )
    }
}
