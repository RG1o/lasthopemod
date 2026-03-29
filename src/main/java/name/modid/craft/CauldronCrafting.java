package name.modid.craft;

import name.modid.LastHope;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LayeredCauldronBlock;
import net.minecraft.world.level.block.state.BlockState;

public class CauldronCrafting {

    public static void register() {
        UseBlockCallback.EVENT.register((player, world, hand, hitResult) -> {
            if (world.isClientSide() || hand != InteractionHand.MAIN_HAND) {
                return InteractionResult.PASS;
            }

            ItemStack stack = player.getItemInHand(hand);
            BlockState state = world.getBlockState(hitResult.getBlockPos());

            // Перевірка: Пшениця + Казан з водою
            if (stack.is(Items.WHEAT) && state.is(Blocks.WATER_CAULDRON)) {
                int waterLevel = state.getValue(LayeredCauldronBlock.LEVEL);

                if (waterLevel > 0) {
                    stack.shrink(1);

                    ItemStack dough = new ItemStack(LastHope.WHEAT_DOUGH);
                    if (!player.getInventory().add(dough)) {
                        player.drop(dough, false);
                    }

                    // Зменшуємо рівень води
                    LayeredCauldronBlock.lowerFillLevel(state, world, hitResult.getBlockPos());

                    // Ефекти
                    world.playSound(null, hitResult.getBlockPos(),
                            SoundEvents.GENERIC_SPLASH, SoundSource.BLOCKS, 1.0f, 1.0f);

                    return InteractionResult.SUCCESS;
                }
            }
            return InteractionResult.PASS;
        });
    }
}