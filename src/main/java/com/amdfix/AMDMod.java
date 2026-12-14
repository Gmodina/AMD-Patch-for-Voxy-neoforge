package com.amdfix;

import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * AMD Patch for Voxy (NeoForge port).
 *
 * <p>This mod does not register any event listeners or entrypoints of its own:
 * the entire patch is applied through the Mixin declared in
 * {@code amd-patch-for-voxy.mixins.json}, which is loaded by NeoForge's
 * embedded SpongePowered Mixin implementation at startup.</p>
 */
@Mod(AMDMod.MODID)
public final class AMDMod {
    public static final String MODID = "amd_patch_for_voxy";

    public static final Logger LOGGER = LoggerFactory.getLogger("AMD Patch for Voxy");

    public AMDMod(IEventBus modEventBus, ModContainer modContainer) {
        LOGGER.info("AMD Patch for Voxy loaded (NeoForge). The shader fix is applied via Mixin.");
    }
}
