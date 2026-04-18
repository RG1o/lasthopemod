package name.modid.mixin;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Item.class)
public abstract class FoodRestrictionMixin {

    @Inject(method = "finishUsingItem", at = @At("HEAD"), cancellable = true)
    private void lasthope$blockFood(ItemStack stack, Level level, LivingEntity entity, CallbackInfoReturnable<ItemStack> cir) {
        if (!(entity instanceof Player player)) return;
        if (level.isClientSide()) return;
        if (!stack.has(net.minecraft.core.component.DataComponents.FOOD)) return; // тільки їжа

        String id = BuiltInRegistries.ITEM.getKey(stack.getItem()).getPath();

        if (isBlocked(player, id)) {
            cir.setReturnValue(stack);
        }
    }

    @Inject(method = "use", at = @At("HEAD"), cancellable = true)
    private void lasthope$blockFoodStart(Level level, Player player, InteractionHand hand, CallbackInfoReturnable<net.minecraft.world.InteractionResult> cir) {
        if (level.isClientSide()) return;

        ItemStack stack = player.getItemInHand(hand);
        if (!stack.has(net.minecraft.core.component.DataComponents.FOOD)) return; // тільки їжа

        String id = BuiltInRegistries.ITEM.getKey(stack.getItem()).getPath();

        if (isBlocked(player, id)) {
            cir.setReturnValue(net.minecraft.world.InteractionResult.FAIL);
        }
    }

    @Unique
    private boolean isBlocked(Player player, String id) {
        for (String tag : player.getTags()) {
            if (tag.startsWith("food_only_item_")) {
                String allowed = tag.replace("food_only_item_", "");
                if (!id.equals(allowed)) {
                    player.displayClientMessage(Component.literal("§cМожна їсти лише: §e" + allowed), true);
                    return true;
                }
            }
            if (tag.startsWith("food_block_item_")) {
                if (id.equals(tag.replace("food_block_item_", ""))) {
                    player.displayClientMessage(Component.literal("§cЦей предмет для вас заборонений!"), true);
                    return true;
                }
            }
            if (tag.equals("food_type_no_meat") && isMeat(id)) {
                player.displayClientMessage(Component.literal("§cВи не можете їсти м'ясо!"), true);
                return true;
            }
            if (tag.equals("food_type_no_raw") && isRaw(id)) {
                player.displayClientMessage(Component.literal("§cВи не можете їсти сиру їжу!"), true);
                return true;
            }
            if (tag.equals("food_group_potato") && !isPotato(id)) {
                player.displayClientMessage(Component.literal("§cМожна їсти лише картоплю!"), true);
                return true;
            }
            if (tag.equals("food_group_golden") && !isGolden(id)) {
                player.displayClientMessage(Component.literal("§cМожна їсти лише золоту їжу!"), true);
                return true;
            }
        }
        return false;
    }

    @Unique
    private boolean isMeat(String id) {
        return id.contains("beef") || id.contains("porkchop") ||
                id.contains("chicken") || id.contains("mutton") ||
                id.contains("rabbit") || id.contains("rotten_flesh");
    }

    @Unique
    private boolean isRaw(String id) {
        return id.startsWith("raw_") || id.equals("rotten_flesh") ||
                id.equals("spider_eye") || id.equals("poisonous_potato");
    }

    @Unique
    private boolean isPotato(String id) {
        return id.equals("potato") || id.equals("baked_potato") || id.equals("poisonous_potato");
    }

    @Unique
    private boolean isGolden(String id) {
        return id.equals("golden_apple") || id.equals("enchanted_golden_apple") ||
                id.equals("golden_carrot");
    }
}