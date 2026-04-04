package name.modid.sponsor;

import name.modid.LastHope;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

/**
 * Централізована перевірка прав спонсора.
 * Використовуйте цей клас замість хардкодного `return true` в усіх менеджерах.
 */
public class SponsorChecker {

    /**
     * Перевіряє, чи є гравець активним спонсором (або адміном з permission >= 2).
     */
    public static boolean isSponsor(ServerPlayer player) {
        // Адміни мають доступ до всіх функцій
        if (player.hasPermissions(2)) return true;
        return LastHope.SPONSOR_MANAGER.isSponsor(player.getName().getString());
    }

    /**
     * Перевіряє і надсилає повідомлення про відмову, якщо не спонсор.
     * @return true якщо доступ є
     */
    public static boolean checkAndNotify(ServerPlayer player) {
        if (isSponsor(player)) return true;
        player.displayClientMessage(
                Component.literal("§cЦя функція тільки для §6[Спонсорів]§c!"),
                true
        );
        return false;
    }
}