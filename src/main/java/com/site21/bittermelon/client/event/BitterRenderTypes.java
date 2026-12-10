package com.site21.bittermelon.client.event;

import com.site21.bittermelon.Bittermelon;
import net.minecraft.client.renderer.rendertype.RenderSetup;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Util;

import java.util.function.Function;

import static com.site21.bittermelon.client.event.BitterRenderPipelines.CHOCOLATE_PIPELINE;

public class BitterRenderTypes {
    private static final Function<Identifier, RenderType> CHOCOLATE = Util.memoize(texture ->
            RenderType.create("bittermelon:chocolate_entity",
                    RenderSetup.builder(CHOCOLATE_PIPELINE)
                            .withTexture("Sampler0", texture)
                            .useLightmap()
                            .useOverlay()
                            .affectsCrumbling()
                            .setOutline(RenderSetup.OutlineProperty.AFFECTS_OUTLINE)
                            .createRenderSetup()
                    )
            );

    public static final RenderType CONE =
            RenderType.create("bittermelon:cone",
                    RenderSetup.builder(BitterRenderPipelines.CONE_PIPELINE)
                            .sortOnUpload()
                            .createRenderSetup()
            );

    public static RenderType chocolate(Identifier texture) {
        return CHOCOLATE.apply(texture);
    }
}
