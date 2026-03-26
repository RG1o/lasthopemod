package name.modid;

import net.fabricmc.fabric.api.event.player.AttackBlockCallback;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.ItemStack;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.network.chat.Component;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public class InspectStick {
    private static final Map<UUID, Boolean> IS_ACTIVE = new HashMap<>();
    private static final Map<UUID, Long> COOLDOWNS = new HashMap<>();
    private static int tickCounter = 0;
    private static final int TICK_INTERVAL = 5;

    public static void register() {
        ServerTickEvents.END_SERVER_TICK.register(server -> {
            tickCounter++;
            if (tickCounter < TICK_INTERVAL) return;
            tickCounter = 0;

            for (ServerPlayer player : server.getPlayerList().getPlayers()) {
                UUID uuid = player.getUUID();
                boolean holdsStick = isInspectStick(player.getMainHandItem());
                boolean currentlyActive = IS_ACTIVE.getOrDefault(uuid, false);

                if (holdsStick && !currentlyActive) {
                    executeLedgerCommand(player, true);
                    IS_ACTIVE.put(uuid, true);
                } else if (!holdsStick && currentlyActive) {
                    executeLedgerCommand(player, false);
                    IS_ACTIVE.put(uuid, false);
                }
            }
        });

        AttackBlockCallback.EVENT.register((player, world, hand, pos, direction) -> {
            if (isInspectStick(player.getItemInHand(hand))) {
                return handleInspection(player, world, pos);
            }
            return InteractionResult.PASS;
        });

        UseBlockCallback.EVENT.register((player, world, hand, hitResult) -> {
            if (isInspectStick(player.getItemInHand(hand))) {
                return handleInspection(player, world, hitResult.getBlockPos());
            }
            return InteractionResult.PASS;
        });
    }

    private static InteractionResult handleInspection(net.minecraft.world.entity.player.Player player, net.minecraft.world.level.Level world, net.minecraft.core.BlockPos pos) {
        if (!world.isClientSide() && player instanceof ServerPlayer serverPlayer) {
            long time = System.currentTimeMillis();
            if (COOLDOWNS.getOrDefault(player.getUUID(), 0L) + 200 > time) return InteractionResult.PASS;
            COOLDOWNS.put(player.getUUID(), time);

            world.playSound(null, pos, SoundEvents.EXPERIENCE_ORB_PICKUP, SoundSource.PLAYERS, 0.5f, 1.2f);
        }
        return InteractionResult.PASS;
    }

    private static boolean isInspectStick(ItemStack stack) {
        return stack.is(LastHope.INSPECT_STICK);
    }

    private static void executeLedgerCommand(ServerPlayer player, boolean enable) {
        net.minecraft.server.MinecraftServer server = player.level().getServer();
        if (server != null) {
            net.minecraft.commands.CommandSourceStack source = server.createCommandSourceStack()
                    .withEntity(player)
                    .withPermission(4);
            server.getCommands().performPrefixedCommand(source, "ledger inspect");
        }
    }


}