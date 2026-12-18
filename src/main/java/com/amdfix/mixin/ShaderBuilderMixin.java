package com.amdfix.mixin;

import com.amdfix.AmdShaderFix;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/**
 * Applies the AMD HiZ fix to the final source passed to Voxy's shader builder.
 *
 * <p>Every shader parsed by {@code ShaderLoader.parse} (directly or through
 * {@code Shader$Builder.add}) is handed to {@code Shader$Builder.addSource}
 * before being processed and compiled. Patching the source here happens after
 * all mods' {@code parse} RETURN injectors have run, so it still works when
 * another mod (such as GemRender) cancels the {@code parse} injector chain by
 * calling {@code setReturnValue}.</p>
 */
@Mixin(targets = "me.cortex.voxy.client.core.gl.shader.Shader$Builder", remap = false)
public abstract class ShaderBuilderMixin {

    @ModifyVariable(method = "addSource", at = @At("HEAD"), argsOnly = true)
    private String amdfix$patchSource(String source) {
        return AmdShaderFix.fixVoxyGemRenderLeafConflict(AmdShaderFix.apply(source));
    }
}
