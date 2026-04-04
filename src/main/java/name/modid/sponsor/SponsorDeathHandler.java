package name.modid.sponsor;

import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;

public class SponsorDeathHandler {

    public static void register() {
        ServerLivingEntityEvents.AFTER_DEATH.register((entity, damageSource) -> {
            if (entity instanceof ServerPlayer player) {
                if (SponsorChecker.isSponsor(player)) {
                    sendDeathCoordinates(player);
                }
            }
        });
    }

    private static void sendDeathCoordinates(ServerPlayer player) {
        Vec3 pos = player.position();
        String dimension = player.level().dimension().location().toString();
        int x = (int) pos.x;
        int y = (int) pos.y;
        int z = (int) pos.z;

        player.sendSystemMessage(Component.literal(String.format("""
                §6--- [ Координати смерті ] ---
                §fТвої речі чекають на тебе тут:
                §7• §eСвіт: §b%s
                §7• §eКоординати: §a%d, %d, %d
                §fПоспішай, поки вони не зникли!""",
                dimension, x, y, z
        )));
    }
}