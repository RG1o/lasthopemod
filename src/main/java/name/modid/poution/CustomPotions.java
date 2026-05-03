package name.modid.poution;

import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.registry.FabricBrewingRecipeRegistryBuilder;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.Potions;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BrewingStandBlockEntity;

import java.lang.reflect.Field;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

public class CustomPotions {

    private static final int MIN_8  = 20 * 60 * 8;
    private static final int MIN_3  = 20 * 60 * 3;
    private static final int SEC_90 = 20 * 90;

    private static final int COLOR_HASTE      = 14270531;
    private static final int COLOR_LUCK       = 5882118;
    private static final int COLOR_DARKNESS   = 2696993;
    private static final int COLOR_WITHER     = 7561558;
    private static final int COLOR_SATURATION = 16262179;

    private static final int BREW_TIME_TICKS = 400;

    private static final Map<BlockPos, Long> BREW_START = new HashMap<>();
    private static final Set<BlockPos> PROCESSED = new HashSet<>();

    private static Field brewTimeField = null;
    static {
        for (Field f : BrewingStandBlockEntity.class.getDeclaredFields()) {
            if (f.getType() == int.class) {
                f.setAccessible(true);
                brewTimeField = f;
                break;
            }
        }
    }

    private static final Set<Block> LUCK_ORES = Set.of(
            Blocks.COAL_ORE,        Blocks.DEEPSLATE_COAL_ORE,
            Blocks.IRON_ORE,        Blocks.DEEPSLATE_IRON_ORE,
            Blocks.GOLD_ORE,        Blocks.DEEPSLATE_GOLD_ORE,
            Blocks.DIAMOND_ORE,     Blocks.DEEPSLATE_DIAMOND_ORE,
            Blocks.EMERALD_ORE,     Blocks.DEEPSLATE_EMERALD_ORE,
            Blocks.LAPIS_ORE,       Blocks.DEEPSLATE_LAPIS_ORE,
            Blocks.REDSTONE_ORE,    Blocks.DEEPSLATE_REDSTONE_ORE,
            Blocks.COPPER_ORE,      Blocks.DEEPSLATE_COPPER_ORE,
            Blocks.NETHER_GOLD_ORE, Blocks.NETHER_QUARTZ_ORE
    );

    private static final Set<Item> CUSTOM_INGREDIENTS = Set.of(
            Items.GOLD_NUGGET, Items.EMERALD, Items.ECHO_SHARD,
            Items.WITHER_ROSE, Items.BEETROOT,
            Items.GLOWSTONE_DUST, Items.REDSTONE,
            Items.GUNPOWDER, Items.DRAGON_BREATH
    );

    public static void register() {
        FabricBrewingRecipeRegistryBuilder.BUILD.register(builder -> {
            // Базові рецепти
            builder.addMix(Potions.SWIFTNESS, Items.GOLD_NUGGET, Potions.SWIFTNESS);
            builder.addMix(Potions.AWKWARD,   Items.EMERALD,     Potions.AWKWARD);
            builder.addMix(Potions.AWKWARD,   Items.ECHO_SHARD,  Potions.AWKWARD);
            builder.addMix(Potions.AWKWARD,   Items.WITHER_ROSE, Potions.AWKWARD);
            builder.addMix(Potions.AWKWARD,   Items.BEETROOT,    Potions.AWKWARD);

            // Редстоун — тільки для квапливості і везіння (анімація)
            builder.addMix(Potions.SWIFTNESS, Items.REDSTONE, Potions.SWIFTNESS);
            builder.addMix(Potions.LUCK,      Items.REDSTONE, Potions.LUCK);

            // Світлопил — для всіх (анімація)
            builder.addMix(Potions.SWIFTNESS, Items.GLOWSTONE_DUST, Potions.SWIFTNESS);
            builder.addMix(Potions.LUCK,      Items.GLOWSTONE_DUST, Potions.LUCK);
            builder.addMix(Potions.AWKWARD,   Items.GLOWSTONE_DUST, Potions.AWKWARD);
        });

        registerBrewingTick();
        registerLuckOreBonus();
        registerSaturationTick();
    }

    private static void setBrewTime(BrewingStandBlockEntity brewing, int value) {
        if (brewTimeField == null) return;
        try {
            brewTimeField.set(brewing, value);
            brewing.setChanged();
        } catch (Exception ignored) {}
    }

    private static int getBrewTime(BrewingStandBlockEntity brewing) {
        if (brewTimeField == null) return 0;
        try {
            return (int) brewTimeField.get(brewing);
        } catch (Exception ignored) {}
        return 0;
    }

    private static void registerBrewingTick() {
        ServerTickEvents.START_SERVER_TICK.register(server -> {
            PROCESSED.clear();

            for (ServerLevel level : server.getAllLevels()) {
                long currentTick = level.getGameTime();

                for (ServerPlayer player : level.players()) {
                    BlockPos playerPos = player.blockPosition();

                    for (int dx = -5; dx <= 5; dx++) {
                        for (int dy = -5; dy <= 5; dy++) {
                            for (int dz = -5; dz <= 5; dz++) {
                                BlockPos pos = playerPos.offset(dx, dy, dz).immutable();
                                if (!PROCESSED.add(pos)) continue;

                                BlockEntity be = level.getBlockEntity(pos);
                                if (!(be instanceof BrewingStandBlockEntity brewing)) continue;

                                ItemStack ingredient = brewing.getItem(3);
                                if (ingredient.isEmpty()) {
                                    BREW_START.remove(pos);
                                    continue;
                                }

                                if (!CUSTOM_INGREDIENTS.contains(ingredient.getItem())) {
                                    BREW_START.remove(pos);
                                    continue;
                                }

                                if (!hasValidBottle(brewing, ingredient)) {
                                    BREW_START.remove(pos);
                                    continue;
                                }

                                if (getBrewTime(brewing) == 0) {
                                    setBrewTime(brewing, BREW_TIME_TICKS);
                                }

                                BREW_START.putIfAbsent(pos, currentTick);
                                long elapsed = currentTick - BREW_START.get(pos);
                                if (elapsed < BREW_TIME_TICKS) continue;

                                boolean brewed = processBrewing(brewing, ingredient);
                                if (brewed) {
                                    BREW_START.remove(pos);
                                    setBrewTime(brewing, 0);
                                }
                            }
                        }
                    }
                }
            }
        });
    }

    private static boolean isAwkward(ItemStack bottle) {
        if (!bottle.is(Items.POTION)) return false;
        PotionContents c = bottle.get(DataComponents.POTION_CONTENTS);
        if (c == null) return false;
        return c.is(Potions.AWKWARD);
    }

    private static boolean isSwiftness(ItemStack bottle) {
        if (!bottle.is(Items.POTION)) return false;
        PotionContents c = bottle.get(DataComponents.POTION_CONTENTS);
        if (c == null) return false;
        return c.is(Potions.SWIFTNESS);
    }

    private static boolean isCustomPotion(PotionContents c) {
        return c.potion().isEmpty() && !c.customEffects().isEmpty();
    }

    private static boolean hasValidBottle(BrewingStandBlockEntity brewing, ItemStack ingredient) {
        for (int i = 0; i < 3; i++) {
            ItemStack bottle = brewing.getItem(i);
            if (!bottle.isEmpty() && canBrew(bottle, ingredient)) return true;
        }
        return false;
    }

    private static boolean canBrew(ItemStack bottle, ItemStack ingredient) {
        PotionContents c = bottle.get(DataComponents.POTION_CONTENTS);
        if (c == null) return false;

        if (ingredient.is(Items.GOLD_NUGGET))  return isSwiftness(bottle);

        if (ingredient.is(Items.EMERALD)     ||
                ingredient.is(Items.ECHO_SHARD)  ||
                ingredient.is(Items.WITHER_ROSE) ||
                ingredient.is(Items.BEETROOT))     return isAwkward(bottle);

        // Редстоун — тільки квапливість і везіння 1 лвл
        if (ingredient.is(Items.REDSTONE))
            return isCustomPotion(c)
                    && c.customEffects().getFirst().getAmplifier() == 0
                    && (c.customEffects().getFirst().getEffect().equals(MobEffects.HASTE)
                    ||  c.customEffects().getFirst().getEffect().equals(MobEffects.LUCK));

        // Світлопил — для всіх кастомних зілей будь-якого рівня
        if (ingredient.is(Items.GLOWSTONE_DUST))
            return isCustomPotion(c);

        if (ingredient.is(Items.GUNPOWDER))
            return bottle.is(Items.POTION) && isCustomPotion(c);

        if (ingredient.is(Items.DRAGON_BREATH))
            return bottle.is(Items.SPLASH_POTION) && isCustomPotion(c);

        return false;
    }

    private static boolean processBrewing(BrewingStandBlockEntity brewing, ItemStack ingredient) {
        boolean brewed = false;

        if (ingredient.is(Items.GOLD_NUGGET)) {
            brewed = tryBrewFromSwiftness(brewing, ingredient,
                    new MobEffectInstance(MobEffects.HASTE, MIN_3, 0), COLOR_HASTE, "Зілля квапливості");

        } else if (ingredient.is(Items.EMERALD)) {
            brewed = tryBrewBase(brewing, ingredient,
                    new MobEffectInstance(MobEffects.LUCK, MIN_3, 0), COLOR_LUCK, "Зілля везіння");

        } else if (ingredient.is(Items.ECHO_SHARD)) {
            brewed = tryBrewBase(brewing, ingredient,
                    new MobEffectInstance(MobEffects.DARKNESS, MIN_3, 0), COLOR_DARKNESS, "Зілля темряви");

        } else if (ingredient.is(Items.WITHER_ROSE)) {
            brewed = tryBrewBase(brewing, ingredient,
                    new MobEffectInstance(MobEffects.WITHER, MIN_3, 0), COLOR_WITHER, "Зілля висушування");

        } else if (ingredient.is(Items.BEETROOT)) {
            brewed = tryBrewBase(brewing, ingredient,
                    new MobEffectInstance(MobEffects.SATURATION, MIN_3, 0), COLOR_SATURATION, "Зілля насиченості");

        } else if (ingredient.is(Items.GLOWSTONE_DUST)) {
            // 1 лвл → підвищуємо до 2 лвл (тільки haste і luck)
            brewed |= tryModify(brewing, ingredient, MobEffects.HASTE, 0,
                    new MobEffectInstance(MobEffects.HASTE, SEC_90, 1), COLOR_HASTE, "Зілля квапливості II");
            brewed |= tryModify(brewing, ingredient, MobEffects.LUCK, 0,
                    new MobEffectInstance(MobEffects.LUCK, SEC_90, 1), COLOR_LUCK, "Зілля везіння II");
            // Решта зілей — підвищуємо до 2 лвл

        } else if (ingredient.is(Items.REDSTONE)) {
            // Тільки квапливість і везіння 1 лвл → 8 хвилин
            brewed |= tryModify(brewing, ingredient, MobEffects.HASTE, 0,
                    new MobEffectInstance(MobEffects.HASTE, MIN_8, 0), COLOR_HASTE, "Зілля квапливості");
            brewed |= tryModify(brewing, ingredient, MobEffects.LUCK, 0,
                    new MobEffectInstance(MobEffects.LUCK, MIN_8, 0), COLOR_LUCK, "Зілля везіння");
            brewed |= tryModify(brewing, ingredient, MobEffects.DARKNESS, 0,
                    new MobEffectInstance(MobEffects.DARKNESS, MIN_8, 1), COLOR_DARKNESS, "Зілля темряви ");
            brewed |= tryModify(brewing, ingredient, MobEffects.WITHER, 0,
                    new MobEffectInstance(MobEffects.WITHER, MIN_8, 1), COLOR_WITHER, "Зілля висушування ");
            brewed |= tryModify(brewing, ingredient, MobEffects.SATURATION, 0,
                    new MobEffectInstance(MobEffects.SATURATION, MIN_8, 1), COLOR_SATURATION, "Зілля насиченості ");
            brewed |= tryModify(brewing, ingredient, MobEffects.HASTE, 1,
                    new MobEffectInstance(MobEffects.HASTE, MIN_8, 0), COLOR_HASTE, "Зілля квапливості");
            brewed |= tryModify(brewing, ingredient, MobEffects.LUCK, 1,
                    new MobEffectInstance(MobEffects.LUCK, MIN_8, 0), COLOR_LUCK, "Зілля везіння");

        } else if (ingredient.is(Items.GUNPOWDER)) {
            brewed = tryConvert(brewing, ingredient, Items.POTION, Items.SPLASH_POTION, "Вибухове {name}");

        } else if (ingredient.is(Items.DRAGON_BREATH)) {
            brewed = tryConvert(brewing, ingredient, Items.SPLASH_POTION, Items.LINGERING_POTION, "Осідле {name}");
        }

        return brewed;
    }

    private static boolean tryBrewFromSwiftness(BrewingStandBlockEntity brewing, ItemStack ingredient,
                                                MobEffectInstance effect, int color, String name) {
        boolean brewed = false;
        for (int i = 0; i < 3; i++) {
            ItemStack bottle = brewing.getItem(i);
            if (!isSwiftness(bottle)) continue;
            brewing.setItem(i, makePotion(Items.POTION, effect, color, name));
            brewed = true;
        }
        if (brewed) ingredient.shrink(1);
        return brewed;
    }

    private static boolean tryBrewBase(BrewingStandBlockEntity brewing, ItemStack ingredient,
                                       MobEffectInstance effect, int color, String name) {
        boolean brewed = false;
        for (int i = 0; i < 3; i++) {
            ItemStack bottle = brewing.getItem(i);
            if (!isAwkward(bottle)) continue;
            brewing.setItem(i, makePotion(Items.POTION, effect, color, name));
            brewed = true;
        }
        if (brewed) ingredient.shrink(1);
        return brewed;
    }

    private static boolean tryModify(BrewingStandBlockEntity brewing, ItemStack ingredient,
                                     net.minecraft.core.Holder<MobEffect> effectType,
                                     int requiredAmplifier,
                                     MobEffectInstance result, int color, String name) {
        boolean brewed = false;
        for (int i = 0; i < 3; i++) {
            ItemStack bottle = brewing.getItem(i);
            if (bottle.isEmpty() || !bottle.is(Items.POTION)) continue;

            PotionContents contents = bottle.get(DataComponents.POTION_CONTENTS);
            if (contents == null) continue;

            boolean hasTargetEffect = false;
            // Iterable не має .stream(), тому використовуємо звичайний цикл
            for (MobEffectInstance effect : contents.getAllEffects()) {
                // У нових версіях методи можуть називатися .getEffect() або .value()
                // та .getAmplifier(), але ми перевіримо актуальні назви:
                if (effect.getEffect().equals(effectType) && effect.getAmplifier() == requiredAmplifier) {
                    hasTargetEffect = true;
                    break;
                }
            }

            if (!hasTargetEffect) continue;

            brewing.setItem(i, makePotion(Items.POTION, result, color, name));
            brewed = true;
        }

        if (brewed) {
            ingredient.shrink(1);
        }
        return brewed;
    }

    private static boolean tryConvert(BrewingStandBlockEntity brewing, ItemStack ingredient,
                                      Item fromItem, Item toItem, String namePattern) {
        boolean brewed = false;
        for (int i = 0; i < 3; i++) {
            ItemStack bottle = brewing.getItem(i);
            if (bottle.isEmpty() || !bottle.is(fromItem)) continue;
            PotionContents contents = bottle.get(DataComponents.POTION_CONTENTS);
            if (contents == null || contents.potion().isPresent() || contents.customEffects().isEmpty()) continue;
            Component oldName = bottle.get(DataComponents.CUSTOM_NAME);
            String baseName = oldName != null ? oldName.getString() : "Зілля";
            baseName = baseName.replace("Вибухове ", "").replace("Осідле ", "");
            ItemStack res = new ItemStack(toItem);
            res.set(DataComponents.POTION_CONTENTS, contents);
            res.set(DataComponents.CUSTOM_NAME,
                    Component.literal(namePattern.replace("{name}", baseName))
                            .withStyle(s -> s.withItalic(false)));
            brewing.setItem(i, res);
            brewed = true;
        }
        if (brewed) ingredient.shrink(1);
        return brewed;
    }

    private static ItemStack makePotion(Item item, MobEffectInstance effect, int color, String name) {
        ItemStack result = new ItemStack(item);
        result.set(DataComponents.POTION_CONTENTS, new PotionContents(
                Optional.empty(),
                Optional.of(color),
                List.of(effect),
                Optional.empty()
        ));
        result.set(DataComponents.CUSTOM_NAME,
                Component.literal(name).withStyle(s -> s.withItalic(false)));
        return result;
    }

    private static void registerLuckOreBonus() {
        PlayerBlockBreakEvents.AFTER.register((world, player, pos, state, blockEntity) -> {
            if (!(world instanceof ServerLevel serverLevel)) return;
            if (!(player instanceof ServerPlayer serverPlayer)) return;
            if (!LUCK_ORES.contains(state.getBlock())) return;
            MobEffectInstance luck = serverPlayer.getEffect(MobEffects.LUCK);
            if (luck == null) return;
            int luckLevel = luck.getAmplifier() + 1;
            for (int i = 0; i < luckLevel; i++) {
                if (serverLevel.random.nextFloat() < 0.4f) {
                    Block.getDrops(state, serverLevel, pos, blockEntity,
                                    serverPlayer, serverPlayer.getMainHandItem())
                            .forEach(drop -> Block.popResource(serverLevel, pos, drop));
                }
            }
        });
    }

    public static boolean isCustomIngredient(ItemStack stack) {
        return CUSTOM_INGREDIENTS.contains(stack.getItem());
    }

    public static boolean hasValidBottlePublic(BrewingStandBlockEntity brewing, ItemStack ingredient) {
        return hasValidBottle(brewing, ingredient);
    }

    private static void registerSaturationTick() {
        ServerTickEvents.START_SERVER_TICK.register(server -> {
            for (ServerLevel level : server.getAllLevels()) {
                for (ServerPlayer player : level.players()) {
                    MobEffectInstance sat = player.getEffect(MobEffects.SATURATION);
                    if (sat == null) continue;
                    int amplifier = sat.getAmplifier();
                    player.getFoodData().eat(0, amplifier + 1);
                }
            }
        });
    }
}
