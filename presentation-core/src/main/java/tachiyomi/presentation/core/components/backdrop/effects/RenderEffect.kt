// Adapted from https://github.com/Kyant0/AndroidLiquidGlass
// Copyright 2025 Kyant0, Apache License 2.0

package tachiyomi.presentation.core.components.backdrop.effects

import androidx.compose.ui.graphics.RenderEffect
import tachiyomi.presentation.core.components.backdrop.BackdropEffectScope
import tachiyomi.presentation.core.components.backdrop.RuntimeShader
import tachiyomi.presentation.core.components.backdrop.internal.chain
import tachiyomi.presentation.core.components.backdrop.internal.runtimeShaderEffect
import tachiyomi.presentation.core.components.backdrop.isRenderEffectSupported
import tachiyomi.presentation.core.components.backdrop.isRuntimeShaderSupported
import kotlin.contracts.ExperimentalContracts

fun BackdropEffectScope.effect(effect: RenderEffect) {
    if (!isRenderEffectSupported()) return

    renderEffect = renderEffect.chain(effect)
}

@OptIn(ExperimentalContracts::class)
fun BackdropEffectScope.runtimeShaderEffect(
    key: String,
    shaderString: String,
    uniformShaderName: String,
    block: RuntimeShader.() -> Unit,
) {
    if (!isRuntimeShaderSupported()) return

    val effect =
        runtimeShaderEffect(
            runtimeShader = obtainRuntimeShader(key, shaderString).apply(block),
            uniformShaderName = uniformShaderName,
        )
    renderEffect = renderEffect.chain(effect)
}
