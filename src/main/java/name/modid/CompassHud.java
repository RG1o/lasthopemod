package name.modid;

import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.ItemLore;

import java.util.*;

public class CompassHud {

    private static final Map<UUID, int[]> lastLoreCoords = new HashMap<>();

    public static void register() {
        CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) -> {
            dispatcher.register(net.minecraft.commands.Commands.literal("lasthopeconfig")
                    .requires(source -> source.hasPermission(2))
                    .executes(context -> {
                        ModConfig.reload();
                        context.getSource().sendSuccess(() ->
                                Component.literal("Конфіг перезавантажено!").withStyle(ChatFormatting.GREEN), true);
                        return 1;
                    })
            );
        });

        ServerTickEvents.END_SERVER_TICK.register(server -> {
            for (var player : server.getPlayerList().getPlayers()) {
                updatePlayer(player);
            }
        });

        ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> {
            UUID uuid = handler.player.getUUID();
            lastLoreCoords.remove(uuid);
            clearAllCompassLore(handler.player);
        });
    }

    private static void updatePlayer(ServerPlayer player) {
        ModConfig config = LastHope.CONFIG;
        if (config == null) return;

        boolean hasInHand = isCompass(player.getMainHandItem()) || isCompass(player.getOffhandItem());
        List<Integer> slots = findCompassSlots(player);

        if (!hasInHand && slots.isEmpty()) return;

        int x = (int) player.getX();
        int y = (int) player.getY();
        int z = (int) player.getZ();

        // HUD — показуємо якщо компас в руці
        if (hasInHand && !PlayerClickRegistry.isHudHidden(player.getUUID())) {
            player.displayClientMessage(buildCoordLine(x, y, z, config), true);
        }

        // LORE — оновлюємо всі компаси в інвентарі якщо координати змінились
        if (!slots.isEmpty()) {
            int[] last = lastLoreCoords.get(player.getUUID());
            boolean changed = last == null || last[0] != x || last[1] != y || last[2] != z;
            if (!changed) return;
            lastLoreCoords.put(player.getUUID(), new int[]{x, y, z});

            String dim = player.level().dimension().location().getPath();
            var coordLine = buildCoordLine(x, y, z, config);
            var dimLine = Component.empty()
                    .append(Component.literal("Вимір: ").withStyle(ChatFormatting.GRAY))
                    .append(Component.literal(dim).withStyle(ChatFormatting.AQUA));

            for (int i : slots) {
                ItemStack stack = player.getInventory().getItem(i);
                if (!isCompass(stack)) continue;

                List<Component> lines = new ArrayList<>();
                lines.add(coordLine);
                lines.add(dimLine);

                var lodestoneTracker = stack.get(DataComponents.LODESTONE_TRACKER);
                if (lodestoneTracker != null) {
                    lodestoneTracker.target().ifPresent(globalPos -> {
                        int tx = globalPos.pos().getX();
                        int ty = globalPos.pos().getY();
                        int tz = globalPos.pos().getZ();
                        String targetDim = globalPos.dimension().location().getPath();

                        lines.add(Component.literal("- - - - - - - -").withStyle(ChatFormatting.DARK_GRAY));
                        lines.add(Component.empty()
                                .append(Component.literal("X: ").withStyle(config.getXFormatting()))
                                .append(Component.literal(String.valueOf(tx)).withStyle(ChatFormatting.WHITE))
                                .append(Component.literal("  Y: ").withStyle(config.getYFormatting()))
                                .append(Component.literal(String.valueOf(ty)).withStyle(ChatFormatting.WHITE))
                                .append(Component.literal("  Z: ").withStyle(config.getZFormatting()))
                                .append(Component.literal(String.valueOf(tz)).withStyle(ChatFormatting.WHITE)));
                        lines.add(Component.empty()
                                .append(Component.literal("Вимір: ").withStyle(ChatFormatting.GRAY))
                                .append(Component.literal(targetDim).withStyle(ChatFormatting.GOLD)));
                    });
                }

                stack.set(DataComponents.LORE, new ItemLore(lines, lines));
            }
        }
    }

    // Щоразу шукаємо заново — без кешу, щоб не пропустити нові компаси
    private static List<Integer> findCompassSlots(ServerPlayer player) {
        List<Integer> list = new ArrayList<>();
        for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
            if (isCompass(player.getInventory().getItem(i))) list.add(i);
        }
        return list;
    }

    private static Component buildCoordLine(int x, int y, int z, ModConfig config) {
        return Component.empty()
                .append(Component.literal("  X: ").withStyle(config.getXFormatting()))
                .append(Component.literal(String.valueOf(x)).withStyle(config.getValueFormatting()))
                .append(Component.literal("  Y: ").withStyle(config.getYFormatting()))
                .append(Component.literal(String.valueOf(y)).withStyle(config.getValueFormatting()))
                .append(Component.literal("  Z: ").withStyle(config.getZFormatting()))
                .append(Component.literal(String.valueOf(z)).withStyle(config.getValueFormatting()));
    }

    private static void clearAllCompassLore(ServerPlayer player) {
        for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
            ItemStack stack = player.getInventory().getItem(i);
            if (isCompass(stack)) stack.remove(DataComponents.LORE);
        }
    }

    private static boolean isCompass(ItemStack stack) {
        return stack.is(Items.COMPASS) || stack.is(Items.RECOVERY_COMPASS);
    }
}