package com.metrolist.shared.ui.mobile

import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.metrolist.shared.ui.components.ContainedLoadingIndicator
import com.metrolist.shared.ui.components.MusicSymbol
import com.metrolist.shared.ui.components.PlayerMenuAction
import com.metrolist.shared.ui.components.musicStyle
import com.metrolist.shared.ui.icons.MetrolistIcons
import com.metrolist.shared.ui.menu.ExpressiveMediaMenuHeader
import com.metrolist.shared.ui.menu.MediaMenuModel
import com.metrolist.shared.ui.menu.MediaMenuSheetContent

@Composable
internal fun SongMenuContent(model: MediaMenuModel) {
    if (!musicStyle) {
        MediaMenuSheetContent(model)
        return
    }
    ExpressiveMediaMenuHeader(
        title = model.title,
        subtitle = model.subtitle,
        subtitleLinks = model.subtitleLinks,
        thumbnail = model.thumbnail,
        thumbnailAspectRatio = model.thumbnailAspectRatio,
        isExplicit = model.isExplicit,
        modifier = Modifier.padding(vertical = 12.dp),
    )
    val colors = MaterialTheme.colorScheme
    val groups = listOf(model.headerActions, model.primaryActions) + model.actionGroups
    Column(Modifier.padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        groups.filter { it.isNotEmpty() }.forEach { actions ->
            Column(Modifier.clip(RoundedCornerShape(14.dp)).background(colors.surface)) {
                actions.forEachIndexed { index, action ->
                    if (index != 0) HorizontalDivider(Modifier.padding(start = 16.dp), thickness = 0.5.dp)
                    SongAction(action)
                }
            }
        }
    }
}

@Composable
private fun SongAction(action: PlayerMenuAction) {
    val colors = MaterialTheme.colorScheme
    val symbol =
        when (action.icon) {
            MetrolistIcons.Filled.Favorite -> "star.fill"
            MetrolistIcons.Outlined.FavoriteBorder -> "star"
            MetrolistIcons.Rounded.PlayArrow -> "play.fill"
            MetrolistIcons.Outlined.Sensors -> "dot.radiowaves.left.and.right"
            MetrolistIcons.AutoMirrored.Outlined.PlaylistAdd -> "text.badge.plus"
            MetrolistIcons.Outlined.Share -> "square.and.arrow.up"
            MetrolistIcons.AutoMirrored.Filled.PlaylistPlay -> "text.line.first.and.arrowtriangle.forward"
            MetrolistIcons.AutoMirrored.Outlined.QueueMusic -> "text.append"
            MetrolistIcons.Outlined.Delete -> "trash"
            MetrolistIcons.Outlined.LibraryAdd -> "plus"
            MetrolistIcons.Outlined.LibraryMusic -> "minus.circle"
            MetrolistIcons.Outlined.KeepOff -> "pin.slash"
            MetrolistIcons.Filled.PushPin -> "pin"
            MetrolistIcons.Outlined.ThumbDown -> "hand.thumbsdown"
            MetrolistIcons.Filled.ThumbDown -> "hand.thumbsdown.fill"
            MetrolistIcons.Outlined.Block -> "nosign"
            MetrolistIcons.Outlined.Download -> "arrow.down.circle"
            MetrolistIcons.Outlined.OfflinePin -> "checkmark.circle"
            MetrolistIcons.Outlined.Person -> "music.mic"
            MetrolistIcons.Outlined.Album -> "opticaldisc"
            MetrolistIcons.Outlined.Info -> "info.circle"
            else -> null
        }
    val tint =
        when {
            !action.enabled -> colors.onSurfaceVariant
            symbol == "trash" || symbol == "nosign" || action.selected == true -> colors.primary
            else -> colors.onSurface
        }
    Row(
        Modifier
            .fillMaxWidth()
            .combinedClickable(
                enabled = action.enabled && !action.isLoading,
                role = Role.Button,
                onLongClick = action.onLongClick,
                onClick = action.onClick,
            ).heightIn(min = 48.dp)
            .padding(horizontal = 16.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Column(Modifier.weight(1f)) {
            Text(action.title, color = tint, style = MaterialTheme.typography.bodyLarge)
            action.description?.let {
                Text(
                    it,
                    color = colors.onSurfaceVariant,
                    style = MaterialTheme.typography.bodySmall,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        when {
            action.isLoading -> ContainedLoadingIndicator(Modifier.size(22.dp))
            symbol != null -> MusicSymbol(symbol, color = tint)
            else -> Icon(action.icon, null, Modifier.size(22.dp), tint = tint)
        }
    }
}
