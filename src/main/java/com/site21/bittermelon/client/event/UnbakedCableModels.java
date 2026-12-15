package com.site21.bittermelon.client.event;

import com.mojang.math.OctahedralGroup;
import com.site21.bittermelon.Bittermelon;
import com.site21.bittermelon.common.systems.cable.CableType;
import net.minecraft.client.renderer.block.dispatch.BlockModelRotation;
import net.minecraft.client.resources.model.ModelBaker;
import net.minecraft.client.resources.model.ModelDebugName;
import net.minecraft.client.resources.model.ResolvedModel;
import net.minecraft.client.resources.model.geometry.QuadCollection;
import net.minecraft.resources.Identifier;
import net.neoforged.neoforge.client.model.standalone.UnbakedStandaloneModel;

public class UnbakedCableModels implements UnbakedStandaloneModel<CableModels> {
    OctahedralGroup[] rotations = {
            OctahedralGroup.IDENTITY,
            OctahedralGroup.BLOCK_ROT_X_90,
            OctahedralGroup.BLOCK_ROT_X_180,
            OctahedralGroup.BLOCK_ROT_X_270,
            OctahedralGroup.BLOCK_ROT_Y_90,
            OctahedralGroup.BLOCK_ROT_Y_180,
            OctahedralGroup.BLOCK_ROT_Y_270,
            OctahedralGroup.BLOCK_ROT_Z_90,
            OctahedralGroup.BLOCK_ROT_Z_180,
            OctahedralGroup.BLOCK_ROT_Z_270
    };

    @Override
    public CableModels bake(ModelBaker baker, ModelDebugName name) {
        QuadCollection[][][] parts = new QuadCollection[CableType.values().length][CablePart.values().length][rotations.length];
        for (CableType type : CableType.values()) {
            for (CablePart part : CablePart.values()) {
                ResolvedModel model = baker.getModel(id(type, part));
                for (int i = 0; i < rotations.length; i++) {
                    parts[type.ordinal()][part.ordinal()][i] = model.bakeTopGeometry(model.getTopTextureSlots(),
                            baker, BlockModelRotation.get(rotations[i]));
                }
            }
        }
        return new CableModels(parts);
    }

    @Override
    public void resolveDependencies(Resolver resolver) {
        for (CableType type : CableType.values()) {
            for (CablePart part : CablePart.values()) {
                resolver.markDependency(id(type, part));
            }
        }
    }

    private static Identifier id(CableType type, CablePart part) {
        return Bittermelon.identifier("cable/" + type.name().toLowerCase() + "_" + part.name().toLowerCase());
    }
}
