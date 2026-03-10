package name.modid.binding;

import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.fabricmc.fabric.api.event.player.AttackBlockCallback;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.fabricmc.fabric.api.event.player.UseItemCallback;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.fabric.api.event.player.UseEntityCallback;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;

/**
 * Реєстрація евентів для зв'язаних гравців
 */
public class BoundPlayerRestrictions {

    public static void register() {
        // Забороняємо зв'язаним гравцям ломати блоки
        PlayerBlockBreakEvents.BEFORE.register((world, player, pos, state, blockEntity) -> {
            if (RopeBindingLogic.isBound(player)) {
                return false;
            }
            return true;
        });

        // Забороняємо зв'язаним гравцям атакувати блоки
        AttackBlockCallback.EVENT.register((player, world, hand, pos, direction) -> {
            if (RopeBindingLogic.isBound(player)) {
                return InteractionResult.FAIL;
            }
            return InteractionResult.PASS;
        });

        // Забороняємо зв'язаним гравцям атакувати ентіті
        AttackEntityCallback.EVENT.register((player, world, hand, entity, hitResult) -> {
            if (RopeBindingLogic.isBound(player)) {
                return InteractionResult.FAIL;
            }
            return InteractionResult.PASS;
        });

        // Забороняємо зв'язаним гравцям використовувати предмети
        UseItemCallback.EVENT.register((player, world, hand) -> {
            if (RopeBindingLogic.isBound(player)) {
                // Забороняємо використовувати елітри
                if (player.getItemInHand(hand).getItem() == net.minecraft.world.item.Items.ELYTRA) {
                    return InteractionResult.FAIL;
                }
                return InteractionResult.FAIL;
            }
            return InteractionResult.PASS;
        });

        // Забороняємо зв'язаним гравцям використовувати блоки
        UseBlockCallback.EVENT.register((player, world, hand, hitResult) -> {
            if (RopeBindingLogic.isBound(player)) {
                // Перевіряємо умови для самостійного розв'язування:
                // - гравець присідає
                // - дивиться вниз (pitch близько 90 градусів)
                if (player.isShiftKeyDown() && Math.abs(player.getXRot() - 90.0f) < 5.0f) {
                    // Почати процес самостійного розв'язування
                    RopeBindingLogic.startSelfUnbinding(player);
                    return InteractionResult.SUCCESS;
                }
                return InteractionResult.FAIL;
            }
            return InteractionResult.PASS;
        });
    }
}
