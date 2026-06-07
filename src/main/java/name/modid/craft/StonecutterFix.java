package name.modid.craft;

import eu.pb4.polymer.core.api.item.PolymerItem;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.inventory.StonecutterMenu;
import net.minecraft.world.item.ItemStack;

public class StonecutterFix {

    public static void register() {
        ServerTickEvents.END_SERVER_TICK.register(StonecutterFix::onTick);
    }

    private static void onTick(MinecraftServer server) {
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            if (player.containerMenu instanceof StonecutterMenu menu) {
                // Слот результату — 1
                ItemStack result = menu.getSlot(1).getItem();
                if (!result.isEmpty() && result.getItem() instanceof PolymerItem polymerItem) {
                    // Polymer сам підміняє при відправці пакету
                    // Але примусово оновлюємо інвентар
                    player.containerMenu.broadcastChanges();
                }
            }
        }
    }
}