package ca.skrzypek.zndrflips.play.ui.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import ca.skrzypek.zndrflips.play.ui.theme.IzzetColors

@Composable
fun IzzetBackdrop(showBlueprintGrid: Boolean, content: @Composable BoxScope.() -> Unit) {
    Box(Modifier.fillMaxSize().drawWithCache {
        val ground = Brush.verticalGradient(listOf(Color(0xFF101D31), Color(0xFF0C1929), Color(0xFF090F1C)))
        val light = Brush.radialGradient(listOf(Color(0x5519476B), Color.Transparent),
            center = Offset(size.width * .15f, size.height * .36f), radius = size.minDimension * .85f)
        val spacing = 25.dp.toPx()
        onDrawBehind {
            drawRect(ground)
            drawRect(light)
            if (showBlueprintGrid) {
                var y = spacing / 2
                while (y < size.height) {
                    var x = spacing / 2
                    while (x < size.width) {
                        drawCircle(IzzetColors.AetherBlue.copy(.11f), .7.dp.toPx(), Offset(x, y))
                        x += spacing
                    }
                    y += spacing
                }
            }
        }
    }, content = content)
}
