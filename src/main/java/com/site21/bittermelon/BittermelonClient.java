package com.site21.bittermelon;

import com.mojang.blaze3d.opengl.GlProgram;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;

@Mod(value = Bittermelon.MOD_ID, dist = Dist.CLIENT)
public class BittermelonClient {
    public BittermelonClient(IEventBus modEventBus) {
        GlProgram.BUILT_IN_UNIFORMS.add("Flashlights");
    }
}
