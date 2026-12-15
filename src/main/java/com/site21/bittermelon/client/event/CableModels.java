package com.site21.bittermelon.client.event;

import com.site21.bittermelon.common.systems.cable.CableType;
import net.minecraft.client.resources.model.geometry.QuadCollection;

public record CableModels(QuadCollection[][][] parts) {
    public QuadCollection get(CableType type, CablePart part, int rotation) {
        return parts[type.ordinal()][part.ordinal()][rotation];
    }
}
