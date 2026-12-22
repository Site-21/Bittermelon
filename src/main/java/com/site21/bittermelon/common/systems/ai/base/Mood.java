package com.site21.bittermelon.common.systems.ai.base;

import com.mojang.serialization.Codec;
import com.site21.bittermelon.init.neoforge.BitterAttachmentTypes;
import net.minecraft.world.entity.Entity;

import java.util.EnumMap;
import java.util.Map;

public class Mood {
    public static final Codec<Mood> CODEC;
    private final Map<Moodlet, MoodletInstance> moodlets = new EnumMap<>(Moodlet.class);

    public void add(Moodlet moodlet, long gameTime) {
        moodlets.merge(moodlet, new MoodletInstance(moodlet, gameTime, 1), MoodletInstance::merge);
    }

    public void remove(Moodlet moodlet) {
        moodlets.remove(moodlet);
    }

    public int getMoodletMood(long gameTime) {
        int mood = 0;

        var it = moodlets.entrySet().iterator();
        while (it.hasNext()) {
            var entry = it.next();
            if (entry.getValue().isExpired(gameTime)) {
                it.remove();
                continue;
            }

            mood += entry.getKey().modifier * entry.getValue().stack();
        }

        return mood;
    }

    public static boolean hasMood(Entity entity) {
        return entity.hasData(BitterAttachmentTypes.MOOD.get());
    }

    public static int getMoodletMood(Entity entity, long gameTime) {
        if (!hasMood(entity)) return 0;
        return entity.getData(BitterAttachmentTypes.MOOD.get()).getMoodletMood(gameTime);
    }

    public static int getMood(Entity entity, long gameTime) {
        int mood = getMoodletMood(entity, gameTime);
        if (Needs.hasNeed(entity)) {
            mood += entity.getData(BitterAttachmentTypes.NEEDS.get()).getNeedsMood();
        }
        return mood;
    }

    public static void addMoodlet(Entity entity, Moodlet moodlet, long gameTime) {
        entity.getData(BitterAttachmentTypes.MOOD.get()).add(moodlet, gameTime);
    }

    static {
        CODEC = Codec.unboundedMap(Moodlet.CODEC, MoodletInstance.CODEC).xmap(
            map -> {
                Mood mood = new Mood();
                mood.moodlets.putAll(map);
                return mood;
            },
            mood -> mood.moodlets
        );
    }
}
