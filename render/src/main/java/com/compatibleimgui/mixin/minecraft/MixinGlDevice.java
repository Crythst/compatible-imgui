package com.compatibleimgui.mixin.minecraft;

import com.compatibleimgui.shader.ShaderPatches;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Captures the real GL/GLSL version while the OpenGL context is current.
 *
 * <p>Shader includes are loaded on worker threads, where {@code glGetString}
 * cannot be queried. Without this, the shader patch falls back to assuming the
 * newest GLSL ES version, which breaks ES 3.0/3.1 devices.</p>
 */
@Mixin(targets = "com.mojang.renderpearl.backend.opengl.GlDevice", remap = false)
public abstract class MixinGlDevice {

    @Inject(method = "<init>", at = @At("RETURN"), remap = false)
    private void compatibleimgui$captureGlInfo(CallbackInfo ci) {
        ShaderPatches.captureGlInfo();
    }
}
