package name.modid;

import net.fabricmc.fabric.api.event.player.UseEntityCallback;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import java.util.concurrent.ConcurrentHashMap;
import java.util.UUID;

public class PlayerClickRegistry {
    public static final ConcurrentHashMap<UUID, Long> hideHudUntil = new ConcurrentHashMap<>();

    public static void register() {
        UseEntityCallback.EVENT.register((player, world, hand, entity, hitResult) -> {
            if (!world.isClientSide() && hand == InteractionHand.MAIN_HAND && player.isCrouching()) {
                if (entity instanceof Player targetPlayer) {
                    String name = targetPlayer.getName().getString();

                    // Ігноруємо, якщо гравець невидимий
                    if (targetPlayer.isInvisible()) {
                        return InteractionResult.PASS;
                    }


                    if (CompassHud.CONFIG.getHiddenNicks().contains(name)) {
                        return InteractionResult.PASS;
                    }

                    // ВИКЛЮЧЕННЯ: Якщо у гравця в руках мотузка, не показувати імя
                    ItemStack mainHand = player.getMainHandItem();
                    ItemStack offHand = player.getOffhandItem();

                    if (isRope(mainHand) || isRope(offHand)) {
                        // Блокуємо показ імена гравця та HUD
                        hideHudUntil.put(player.getUUID(), System.currentTimeMillis() + 3000);
                        return InteractionResult.PASS;
                    }

                    // Отримуємо ім'я та фарбуємо в DARK_PURPLE
                    var message = Component.literal(name).withStyle(CompassHud.CONFIG.getNameFormatting());

                    // Виводимо в Action Bar
                    player.displayClientMessage(message, true);

                    // Блокуємо HUD/Компас на 3 секунди
                    hideHudUntil.put(player.getUUID(), System.currentTimeMillis() + 3000);

                    return InteractionResult.SUCCESS;
                }
            }
            return InteractionResult.PASS;
        });
    }

    public static boolean isHudHidden(UUID playerUUID) {
        Long time = hideHudUntil.get(playerUUID);
        if (time == null) return false;

        if (System.currentTimeMillis() > time) {
            hideHudUntil.remove(playerUUID);
            return false;
        }
        return true;
    }

    /**
     * Перевіряємо чи предмет - мотузка
     */
    private static boolean isRope(ItemStack stack) {
        if (stack.isEmpty()) return false;
        String itemId = stack.getItem().getDescriptionId();
        return itemId.contains("rope");
    }
}