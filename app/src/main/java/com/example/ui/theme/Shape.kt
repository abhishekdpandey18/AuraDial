package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Shapes
import androidx.compose.ui.unit.dp

val OneUiCardRadius = 26.dp
val OneUiInnerCornerRadius = 6.dp

val OneDialShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(26.dp),
    extraLarge = RoundedCornerShape(32.dp)
)

fun groupedItemShape(
    isFirst: Boolean,
    isLast: Boolean,
    outerRadius: androidx.compose.ui.unit.Dp = OneUiCardRadius
): RoundedCornerShape {
    val inner = OneUiInnerCornerRadius.coerceAtMost(outerRadius / 2)
    return when {
        isFirst && isLast -> RoundedCornerShape(outerRadius)
        isFirst -> RoundedCornerShape(
            topStart = outerRadius,
            topEnd = outerRadius,
            bottomStart = inner,
            bottomEnd = inner
        )
        isLast -> RoundedCornerShape(
            topStart = inner,
            topEnd = inner,
            bottomStart = outerRadius,
            bottomEnd = outerRadius
        )
        else -> RoundedCornerShape(inner)
    }
}
