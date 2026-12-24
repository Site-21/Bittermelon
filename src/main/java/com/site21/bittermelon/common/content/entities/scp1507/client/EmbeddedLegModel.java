package com.site21.bittermelon.common.content.entities.scp1507.client;

import net.minecraft.client.model.Model;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.*;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.util.Unit;

public class EmbeddedLegModel extends Model<Unit> {
    public EmbeddedLegModel(ModelPart root) {
        super(root, RenderTypes::entityCutoutCull);
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition meshdefinition = new MeshDefinition();
        PartDefinition partdefinition = meshdefinition.getRoot();
        PartDefinition cross = partdefinition.addOrReplaceChild("cross", CubeListBuilder.create(), PartPose.offset(0.0F, 24.0F, 0.0F));
        cross.addOrReplaceChild("cross_1", CubeListBuilder.create().texOffs(0, 0).mirror().addBox(0.0F, -3.0F, -0.5F, 0.0F, 6.0F, 1.0F, new CubeDeformation(0.0F)).mirror(false), PartPose.offsetAndRotation(0.0F, -13.0F, 0.0F, 0.0F, 0.7854F, 0.0F));
        cross.addOrReplaceChild("cross_2", CubeListBuilder.create().texOffs(0, 0).addBox(0.0F, -3.0F, -0.5F, 0.0F, 6.0F, 1.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, -13.0F, 0.0F, 0.0F, -0.7854F, 0.0F));
        return LayerDefinition.create(meshdefinition, 16, 16);
    }
}
