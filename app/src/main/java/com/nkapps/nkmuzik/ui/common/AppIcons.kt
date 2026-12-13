package com.nkapps.nkmuzik.ui.common

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.unit.dp

val ShortHandleSearchIcon: ImageVector by lazy {
    ImageVector.Builder(
        name = "ShortHandleMagnifier",
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f
    ).addPath(
        fill = SolidColor(Color.White),
        pathData = PathParser().parsePathString(
            "M 10 2 C 5.58 2 2 5.58 2 10 C 2 14.42 5.58 18 10 18 C 11.85 18 13.55 17.37 14.9 16.31 L 18.29 19.7 C 18.68 20.09 19.32 20.09 19.71 19.7 C 20.1 19.31 20.1 18.67 19.71 18.29 L 16.31 14.9 C 17.37 13.55 18 11.85 18 10 C 18 5.58 14.42 2 10 2 Z M 10 4.5 C 13.04 4.5 15.5 6.96 15.5 10 C 15.5 13.04 13.04 15.5 10 15.5 C 6.96 15.5 4.5 13.04 4.5 10 C 4.5 6.96 6.96 4.5 10 4.5 Z"
        ).toNodes()
    ).build()
}

val ShortHandleSearchIconFilled: ImageVector by lazy {
    ImageVector.Builder(
        name = "ShortHandleMagnifierFilled",
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f
    ).addPath(
        fill = SolidColor(Color.White),
        pathData = PathParser().parsePathString(
            "M 10 2 C 5.58 2 2 5.58 2 10 C 2 14.42 5.58 18 10 18 C 11.85 18 13.55 17.37 14.9 16.31 L 18.29 19.7 C 18.68 20.09 19.32 20.09 19.71 19.7 C 20.1 19.31 20.1 18.67 19.71 18.29 L 16.31 14.9 C 17.37 13.55 18 11.85 18 10 C 18 5.58 14.42 2 10 2 Z M 10 4.5 C 13.04 4.5 15.5 6.96 15.5 10 C 15.5 13.04 13.04 15.5 10 15.5 C 6.96 15.5 4.5 13.04 4.5 10 C 4.5 6.96 6.96 4.5 10 4.5 Z M 10 6.5 C 11.93 6.5 13.5 8.07 13.5 10 C 13.5 11.93 11.93 13.5 10 13.5 C 8.07 13.5 6.5 11.93 6.5 10 C 6.5 8.07 8.07 6.5 10 6.5 Z"
        ).toNodes()
    ).build()
}
