package com.site21.bittermelon.common.systems.cable.client;

import com.site21.bittermelon.common.systems.cable.CableSlot;
import com.site21.bittermelon.common.systems.cable.CableStyle;
import com.site21.bittermelon.common.systems.cable.CableType;
import net.minecraft.client.resources.model.geometry.QuadCollection;
import net.minecraft.core.BlockPos;

import java.util.List;

public class CablePlacementRenderState {
    BlockPos pos;
    CableSlot slot;
    CableType type;
    CableStyle style;
    List<QuadCollection> parts;
}
