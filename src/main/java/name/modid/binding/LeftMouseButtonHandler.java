package name.modid.binding;

import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;

/**
 * Обробляє утримання ЛКМ для зв'язаних гравців
 * Працює повністю на сервері без потреби у клієнті
 */
public class LeftMouseButtonHandler {

    public static void register() {
        // Обробка натиску ЛКМ на сутностей
        AttackEntityCallback.EVENT.register((player, world, hand, entity, hitResult) -> {
            // Логіка обробки тепер у BoundPlayerClickHandler
            return InteractionResult.PASS;
        });
    }

    /**
     * Викликається щоб визначити, чи гравець все ще утримує ЛКМ
     * Ця логіка виконується кожен тік на сервері
     */
    public static void checkIfPlayerIsAttacking(Player player) {
        if (RopeBindingLogic.isBound(player)) {
            // Перевіряємо чи гравець утримує ЛКМ через BoundPlayerClickHandler
            if (BoundPlayerClickHandler.isPlayerHoldingClick(player)) {
                // Гравець утримує ЛКМ - розривання продовжується через updateBreakProgress
            } else {
                // Гравець випустив ЛКМ
                RopeBindingLogic.onLeftMouseUp(player);
            }
        }
    }
}


