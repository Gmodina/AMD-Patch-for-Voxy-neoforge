package com.amdfix.mixin;

import com.amdfix.AmdShaderFix;
import me.cortex.voxy.client.core.gl.shader.ShaderLoader;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Patches the HIZ (occlusion) depth sampling in Voxy's shaders to work around
 * broken behavior of {@code texelFetch} on AMD Radeon RX 500 series drivers.
 *
 * <p>Target: {@link ShaderLoader#parse(String)} - after it returns the fully
 * resolved GLSL source, the problematic line from
 * {@code assets/voxy/shaders/lod/hierarchical/screenspace.glsl} is replaced:</p>
 *
 * <pre>float sp = texelFetch(hizDepthSampler, ivec2(x, y), ml).r;</pre>
 *
 * <p>Other mods (for example GemRender) also inject at RETURN of
 * {@code parse} and call {@code CallbackInfoReturnable#setReturnValue}, which
 * cancels the remaining RETURN injectors. The same rewrite is therefore also
 * applied in {@link ShaderBuilderMixin} once the source reaches Voxy's shader
 * builder, after all {@code parse} injectors have finished.</p>
 */
@Mixin(ShaderLoader.class)
public class ShaderLoaderMixin {

    @Inject(method = "parse(Ljava/lang/String;)Ljava/lang/String;",
            at = @At("RETURN"),
            cancellable = true)
    private static void injectAmdFix(String id, CallbackInfoReturnable<String> cir) {
        String source = cir.getReturnValue();
        String patched = AmdShaderFix.apply(source);
        if (patched != source) {
            // Only cancel the remaining RETURN injectors when this mixin
            // actually changed the source; otherwise mods such as GemRender
            // must still get their turn to patch Voxy's quads shaders.
            cir.setReturnValue(patched);
        }
    }
}
