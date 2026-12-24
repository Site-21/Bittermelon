package com.site21.bittermelon.common.content.entities.scp1507.client;

import com.site21.bittermelon.Bittermelon;
import com.site21.bittermelon.client.event.ClientSetup;
import com.site21.bittermelon.client.event.LayerDefinitions;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.layers.StuckInBodyLayer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Unit;

public class EmbeddedLegLayer<M extends PlayerModel> extends StuckInBodyLayer<M, Unit> {
    private static final Identifier TEXTURE = Bittermelon.identifier("textures/entity/embedded_leg.png");

    public EmbeddedLegLayer(LivingEntityRenderer<?, AvatarRenderState, M> renderer, EntityRendererProvider.Context context) {
        super(
                renderer,
                new EmbeddedLegModel(context.bakeLayer(LayerDefinitions.EMBEDDED_LEG_LAYER)),
                Unit.INSTANCE,
                TEXTURE,
                StuckInBodyLayer.PlacementStyle.IN_CUBE
        );
    }

    @Override
    protected int numStuck(AvatarRenderState state) {
        return state.getRenderDataOrDefault(ClientSetup.EMBEDDED_LEG_COUNT, 0);
    }
}
