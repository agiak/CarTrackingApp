package com.agcoding.cartrackingapp.shared.ui.tokens

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Shapes
import androidx.compose.ui.unit.dp

val AppShapes = Shapes(
    extraSmall = RoundedCornerShape(4.dp),   // chips, badges
    small      = RoundedCornerShape(8.dp),   // inputs
    medium     = RoundedCornerShape(12.dp),  // fields, chips
    large      = RoundedCornerShape(20.dp),  // cards
    extraLarge = RoundedCornerShape(28.dp),  // sheets
)
