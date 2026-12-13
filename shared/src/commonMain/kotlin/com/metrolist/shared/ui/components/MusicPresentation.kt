package com.metrolist.shared.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.metrolist.shared.model.SortDirection

// Only the iOS screen host installs a symbol provider. Other destinations retain their own presentation.
internal val LocalMusicSymbols = staticCompositionLocalOf<((String) -> ImageBitmap)?> { null }
internal val LocalMusicReduceMotion = staticCompositionLocalOf { false }
internal val LocalMusicLoading = staticCompositionLocalOf<(@Composable (Modifier) -> Unit)?> { null }
internal val musicStyle: Boolean
    @Composable get() = LocalMusicSymbols.current != null

@Composable
internal fun MusicSymbol(
    name: String,
    description: String? = null,
    size: Dp = 20.dp,
    color: Color = MaterialTheme.colorScheme.primary,
) {
    val symbol = checkNotNull(LocalMusicSymbols.current)
    Image(symbol(name), description, Modifier.size(size), colorFilter = ColorFilter.tint(color))
}

@Composable
internal fun MusicIconButton(
    name: String,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    color: Color = MaterialTheme.colorScheme.primary,
    enabled: Boolean = true,
) {
    Box(
        modifier.size(44.dp).clip(CircleShape).clickable(enabled = enabled, role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        MusicSymbol(name, label, color = if (enabled) color else MaterialTheme.colorScheme.outlineVariant)
    }
}

@Composable
internal fun MusicAction(
    name: String,
    title: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    val color = if (enabled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
    Row(
        modifier
            .clip(RoundedCornerShape(11.dp))
            .background(MaterialTheme.colorScheme.surfaceContainer)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .heightIn(min = 44.dp)
            .padding(horizontal = 8.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        MusicSymbol(name, size = 17.dp, color = color)
        Text(title, style = MaterialTheme.typography.titleMedium, color = color, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
internal fun MusicSortDirection(
    direction: SortDirection,
    ascendingLabel: String,
    descendingLabel: String,
    onChange: (SortDirection) -> Unit,
) {
    val ascending = direction == SortDirection.ASCENDING
    MusicIconButton(
        if (ascending) "arrow.up" else "arrow.down",
        if (ascending) descendingLabel else ascendingLabel,
        { onChange(if (ascending) SortDirection.DESCENDING else SortDirection.ASCENDING) },
    )
}

@Composable
internal fun MusicSort(
    title: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    Row(
        modifier.heightIn(min = 44.dp).clickable(enabled = enabled, role = Role.Button, onClick = onClick),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Text(
            title,
            Modifier.weight(1f, fill = false),
            color = MaterialTheme.colorScheme.primary,
            style = MaterialTheme.typography.titleMedium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        MusicSymbol("chevron.down", size = 13.dp)
    }
}

@Composable
internal fun MusicSelection(
    checked: Boolean,
    onToggle: () -> Unit,
) {
    Box(
        Modifier.size(44.dp).toggleable(checked, role = Role.Checkbox) { onToggle() },
        contentAlignment = Alignment.Center,
    ) {
        MusicSymbol(if (checked) "checkmark.circle.fill" else "circle", size = 23.dp)
    }
}

internal class MusicSearchFocus {
    var focus: (() -> Unit)? = null
    var dismiss: (() -> Unit)? = null
}

internal interface MusicControls {
    @Composable
    fun Search(
        query: String,
        placeholder: String,
        change: (String) -> Unit,
        submit: (String) -> Unit,
        modifier: Modifier,
        focus: MusicSearchFocus? = null,
    )

    @Composable
    fun Toggle(
        checked: Boolean,
        enabled: Boolean,
        change: ((Boolean) -> Unit)?,
        modifier: Modifier,
    )
}

internal val LocalMusicControls = staticCompositionLocalOf<MusicControls?> { null }

@Composable
internal fun PlatformIcon(
    imageVector: ImageVector,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    tint: Color = LocalContentColor.current,
) {
    val symbols = LocalMusicSymbols.current
    val symbol =
        if (symbols == null) {
            null
        } else {
            when (imageVector.name.substringAfterLast('.')) {
                "ArrowBack", "KeyboardArrowLeft" -> "chevron.left"
                "ArrowForward", "ChevronRight", "KeyboardArrowRight" -> "chevron.right"
                "KeyboardArrowDown" -> "chevron.down"
                "KeyboardArrowUp" -> "chevron.up"
                "Search" -> "magnifyingglass"
                "History", "MusicHistory" -> "clock"
                "Close", "Clear" -> "xmark"
                "MoreVert", "MoreHoriz" -> "ellipsis"
                "Sensors" -> "dot.radiowaves.left.and.right"
                "Logout" -> "rectangle.portrait.and.arrow.right"
                "Warning" -> "exclamationmark.triangle"
                "Shuffle" -> "shuffle"
                "Refresh", "Cached" -> "arrow.clockwise"
                "Image" -> "photo"
                "MusicNote" -> "music.note"
                "Group" -> "person.2.fill"
                "LockOpen" -> "lock.open"
                "FastForward" -> "forward.fill"
                "PlayArrow" -> "play.fill"
                "Share" -> "square.and.arrow.up"
                "Add" -> "plus"
                "Check" -> "checkmark"
                "Delete" -> "trash"
                "Edit" -> "pencil"
                "Settings" -> "gearshape.fill"
                "Storage" -> "internaldrive.fill"
                "Tune" -> "slider.horizontal.3"
                "Language" -> "globe"
                "Translate" -> "character.bubble"
                "Palette" -> "paintpalette.fill"
                "Lyrics" -> "quote.bubble.fill"
                "Security" -> "lock.shield.fill"
                "SettingsBackupRestore" -> "arrow.counterclockwise"
                "Info" -> "info.circle"
                "Block" -> "nosign"
                "Token" -> "key.fill"
                "SsidChart", "BarChart" -> "chart.bar.fill"
                "Api", "AddLink" -> "link"
                "PlaylistAdd" -> "text.badge.plus"
                "Person", "AccountCircle" -> "person.crop.circle"
                "Download" -> "arrow.down.circle"
                "Favorite" -> "heart.fill"
                "FavoriteBorder" -> "heart"
                "OpenInNew" -> "arrow.up.right.square"
                "ContentCopy" -> "doc.on.doc"
                "Link" -> "link"
                "Visibility" -> "eye"
                "VisibilityOff" -> "eye.slash"
                else -> null
            }
        }
    if (symbol == null || symbols == null) {
        Icon(imageVector, contentDescription, modifier, tint)
        return
    }
    val directional = symbol == "chevron.left" || symbol == "chevron.right"
    val mirror = directional && LocalLayoutDirection.current == LayoutDirection.Rtl
    val color = if (symbol == "chevron.left") MaterialTheme.colorScheme.primary else tint
    Image(
        symbols(symbol),
        contentDescription,
        modifier.size(if (directional) 17.dp else 20.dp).scale(if (mirror) -1f else 1f, 1f),
        colorFilter = if (color == Color.Unspecified) null else ColorFilter.tint(color),
    )
}
