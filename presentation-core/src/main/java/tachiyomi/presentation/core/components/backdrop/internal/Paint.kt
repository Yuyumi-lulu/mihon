// Adapted from https://github.com/Kyant0/AndroidLiquidGlass
// Copyright 2025 Kyant0, Apache License 2.0

package tachiyomi.presentation.core.components.backdrop.internal

import android.graphics.BlurMaskFilter
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.nativePaint
import tachiyomi.presentation.core.components.backdrop.RuntimeShader
import tachiyomi.presentation.core.components.backdrop.asAndroidRuntimeShader

internal fun Paint.blur(radius: Float) {
    this.nativePaint.maskFilter =
        if (radius > 0f) {
            BlurMaskFilter(radius, BlurMaskFilter.Blur.NORMAL)
        } else {
            null
        }
}

internal fun Paint.setRuntimeShader(runtimeShader: RuntimeShader?) {
    this.nativePaint.shader = runtimeShader?.asAndroidRuntimeShader()
}
