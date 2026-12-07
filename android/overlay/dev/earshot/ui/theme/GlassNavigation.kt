package dev.earshot.ui.theme

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.ui.unit.dp

private val DockShape = RoundedCornerShape(28.dp)
private val DockLightHighlight = Color.White.copy(alpha = 0.86f)
private val DockDarkHighlight = Color.White.copy(alpha = 0.22f)
private val DockSideMargin = 12.dp
private val DockBottomMargin = 6.dp

/** The Aurora dock shares the cards' translucent fill over the app's cached backdrop. */
@Composable
internal fun GlassNavigation(
    modifier: Modifier,
    insets: WindowInsets,
    content: @Composable () -> Unit,
) {
    val edge = EarshotTheme.colors.hairline
    val highlight = if (isSystemInDarkTheme()) DockDarkHighlight else DockLightHighlight
    val rim = Brush.verticalGradient(listOf(highlight, edge, edge))
    Surface(
        modifier = modifier.windowInsetsPadding(insets)
            .padding(horizontal = DockSideMargin, vertical = DockBottomMargin),
        shape = DockShape,
        color = EarshotTheme.cardFill,
        contentColor = MaterialTheme.colorScheme.onSurface,
        border = BorderStroke(1.dp, rim),
        content = content,
    )
}
