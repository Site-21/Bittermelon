package com.site21.bittermelon.client.event;

import com.mojang.math.OctahedralGroup;
import com.mojang.math.Quadrant;
import com.mojang.math.Transformation;
import com.site21.bittermelon.Bittermelon;
import com.site21.bittermelon.common.systems.cable.CableType;
import net.minecraft.client.renderer.block.dispatch.BlockModelRotation;
import net.minecraft.client.renderer.block.dispatch.ModelState;
import net.minecraft.client.resources.model.ModelBaker;
import net.minecraft.client.resources.model.ModelDebugName;
import net.minecraft.client.resources.model.ResolvedModel;
import net.minecraft.client.resources.model.geometry.QuadCollection;
import net.minecraft.core.Direction;
import net.minecraft.resources.Identifier;
import net.neoforged.neoforge.client.model.ComposedModelState;
import net.neoforged.neoforge.client.model.standalone.UnbakedStandaloneModel;
import org.joml.Vector3f;

public class UnbakedCableModels implements UnbakedStandaloneModel<CableModels> {
    OctahedralGroup[] FACES = {
            OctahedralGroup.IDENTITY,
            OctahedralGroup.BLOCK_ROT_X_180,
            OctahedralGroup.BLOCK_ROT_X_270,
            OctahedralGroup.BLOCK_ROT_X_90,
            Quadrant.fromXYAngles(Quadrant.R90, Quadrant.R90),
            Quadrant.fromXYAngles(Quadrant.R90, Quadrant.R270)
    };

    @Override
    public CableModels bake(ModelBaker baker, ModelDebugName name) {
        QuadCollection[][][] parts = new QuadCollection[CableType.values().length][29][25];
        for (CableType type : CableType.values()) {
            ResolvedModel dot = baker.getModel(id(type, CablePart.DOT));
            ResolvedModel segment = baker.getModel(id(type, CablePart.SEGMENT));
            for (Direction face : Direction.values()) {
                OctahedralGroup faceRotation = FACES[face.ordinal()];
                float[] OFFSETS = {-7, -3.5f, 0, 3.5f, 7};
                for (int row = 0; row < 5; row++) {
                    for (int col = 0; col < 5; col++) {
                        boolean rowOdd = row % 2 == 1;
                        boolean colOdd = col % 2 == 1;
                        if (rowOdd && colOdd) continue;
                        ResolvedModel model = rowOdd || colOdd ? segment : dot;
                        Transformation offset = translate(OFFSETS[col] / 16f, 0, OFFSETS[row] / 16f);
                        if (colOdd) offset = offset.compose(BlockModelRotation.get(OctahedralGroup.BLOCK_ROT_Y_90).transformation());
                        parts[type.ordinal()][face.ordinal()][row * 5 + col] = bakePart(model, baker, faceRotation, offset);
                    }
                }
            }
        }

        return new CableModels(parts);
    }

    private static QuadCollection bakePart(ResolvedModel model, ModelBaker baker, OctahedralGroup rotation, Transformation transformation) {
        ModelState transformed = new ComposedModelState(BlockModelRotation.get(rotation).withUvLock(), transformation);
        return model.bakeTopGeometry(model.getTopTextureSlots(), baker, transformed);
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

    private static Transformation translate(float x, float y, float z) {
        return new Transformation(new Vector3f(x, y, z), null, null, null);
    }
 }
