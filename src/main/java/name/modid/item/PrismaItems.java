package name.modid.item;

import eu.pb4.polymer.core.api.item.PolymerItem;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.*;
import net.minecraft.world.InteractionResult;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import xyz.nucleoid.packettweaker.PacketContext;

public class PrismaItems {

    // =========================================================================
    // CrabMeatItem — м'ясо краба (4 їжі, 2.0 насичення)
    // =========================================================================
    public static class CrabMeatItem extends Item implements PolymerItem {
        public static Item INSTANCE;

        public static Item register() {
            ResourceLocation id = ResourceLocation.fromNamespaceAndPath("lasthope", "crab_meat");
            ResourceKey<Item> key = ResourceKey.create(BuiltInRegistries.ITEM.key(), id);
            INSTANCE = Registry.register(BuiltInRegistries.ITEM, key,
                    new CrabMeatItem(new Item.Properties()
                            .setId(key)
                            .component(DataComponents.ITEM_MODEL, id)
                            .food(new FoodProperties.Builder()
                                    .nutrition(4).saturationModifier(2.0f).build())));
            return INSTANCE;
        }

        CrabMeatItem(Properties p) { super(p); }

        @Override
        public @NotNull Item getPolymerItem(ItemStack s, @Nullable PacketContext ctx) {
            return Items.PUMPKIN_PIE;
        }
    }

    // =========================================================================
    // CrabStickItem — крабова паличка (8 їжі, 4.0 насичення)
    // =========================================================================
    public static class CrabStickItem extends Item implements PolymerItem {
        public static Item INSTANCE;

        public static Item register() {
            ResourceLocation id = ResourceLocation.fromNamespaceAndPath("lasthope", "crab_stick");
            ResourceKey<Item> key = ResourceKey.create(BuiltInRegistries.ITEM.key(), id);
            INSTANCE = Registry.register(BuiltInRegistries.ITEM, key,
                    new CrabStickItem(new Item.Properties()
                            .setId(key)
                            .component(DataComponents.ITEM_MODEL, id)
                            .food(new FoodProperties.Builder()
                                    .nutrition(8).saturationModifier(4.0f).build())));
            return INSTANCE;
        }

        CrabStickItem(Properties p) { super(p); }

        @Override
        public @NotNull Item getPolymerItem(ItemStack s, @Nullable PacketContext ctx) {
            return Items.PUMPKIN_PIE;
        }
    }

    // =========================================================================
    // JellyItem — желе медузи (5 їжі, 4.0 насичення)
    // =========================================================================
    public static class JellyItem extends Item implements PolymerItem {
        public static Item INSTANCE;

        public static Item register() {
            ResourceLocation id = ResourceLocation.fromNamespaceAndPath("lasthope", "jelly");
            ResourceKey<Item> key = ResourceKey.create(BuiltInRegistries.ITEM.key(), id);
            INSTANCE = Registry.register(BuiltInRegistries.ITEM, key,
                    new JellyItem(new Item.Properties()
                            .setId(key)
                            .component(DataComponents.ITEM_MODEL, id)
                            .food(new FoodProperties.Builder()
                                    .nutrition(5).saturationModifier(4.0f).build())));
            return INSTANCE;
        }

        JellyItem(Properties p) { super(p); }

        @Override
        public @NotNull Item getPolymerItem(ItemStack s, @Nullable PacketContext ctx) {
            return Items.POISONOUS_POTATO;
        }
    }

    // =========================================================================
    // CrabClawItem — клішня краба (інструмент, max_stack 1)
    // =========================================================================
    public static class CrabClawItem extends Item implements PolymerItem {
        public static Item INSTANCE;

        public static Item register() {
            ResourceLocation id = ResourceLocation.fromNamespaceAndPath("lasthope", "crab_claw");
            ResourceKey<Item> key = ResourceKey.create(BuiltInRegistries.ITEM.key(), id);
            INSTANCE = Registry.register(BuiltInRegistries.ITEM, key,
                    new CrabClawItem(new Item.Properties()
                            .setId(key)
                            .component(DataComponents.ITEM_MODEL, id)
                            .stacksTo(1)));
            return INSTANCE;
        }

        CrabClawItem(Properties p) { super(p); }

        @Override
        public @NotNull Item getPolymerItem(ItemStack s, @Nullable PacketContext ctx) {
            return Items.POISONOUS_POTATO;
        }
    }

    // =========================================================================
    // GlowTorchItem — факел що світиться під водою
    // При розміщенні: ItemDisplay з Brightness(15, 15)
    // =========================================================================
    public static class GlowTorchItem extends Item implements PolymerItem {
        public static Item INSTANCE;

        public static Item register() {
            ResourceLocation id = ResourceLocation.fromNamespaceAndPath("lasthope", "glow_torch");
            ResourceKey<Item> key = ResourceKey.create(BuiltInRegistries.ITEM.key(), id);
            INSTANCE = Registry.register(BuiltInRegistries.ITEM, key,
                    new GlowTorchItem(new Item.Properties()
                            .setId(key)
                            .component(DataComponents.ITEM_MODEL, id)
                            .stacksTo(64)));
            return INSTANCE;
        }

        GlowTorchItem(Properties p) { super(p); }

        @Override
        public InteractionResult useOn(net.minecraft.world.item.context.UseOnContext ctx) {
            if (ctx.getLevel().isClientSide()) return InteractionResult.SUCCESS;

            net.minecraft.server.level.ServerLevel serverLevel =
                    (net.minecraft.server.level.ServerLevel) ctx.getLevel();
            net.minecraft.core.BlockPos placePos =
                    ctx.getClickedPos().relative(ctx.getClickedFace());

            placeGlowTorch(serverLevel, placePos);

            if (ctx.getPlayer() != null && !ctx.getPlayer().isCreative())
                ctx.getItemInHand().shrink(1);

            return InteractionResult.CONSUME;
        }

        private static void placeGlowTorch(net.minecraft.server.level.ServerLevel level,
                                           net.minecraft.core.BlockPos pos) {
            net.minecraft.world.entity.Display.ItemDisplay display =
                    new net.minecraft.world.entity.Display.ItemDisplay(
                            net.minecraft.world.entity.EntityType.ITEM_DISPLAY, level);

            ItemStack stack = new ItemStack(Items.TORCH);
            stack.set(DataComponents.ITEM_MODEL,
                    ResourceLocation.fromNamespaceAndPath("lasthope", "glow_torch"));

            display.setPos(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5);
            display.setItemStack(stack);
            display.setItemTransform(net.minecraft.world.item.ItemDisplayContext.FIXED);
            display.setTransformation(new com.mojang.math.Transformation(
                    new org.joml.Vector3f(0, 0, 0),
                    new org.joml.Quaternionf(0, 0, 0, 1),
                    new org.joml.Vector3f(1.001f, 1.001f, 1.001f),
                    new org.joml.Quaternionf(0, 0, 0, 1)
            ));
            // Brightness sky:15, block:15 — світиться під водою
            display.setBrightnessOverride(new net.minecraft.util.Brightness(15, 15));
            display.setShadowRadius(0f);

            // Тег для видалення при зламуванні (якщо потрібно)
            display.addTag("lasthope_glow_torch_at_" + pos.toShortString());

            level.addFreshEntity(display);
        }

        @Override
        public @NotNull Item getPolymerItem(ItemStack s, @Nullable PacketContext ctx) {
            return Items.TORCH;
        }
    }
}