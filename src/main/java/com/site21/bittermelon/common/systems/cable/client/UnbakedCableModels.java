package com.site21.bittermelon.common.systems.cable.client;

import com.mojang.math.OctahedralGroup;
import com.mojang.math.Quadrant;
import com.mojang.math.Transformation;
import com.site21.bittermelon.Bittermelon;
import com.site21.bittermelon.common.systems.cable.CableStyle;
import com.site21.bittermelon.common.systems.cable.CableType;
import net.minecraft.client.model.geom.builders.UVPair;
import net.minecraft.client.renderer.block.dispatch.BlockModelRotation;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.renderer.block.dispatch.ModelState;
import net.minecraft.client.resources.model.ModelBaker;
import net.minecraft.client.resources.model.ModelDebugName;
import net.minecraft.client.resources.model.ResolvedModel;
import net.minecraft.client.resources.model.geometry.BakedQuad;
import net.minecraft.client.resources.model.geometry.QuadCollection;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.resources.Identifier;
import net.neoforged.neoforge.client.model.ComposedModelState;
import net.neoforged.neoforge.client.model.standalone.UnbakedStandaloneModel;
import org.joml.Vector3f;
import org.joml.Vector3fc;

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
        QuadCollection[][][][] parts = new QuadCollection[CableType.values().length][CableStyle.values().length][29][25];
        for (CableType type : CableType.values()) {
            for (CableStyle style : CableStyle.values()) {
                ResolvedModel dot = baker.getModel(id(type, CablePart.DOT, style));
                ResolvedModel segment = baker.getModel(id(type, CablePart.SEGMENT, style));
                for (Direction face : Direction.values()) {
                    OctahedralGroup faceRotation = FACES[face.ordinal()];
                    float[] offsets = type.offsets;
                    for (int row = 0; row < 5; row++) {
                        for (int col = 0; col < 5; col++) {
                            boolean rowOdd = row % 2 == 1;
                            boolean colOdd = col % 2 == 1;
                            if (rowOdd && colOdd) continue;
                            ResolvedModel model = rowOdd || colOdd ? segment : dot;
                            Transformation offset = translate(offsets[col] / 16f, 0, offsets[row] / 16f);
                            if (colOdd)
                                offset = offset.compose(BlockModelRotation.get(OctahedralGroup.BLOCK_ROT_Y_90).transformation());
                            parts[type.ordinal()][style.ordinal()][face.ordinal()][row * 5 + col] = bakePart(model, baker, faceRotation, offset);
                        }
                    }
                }
            }
        }

        return new CableModels(parts);
    }

    private static QuadCollection bakePart(ResolvedModel model, ModelBaker baker, OctahedralGroup rotation, Transformation transformation) {
        ModelState transformed = new ComposedModelState(BlockModelRotation.get(rotation).withUvLock(), transformation);
        QuadCollection baked = model.bakeTopGeometry(model.getTopTextureSlots(), baker, transformed);
        QuadCollection.Builder builder = new QuadCollection.Builder();
        for (BakedQuad quad : baked.getAll()) {
            builder.addUnculledFace(worldAlignUVs(quad));
        }
        return builder.build();
    }

    private static BakedQuad worldAlignUVs(BakedQuad quad) {
        long[] uvs = new long[4];
        TextureAtlasSprite sprite = quad.materialInfo().sprite();
        for (int i = 0; i < 4; i++) {
            Vector3fc pos = quad.position(i);
            float x = Mth.clamp(pos.x(), 0, 1);
            float y = Mth.clamp(pos.y(), 0, 1);
            float z = Mth.clamp(pos.z(), 0, 1);
            float u;
            float v;
            switch (quad.direction()) {
                case DOWN -> {
                    u = x;
                    v = 1 -z;
                }
                case UP -> {
                    u = x;
                    v = z;
                }
                case NORTH -> {
                    u = 1 - x;
                    v = 1 - y;
                }
                case SOUTH -> {
                    u = x;
                    v = 1 - y;
                }
                case WEST -> {
                    u = z;
                    v = 1 - y;
                }
                default -> {
                    u = 1 - z;
                    v = 1 - y;
                }
            }

            uvs[i] = UVPair.pack(sprite.getU(u), sprite.getV(v));
        }

        return new BakedQuad(quad.position0(), quad.position1(), quad.position2(), quad.position3(),
                uvs[0], uvs[1], uvs[2], uvs[3], quad.direction(), quad.materialInfo(), quad.bakedNormals(), quad.bakedColors());
    }

    @Override
    public void resolveDependencies(Resolver resolver) {
        for (CableType type : CableType.values()) {
            for (CablePart part : CablePart.values()) {
                for (CableStyle style : CableStyle.values()) {
                    resolver.markDependency(id(type, part, style));
                }
            }
        }
    }

    private static Identifier id(CableType type, CablePart part, CableStyle style) {
        return Bittermelon.identifier("cable/" + type.name().toLowerCase() + "_" + part.name().toLowerCase() + "_" + style.name().toLowerCase());
    }

    private static Transformation translate(float x, float y, float z) {
        return new Transformation(new Vector3f(x, y, z), null, null, null);
    }
 }
