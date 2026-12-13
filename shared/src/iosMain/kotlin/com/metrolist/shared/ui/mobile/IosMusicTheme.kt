package com.metrolist.shared.ui.mobile

import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.toComposeImageBitmap
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.UIKitView
import com.metrolist.shared.ui.components.LocalMusicControls
import com.metrolist.shared.ui.components.LocalMusicLoading
import com.metrolist.shared.ui.components.LocalMusicReduceMotion
import com.metrolist.shared.ui.components.LocalMusicSymbols
import com.metrolist.shared.ui.theme.rememberReducedMotion
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.readBytes
import org.jetbrains.skia.Image
import platform.CoreGraphics.CGPointMake
import platform.UIKit.UIActivityIndicatorView
import platform.UIKit.UIGraphicsImageRenderer
import platform.UIKit.UIImage
import platform.UIKit.UIImagePNGRepresentation
import platform.UIKit.UIImageSymbolConfiguration

private val symbolCache = mutableMapOf<String, ImageBitmap>()
private val musicShapes =
    Shapes(
        extraSmall = RoundedCornerShape(6.dp),
        small = RoundedCornerShape(9.dp),
        medium = RoundedCornerShape(12.dp),
        large = RoundedCornerShape(16.dp),
        extraLarge = RoundedCornerShape(22.dp),
    )

// Rasterize the system glyph at display scale once. Compose supplies its semantic tint.
@OptIn(ExperimentalForeignApi::class)
private fun systemSymbol(name: String): ImageBitmap {
    val config = UIImageSymbolConfiguration.configurationWithPointSize(24.0)
    val symbol = requireNotNull(UIImage.systemImageNamed(name, config))
    val image =
        UIGraphicsImageRenderer(size = symbol.size).imageWithActions {
            symbol.drawAtPoint(CGPointMake(0.0, 0.0))
        }
    val data = requireNotNull(UIImagePNGRepresentation(image))
    val bytes = requireNotNull(data.bytes).readBytes(data.length.toInt())
    return Image.makeFromEncoded(bytes).toComposeImageBitmap()
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun IosMusicTheme(
    dark: Boolean,
    grouped: Boolean = false,
    content: @Composable () -> Unit,
) {
    val colors =
        remember(dark, grouped) {
            val background =
                if (dark) {
                    Color.Black
                } else if (grouped) {
                    Color(0xFFF2F2F7)
                } else {
                    Color.White
                }
            val label = if (dark) Color.White else Color.Black
            val secondary = if (dark) Color(0xFFABABB1) else Color(0xFF69696F)
            val fill =
                if (dark) {
                    Color(0xFF1C1C1E)
                } else if (grouped) {
                    Color.White
                } else {
                    Color(0xFFF2F2F7)
                }
            val accent = if (dark) Color(0xFFFF4963) else Color(0xFFE51B40)
            (if (dark) darkColorScheme() else lightColorScheme()).copy(
                primary = accent,
                onPrimary = Color.White,
                primaryContainer = fill,
                onPrimaryContainer = label,
                secondary = accent,
                onSecondary = Color.White,
                secondaryContainer = fill,
                onSecondaryContainer = accent,
                tertiary = accent,
                onTertiary = Color.White,
                tertiaryContainer = fill,
                onTertiaryContainer = accent,
                surface = background,
                surfaceBright = fill,
                surfaceDim = fill,
                inverseSurface = label,
                inverseOnSurface = background,
                inversePrimary = accent,
                onSurface = label,
                background = background,
                onBackground = label,
                surfaceContainerLowest = background,
                surfaceContainerLow = fill,
                surfaceContainer = fill,
                surfaceContainerHigh = fill,
                surfaceContainerHighest = if (grouped) label.copy(alpha = 0.12f) else fill,
                surfaceVariant = fill,
                onSurfaceVariant = secondary,
                outline = secondary,
                outlineVariant = label.copy(alpha = 0.16f),
                surfaceTint = Color.Transparent,
            )
        }
    val body = MaterialTheme.typography.bodyLarge
    val typography =
        remember(body) {
            fun type(
                size: Int,
                line: Int,
                weight: FontWeight = FontWeight.Normal,
                tracking: Double = -0.3,
            ): TextStyle = body.copy(fontSize = size.sp, lineHeight = line.sp, fontWeight = weight, letterSpacing = tracking.sp)
            val title = type(22, 27, FontWeight.Bold)
            val heading = type(17, 22, FontWeight.SemiBold)
            Typography(
                displaySmall = type(34, 41, FontWeight.Bold),
                displaySmallEmphasized = type(34, 41, FontWeight.Bold),
                headlineLarge = type(34, 41, FontWeight.Bold),
                headlineLargeEmphasized = type(34, 41, FontWeight.Bold),
                headlineMedium = title,
                headlineMediumEmphasized = title,
                headlineSmall = title,
                headlineSmallEmphasized = title,
                titleLarge = type(20, 25, FontWeight.Medium),
                titleLargeEmphasized = title,
                titleMedium = heading,
                titleMediumEmphasized = heading,
                titleSmall = type(15, 20, FontWeight.Medium),
                bodyLarge = type(17, 22),
                bodyMedium = type(15, 20),
                bodySmall = type(13, 18, tracking = 0.0),
                labelLarge = type(15, 20, FontWeight.SemiBold),
                labelMedium = type(14, 18),
                labelSmall = type(13, 17, tracking = 0.0),
            )
        }
    CompositionLocalProvider(
        LocalContentColor provides colors.onSurface,
        LocalMusicReduceMotion provides rememberReducedMotion(),
        LocalMusicControls provides IosMusicControls,
        LocalMusicSymbols provides { name -> symbolCache.getOrPut(name) { systemSymbol(name) } },
        LocalMusicLoading provides { modifier ->
            UIKitView(
                factory = { UIActivityIndicatorView().apply { startAnimating() } },
                modifier = modifier.size(30.dp),
            )
        },
    ) {
        MaterialTheme(colorScheme = colors, typography = typography, shapes = musicShapes, content = content)
    }
}
