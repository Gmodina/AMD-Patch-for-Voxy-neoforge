package com.amdfix.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Patches the HIZ (occlusion) depth sampling in Voxy's shaders to work around
 * broken behavior of {@code texelFetch} on AMD Radeon RX 500 series drivers.
 *
 * <p>Target class: {@code me.cortex.voxy.client.core.gl.shader.ShaderLoader},
 * method: {@code public static String parse(String id)}.</p>
 *
 * <p>The target is declared as a string so this mod compiles without requiring
 * Voxy on the classpath at build time. If you have the Voxy NeoForge jar in
 * libs/, you can optionally change the annotation to use the direct class
 * reference: {@code @Mixin(ShaderLoader.class)} with appropriate import.</p>
 */
@Mixin(value = "me.cortex.voxy.client.core.gl.shader.ShaderLoader")
public class ShaderLoaderMixin {

    @Inject(method = "parse(Ljava/lang/String;)Ljava/lang/String;", at = @At("RETURN"), cancellable = true)
    private static void injectAmdFix(String id, CallbackInfoReturnable<String> cir) {
        String source = cir.getReturnValue();

        // Check if the shader contains the code we want to patch
        // The target code is: float sp = texelFetch(hizDepthSampler, ivec2(x, y), ml).r;
        if (source != null && source.contains("float sp = texelFetch(hizDepthSampler, ivec2(x, y), ml).r;")) {
            String fix = """
                float sp = texelFetch(hizDepthSampler, ivec2(x, y), ml).r;
                if (sp <= 0.0001f) {
                    sp = 1.0f;
                }
                """;
            String patched = source.replace("float sp = texelFetch(hizDepthSampler, ivec2(x, y), ml).r;", fix);
            cir.setReturnValue(patched);
        }
    }
}
