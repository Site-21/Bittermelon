package com.site21.bittermelon.common.systems.cable.client;

import com.site21.bittermelon.common.systems.cable.CableStyle;
import com.site21.bittermelon.common.systems.cable.CableType;
import net.minecraft.client.resources.model.geometry.QuadCollection;
import net.minecraft.core.Direction;

public record CableModels(QuadCollection[][][][] parts) {
    public QuadCollection get(CableType type, CableStyle style, Direction face, int slot) {
        return parts[type.ordinal()][style.ordinal()][face.ordinal()][slot];
    }
}
