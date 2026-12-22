package com.site21.bittermelon.common.systems.ai.base;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.site21.bittermelon.common.systems.character.Character;
import com.site21.bittermelon.common.systems.character.CharacterUtil;
import com.site21.bittermelon.init.neoforge.BitterAttachmentTypes;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;

import java.util.*;

public class Opinions {
    public static final Codec<Opinions> CODEC;
    private static final int MAX_OPINIONS = 64;
    private final Map<OpinionSubject, OpinionValue> opinions;

    public Opinions(Map<OpinionSubject, OpinionValue> opinions) {
        this.opinions = new HashMap<>(opinions);
    }

    public Opinions() {
        this(new HashMap<>());
    }

    public OpinionValue get(OpinionSubject subject) {
        return opinions.getOrDefault(subject, OpinionValue.NEUTRAL);
    }

    public void adjust(OpinionSubject subject, float trustAmount, float respectAmount) {
        opinions.compute(subject, (_, existing) -> {
            float currentTrust = existing != null ? existing.trust() : 0.5f;
            float currentRespect = existing != null ? existing.respect() : 0.5f;

            float newTrust = getTrust(currentTrust, trustAmount);
            float newRespect = getRespect(currentRespect, respectAmount);

            return new OpinionValue(newTrust, newRespect);
        });
        if (opinions.size() > MAX_OPINIONS) {
            forgetWeakestExcept(subject);
        }
    }

    private void forgetWeakestExcept(OpinionSubject subject) {
        OpinionSubject weakest = null;
        float lowestStrength = Float.MAX_VALUE;
        for (var entry : opinions.entrySet()) {
            float strength = entry.getValue().strength();
            if (strength < lowestStrength && !entry.getKey().equals(subject)) {
                weakest = entry.getKey();
                lowestStrength = strength;
            }
        }
        opinions.remove(weakest);
    }

    public void reactToDamage(DamageSource source, float amount) {
        if (source.getEntity() != null) {
            if (!source.isDirect()) {
                Entity causing = source.getEntity();
                adjust(OpinionSubject.of(causing.getType()), -amount / 2, -amount / 2);
                if (CharacterUtil.getCharacter(causing) instanceof Character character) {
                    adjust(OpinionSubject.of(character.getId()), -amount, -amount);
                }
            }

            ItemStack weapon = source.getWeaponItem();
            if (weapon != null && !weapon.isEmpty()) {
                adjust(OpinionSubject.of(weapon.getItem()), -amount / 2, -amount / 2);
            }

            Entity direct = source.getDirectEntity();
            adjust(OpinionSubject.of(direct.getType()), -amount / 2, -amount / 2);
            if (CharacterUtil.getCharacter(direct) instanceof Character character) {
                adjust(OpinionSubject.of(character.getId()), -amount, -amount);
            }
        }
    }

    private float getTrust(float currentTrust, float amount) {
        float target = amount > 0 ? 1f : -1f;
        float change = Math.min(Math.abs(amount) * 0.1f, 0.3f);
        return Mth.lerp(change, currentTrust, target);
    }

    private float getRespect(float currentRespect, float amount) {
        float delta = Mth.clamp(amount * 0.15f, -0.6f, 0.6f);
        float headroom = delta > 0 ? (1f - currentRespect) : (1f + currentRespect);
        return currentRespect + delta * headroom;
    }

    private List<Entry> toEntries() {
        List<Entry> entries = new ArrayList<>(opinions.size());
        for (var entry : opinions.entrySet()) {
            entries.add(new Entry(entry.getKey(), entry.getValue()));
        }
        return entries;
    }

    private static Opinions fromEntries(List<Entry> entries) {
        Opinions result = new Opinions();
        for (Entry entry : entries) {
            result.opinions.put(entry.subject(), entry.value());
        }
        return result;
    }

    public static Opinions getOrCreate(Entity entity) {
        return entity.getData(BitterAttachmentTypes.OPINIONS.get());
    }

    static {
        CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Entry.CODEC.listOf().fieldOf("opinions").forGetter(Opinions::toEntries)
        ).apply(instance, Opinions::fromEntries));
    }

    private record Entry(OpinionSubject subject, OpinionValue value) {
        static final Codec<Entry> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            OpinionSubject.CODEC.fieldOf("subject").forGetter(Entry::subject),
            OpinionValue.CODEC.fieldOf("value").forGetter(Entry::value)
        ).apply(instance, Entry::new));
    }
}
