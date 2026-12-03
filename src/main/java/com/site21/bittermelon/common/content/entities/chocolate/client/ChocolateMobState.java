package com.site21.bittermelon.common.content.entities.chocolate.client;

import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import org.jetbrains.annotations.Nullable;

public class ChocolateMobState extends EntityRenderState {
    @Nullable LivingEntityRenderState original;
    @Nullable LivingEntityRenderer<?, LivingEntityRenderState, ?> originalRenderer;
    boolean flipped;
    float yRot;
    int hurtDirection;
    float hurtTime;
    float damageTime;
    int id;
    int eatStage;
    float maxStage;
}
