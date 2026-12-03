package com.bk.mmovies.tv.input

import androidx.compose.ui.input.key.Key
import androidx.compose.ui.unit.LayoutDirection

fun Key.isTowardLayoutStart(layoutDirection: LayoutDirection): Boolean =
        this == if (layoutDirection == LayoutDirection.Rtl) Key.DirectionRight else Key.DirectionLeft

fun Key.isTowardLayoutEnd(layoutDirection: LayoutDirection): Boolean =
        this == if (layoutDirection == LayoutDirection.Rtl) Key.DirectionLeft else Key.DirectionRight
