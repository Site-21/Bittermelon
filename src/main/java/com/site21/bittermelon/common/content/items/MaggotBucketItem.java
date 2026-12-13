package com.site21.bittermelon.common.content.items;

import com.site21.bittermelon.common.content.entities.maggot.Maggot;
import com.site21.bittermelon.init.neoforge.BitterEntities;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.stats.Stats;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUtils;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.phys.Vec3;

public class MaggotBucketItem extends Item {
    public MaggotBucketItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        if (!(context.getLevel() instanceof ServerLevel level)) return InteractionResult.SUCCESS;
        Player player = context.getPlayer();
        Vec3 pos = context.getClickLocation();

        level.playSound(null, context.getClickedPos(), SoundEvents.BUCKET_EMPTY, SoundSource.NEUTRAL, 1.0f, 1.0f);

        RandomSource random = level.getRandom();
        int amount = random.nextInt(10, 20);
        for (int i = 0; i < amount; i++) {
            Maggot maggot = BitterEntities.MAGGOT.get().create(level, EntitySpawnReason.BUCKET);
            if (maggot == null) continue;
            maggot.setPos(
                    pos.x + Mth.nextFloat(random, -0.5f, 0.5f),
                    pos.y + 0.5 + random.nextFloat() * 0.1f,
                    pos.z + Mth.nextFloat(random, -0.5f, 0.5f)
            );
            level.addFreshEntity(maggot);
        }
        level.gameEvent(player, GameEvent.ENTITY_PLACE, pos);

        if (player != null && !player.getAbilities().instabuild) {
            player.awardStat(Stats.ITEM_USED.get(this));
            player.setItemInHand(context.getHand(),
                    ItemUtils.createFilledResult(context.getItemInHand(), player, new ItemStack(Items.BUCKET)));
        }

        return InteractionResult.SUCCESS;
    }
}
