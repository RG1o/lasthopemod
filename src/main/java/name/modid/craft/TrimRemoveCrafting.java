package name.modid.craft;

import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.minecraft.core.component.DataComponents;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

public class TrimRemoveCrafting {

    public static void register() {
        UseBlockCallback.EVENT.register(TrimRemoveCrafting::onUseBlock);
    }

    private static InteractionResult onUseBlock(Player player, Level world,
                                                InteractionHand hand, BlockHitResult hit) {
        if (world.isClientSide() || hand != InteractionHand.MAIN_HAND) {
            return InteractionResult.PASS;
        }

        BlockState state = world.getBlockState(hit.getBlockPos());
        if (!state.is(Blocks.SMITHING_TABLE)) {
            return InteractionResult.PASS;
        }

        ItemStack mainHand = player.getItemInHand(InteractionHand.MAIN_HAND);
        ItemStack offHand  = player.getItemInHand(InteractionHand.OFF_HAND);

        // ── РЕЦЕПТ 1: Броня з трімом + Алмазна сокира ──
        if (isArmorWithTrim(mainHand) && isAxe(offHand)) {
            if (world instanceof net.minecraft.server.level.ServerLevel serverLevel &&
                    player instanceof net.minecraft.server.level.ServerPlayer serverPlayer) {

                ItemStack result = mainHand.copy();
                result.remove(DataComponents.TRIM);
                result.hurtAndBreak(1, serverLevel, serverPlayer, stack -> {});
                player.setItemInHand(InteractionHand.MAIN_HAND, result);

                offHand.hurtAndBreak(1, serverLevel, serverPlayer, stack -> {});

                world.playSound(null, hit.getBlockPos(),
                        SoundEvents.SMITHING_TABLE_USE, SoundSource.BLOCKS, 1.0f, 1.2f);

                return InteractionResult.SUCCESS;
            }
        }
        // ── РЕЦЕПТ 2: Еліtra + Подих дракона ──
        if (isElytraWithTrim(mainHand) && offHand.is(Items.DRAGON_BREATH)) {
            if (world instanceof net.minecraft.server.level.ServerLevel serverLevel &&
                    player instanceof net.minecraft.server.level.ServerPlayer serverPlayer) {

                ItemStack result = mainHand.copy();
                result.remove(DataComponents.TRIM);
                result.hurtAndBreak(1, serverLevel, serverPlayer, stack -> {});
                player.setItemInHand(InteractionHand.MAIN_HAND, result);

                offHand.shrink(1);

                world.playSound(null, hit.getBlockPos(),
                        SoundEvents.DRAGON_FIREBALL_EXPLODE, SoundSource.BLOCKS, 0.5f, 1.5f);

                return InteractionResult.SUCCESS;
            }
        }

        return InteractionResult.PASS;
    }

    private static boolean isArmorWithTrim(ItemStack stack) {
        if (stack.isEmpty()) return false;
        // Перевіряємо що це броня і є трім
        return stack.has(DataComponents.TRIM) && isArmor(stack);
    }

    private static boolean isElytraWithTrim(ItemStack stack) {
        if (stack.isEmpty()) return false;
        return stack.is(Items.ELYTRA) && stack.has(DataComponents.TRIM);
    }

    private static boolean isArmor(ItemStack stack) {
        return stack.is(Items.LEATHER_HELMET)       || stack.is(Items.LEATHER_CHESTPLATE)    ||
                stack.is(Items.LEATHER_LEGGINGS)    || stack.is(Items.LEATHER_BOOTS)         ||
                stack.is(Items.CHAINMAIL_HELMET)    || stack.is(Items.CHAINMAIL_CHESTPLATE)  ||
                stack.is(Items.CHAINMAIL_LEGGINGS)  || stack.is(Items.CHAINMAIL_BOOTS)       ||
                stack.is(Items.IRON_HELMET)         || stack.is(Items.IRON_CHESTPLATE)       ||
                stack.is(Items.IRON_LEGGINGS)       || stack.is(Items.IRON_BOOTS)            ||
                stack.is(Items.GOLDEN_HELMET)       || stack.is(Items.GOLDEN_CHESTPLATE)     ||
                stack.is(Items.GOLDEN_LEGGINGS)     || stack.is(Items.GOLDEN_BOOTS)          ||
                stack.is(Items.DIAMOND_HELMET)      || stack.is(Items.DIAMOND_CHESTPLATE)    ||
                stack.is(Items.DIAMOND_LEGGINGS)    || stack.is(Items.DIAMOND_BOOTS)         ||
                stack.is(Items.NETHERITE_HELMET)    || stack.is(Items.NETHERITE_CHESTPLATE)  ||
                stack.is(Items.NETHERITE_LEGGINGS)  || stack.is(Items.NETHERITE_BOOTS)       ||
                stack.is(Items.TURTLE_HELMET)       || stack.is(Items.COPPER_HELMET)         ||
                stack.is(Items.COPPER_CHESTPLATE)   || stack.is(Items.COPPER_LEGGINGS)       ||
                stack.is(Items.COPPER_BOOTS);
    }

    private static boolean isAxe(ItemStack stack) {
        return stack.is(Items.WOODEN_AXE)   || stack.is(Items.STONE_AXE)    ||
                stack.is(Items.IRON_AXE)     || stack.is(Items.GOLDEN_AXE)   ||
                stack.is(Items.DIAMOND_AXE)  || stack.is(Items.NETHERITE_AXE)||
                stack.is(Items.COPPER_AXE);
    }
}