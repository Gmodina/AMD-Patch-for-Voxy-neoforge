package com.amdfix.mixin;

import me.cortex.voxy.client.core.gl.shader.ShaderLoader;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Patches the HIZ (occlusion) depth sampling in Voxy's shaders to work around
 * broken behavior of {@code texelFetch} on AMD Radeon RX 500 series drivers.
 *
 * <p>Target: {@link ShaderLoader#parse(String)} — after it returns the fully
 * resolved GLSL source, the problematic line from
 * {@code assets/voxy/shaders/lod/hierarchical/screenspace.glsl} is replaced:</p>
 *
 * <pre>float sp = texelFetch(hizDepthSampler, ivec2(x, y), ml).r;</pre>
 */
@Mixin(ShaderLoader.class)
public class ShaderLoaderMixin {

    private static final String TARGET =
        "float sp = texelFetch(hizDepthSampler, ivec2(x, y), ml).r;";

    @Inject(method = "parse(Ljava/lang/String;)Ljava/lang/String;",
            at = @At("RETURN"),
            cancellable = true)
    private static void injectAmdFix(String id, CallbackInfoReturnable<String> cir) {
        String source = cir.getReturnValue();
        if (source == null || !source.contains(TARGET)) {
            return;
        }

        // On AMD RX 500 series drivers texelFetch on the HiZ depth sampler can
        // return bogus values near zero, which makes whole regions of terrain
        // fail occlusion tests and disappear. Clamp such samples to 1.0
        // ("nothing there") so the geometry is rendered instead.
        String fix = """
                    float sp = texelFetch(hizDepthSampler, ivec2(x, y), ml).r;
                    if (sp <= 0.0001f) {
                        sp = 1.0f;
                    }
                """;

        cir.setReturnValue(source.replace(TARGET, fix.stripTrailing()));
    }
}
