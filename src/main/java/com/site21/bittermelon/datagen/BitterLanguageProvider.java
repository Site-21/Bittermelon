package com.site21.bittermelon.datagen;

import com.site21.bittermelon.Bittermelon;
import com.site21.bittermelon.init.neoforge.BitterItems;
import com.site21.bittermelon.init.neoforge.BitterMobEffects;
import net.minecraft.data.PackOutput;
import net.minecraft.world.item.Item;
import net.neoforged.neoforge.common.data.LanguageProvider;
import net.neoforged.neoforge.registries.DeferredHolder;
import org.jetbrains.annotations.NotNull;

import java.util.HashSet;
import java.util.Set;
import java.util.function.Supplier;

import static com.site21.bittermelon.init.neoforge.BitterItems.*;

public class BitterLanguageProvider extends LanguageProvider {
    Set<Item> customItemTranslations = new HashSet<>();

    public BitterLanguageProvider(PackOutput output) {
        super(output, Bittermelon.MOD_ID, "en_us");
    }

    @Override
    protected void addTranslations() {
        addCustomItem(SCP_005,"Skeleton Key");
        addCustomItem(SCP_109, "Canteen");
        addCustomItem(SCP_2398, "Baseball Bat");
        addCustomItem(SCP_018, "Super Ball");
        addCustomItem(SCP_377_1, "Fortune");
        addCustomItem(SCP_377, "La Choy Fortune Cookies");
        addCustomItem(SCP_151, "Ocean Painting");
        addCustomItem(SCP_1079, "Bag of Bubblebath Bonbons");
        addCustomItem(SCP_1079_CANDY, "Bubblegum Scented Bonbon");
        addCustomItem(SCP_815,"A novelty Snake nut can");
        addCustomItem(SCP_815_SNAKE_HAND, "Spring-loaded clothed toy");
        addCustomItem(SCP_5695, "Chocolate Goldfish");
        addCustomItem(BUCKET_OF_MAGGOTS, "Bucket of Maggots");
        customItemTranslations.add(CHALK.get());
        customItemTranslations.add(HIGHLIGHTER.get());
        customItemTranslations.add(CABLE.get());
        customItemTranslations.add(CONDUIT.get());
        customItemTranslations.add(PIPE.get());
        BitterItems.ITEMS.getEntries().forEach(this::addItemTranslation);
        BitterMobEffects.MOB_EFFECTS.getEntries().forEach(effect ->
                addEffect(effect, formatName(effect.getKey().identifier().getPath())));
    }

    private void addCustomItem(@NotNull Supplier<? extends Item> key, String name) {
        customItemTranslations.add(key.get());
        addItem(key, name);
    }

    private void addItemTranslation(@NotNull DeferredHolder<Item, ? extends Item> itemHolder) {
        if (customItemTranslations.contains(itemHolder.get())) {
            return;
        }

        String key = itemHolder.getKey().identifier().getPath();
        String displayName = formatName(key);
        addItem(itemHolder, displayName);
    }

    private @NotNull String formatName(@NotNull String registryName) {
        registryName = registryName.replace("_", " ");

        StringBuilder result = new StringBuilder();
        boolean capitalizeNext = true;

        for (char c : registryName.toCharArray()) {
            if (Character.isWhitespace(c)) {
                capitalizeNext = true;
                result.append(c);
            } else if (capitalizeNext) {
                result.append(Character.toUpperCase(c));
                capitalizeNext = false;
            } else {
                result.append(c);
            }
        }

        return result.toString();
    }
}
