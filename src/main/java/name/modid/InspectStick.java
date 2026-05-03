package name.modid;

import com.github.quiltservertools.ledger.Ledger;
import com.github.quiltservertools.ledger.actionutils.ActionSearchParams;
import com.github.quiltservertools.ledger.actionutils.SearchResults;
import com.github.quiltservertools.ledger.actions.ActionType;
import com.github.quiltservertools.ledger.utility.Negatable;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.player.AttackBlockCallback;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.fabric.api.event.player.UseEntityCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.HoverEvent;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.levelgen.structure.BoundingBox;

import java.util.*;

public class InspectStick {
    private static final Map<UUID, Boolean> IS_ACTIVE    = new HashMap<>();
    private static final Map<UUID, Long>    COOLDOWNS    = new HashMap<>();
    private static final Map<UUID, Long>    LAST_USE     = new HashMap<>();
    private static final Map<UUID, Integer> DURABILITY   = new HashMap<>();
    private static final Map<UUID, ActionSearchParams> LAST_PARAMS   = new HashMap<>();
    private static final Map<UUID, Integer> CURRENT_PAGE = new HashMap<>();
    private static final Map<UUID, Integer> TOTAL_PAGES  = new HashMap<>();

    private static final long COOLDOWN_MS    = 20_000L;
    private static final long INTERACT_MS    = 200L;
    private static final int  MAX_DURABILITY = 5;
    private static int tickCounter = 0;

    public static void register() {

        CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) ->
                dispatcher.register(
                        Commands.literal("inspect_page")
                                .requires(source -> true)
                                .then(Commands.argument("page", IntegerArgumentType.integer(1))
                                        .executes(ctx -> {
                                            CommandSourceStack source = ctx.getSource();
                                            ServerPlayer player = source.getPlayerOrException();
                                            int p = IntegerArgumentType.getInteger(ctx, "page");
                                            ActionSearchParams params = LAST_PARAMS.get(player.getUUID());
                                            if (params == null) {
                                                player.displayClientMessage(Component.literal(
                                                        "§cСпочатку клікни по блоку або ентіті."), false);
                                                return 0;
                                            }
                                            CURRENT_PAGE.put(player.getUUID(), p);
                                            Ledger.getApi().searchActions(params, p)
                                                    .thenAcceptAsync(results ->
                                                            source.getServer().execute(() ->
                                                                    handleResults(player, results, p)));
                                            return 1;
                                        }))
                )
        );

        ServerTickEvents.END_SERVER_TICK.register(server -> {
            tickCounter++;
            if (tickCounter < 1) return;
            tickCounter = 0;

            for (ServerPlayer player : server.getPlayerList().getPlayers()) {
                UUID uuid = player.getUUID();
                boolean holdsStick = isInspectStick(player.getMainHandItem());
                boolean currentlyActive = IS_ACTIVE.getOrDefault(uuid, false);

                if (holdsStick && !currentlyActive) {
                    executeLedgerCommand(player);
                    IS_ACTIVE.put(uuid, true);
                } else if (!holdsStick && currentlyActive) {
                    executeLedgerCommand(player);
                    IS_ACTIVE.put(uuid, false);
                }

                if (holdsStick) {
                    ItemStack stack = player.getMainHandItem();
                    int dur = DURABILITY.getOrDefault(uuid, MAX_DURABILITY);

                    stack.set(net.minecraft.core.component.DataComponents.MAX_DAMAGE, MAX_DURABILITY);
                    stack.set(net.minecraft.core.component.DataComponents.DAMAGE, MAX_DURABILITY - dur);

                    long now = System.currentTimeMillis();
                    long coolUntil = COOLDOWNS.getOrDefault(uuid, 0L);
                    if (now < coolUntil) {
                        long sec = (coolUntil - now + 999) / 1000;
                        player.displayClientMessage(Component.literal(
                                "§7Використань: §e" + dur + "§7/§e" + MAX_DURABILITY
                                        + " §8| §cКулдаун: §e" + sec + "с"), true);
                    } else {
                        player.displayClientMessage(Component.literal(
                                "§7Використань: §e" + dur + "§7/§e" + MAX_DURABILITY), true);
                    }
                }
            }
        });

        AttackBlockCallback.EVENT.register((player, world, hand, pos, direction) -> {
            if (!isInspectStick(player.getItemInHand(hand))) return InteractionResult.PASS;
            if (!world.isClientSide() && player instanceof ServerPlayer sp)
                return doInspect(sp, (ServerLevel) world, pos, false);
            return InteractionResult.PASS;
        });

        UseBlockCallback.EVENT.register((player, world, hand, hitResult) -> {
            if (!isInspectStick(player.getItemInHand(hand))) return InteractionResult.PASS;
            if (!world.isClientSide() && player instanceof ServerPlayer sp)
                return doInspect(sp, (ServerLevel) world, hitResult.getBlockPos(), true);
            return InteractionResult.PASS;
        });

        UseEntityCallback.EVENT.register((player, world, hand, entity, hitResult) -> {
            if (!isInspectStick(player.getItemInHand(hand))) return InteractionResult.PASS;
            if (!world.isClientSide() && player instanceof ServerPlayer sp)
                return doInspectEntity(sp, entity);
            return InteractionResult.PASS;
        });
    }

    private static InteractionResult doInspect(ServerPlayer player, ServerLevel world,
                                               BlockPos pos, boolean dropsOnly) {
        UUID uuid = player.getUUID();
        long now  = System.currentTimeMillis();

        if (now < LAST_USE.getOrDefault(uuid, 0L) + INTERACT_MS) return InteractionResult.PASS;
        LAST_USE.put(uuid, now);

        long coolUntil = COOLDOWNS.getOrDefault(uuid, 0L);
        if (now < coolUntil) {
            long sec = (coolUntil - now + 999) / 1000;
            player.displayClientMessage(Component.literal("§cЗачекай ще §e" + sec + "с§c."), true);
            return InteractionResult.FAIL;
        }

        int dur = DURABILITY.getOrDefault(uuid, MAX_DURABILITY);
        int newDur = dur - 1;
        DURABILITY.put(uuid, newDur);

        if (newDur <= 0) {
            player.sendSystemMessage(Component.literal("§cПаличка огляду §4зламалась§c!"));
            player.getMainHandItem().setCount(0);
            executeLedgerCommand(player);
            clearPlayer(uuid);
            return InteractionResult.SUCCESS;
        }

        COOLDOWNS.put(uuid, now + COOLDOWN_MS);

        world.playSound(null, pos.getX() + .5, pos.getY() + .5, pos.getZ() + .5,
                SoundEvents.EXPERIENCE_ORB_PICKUP, SoundSource.PLAYERS, 0.5f, 1.2f);

        ActionSearchParams.Builder builder = new ActionSearchParams.Builder();
        builder.setBounds(BoundingBox.fromCorners(pos, pos));
        if (dropsOnly) {
            Set<Negatable<String>> actions = new HashSet<>();
            actions.add(Negatable.allow("item-drop"));
            actions.add(Negatable.allow("item-pickup"));
            builder.setActions(actions);
        }

        ActionSearchParams params = builder.build();
        LAST_PARAMS.put(uuid, params);
        CURRENT_PAGE.put(uuid, 1);

        String header = dropsOnly
                ? "§8───── §bДропи §7" + pos.getX() + " " + pos.getY() + " " + pos.getZ() + " §8─────"
                : "§8───── §bБлок §7"  + pos.getX() + " " + pos.getY() + " " + pos.getZ() + " §8─────";

        Ledger.getApi().searchActions(params, 1).thenAcceptAsync(results ->
                world.getServer().execute(() -> {
                    player.sendSystemMessage(Component.literal(header));
                    handleResults(player, results, 1);
                }));

        return InteractionResult.SUCCESS;
    }

    private static InteractionResult doInspectEntity(ServerPlayer player, Entity entity) {
        UUID uuid = player.getUUID();
        long now  = System.currentTimeMillis();

        if (now < LAST_USE.getOrDefault(uuid, 0L) + INTERACT_MS) return InteractionResult.PASS;
        LAST_USE.put(uuid, now);

        long coolUntil = COOLDOWNS.getOrDefault(uuid, 0L);
        if (now < coolUntil) {
            long sec = (coolUntil - now + 999) / 1000;
            player.displayClientMessage(Component.literal("§cЗачекай ще §e" + sec + "с§c."), true);
            return InteractionResult.FAIL;
        }

        int dur = DURABILITY.getOrDefault(uuid, MAX_DURABILITY);
        int newDur = dur - 1;
        DURABILITY.put(uuid, newDur);

        if (newDur <= 0) {
            player.sendSystemMessage(Component.literal("§cПаличка огляду §4зламалась§c!"));
            player.getMainHandItem().setCount(0);
            executeLedgerCommand(player);
            clearPlayer(uuid);
            return InteractionResult.SUCCESS;
        }

        COOLDOWNS.put(uuid, now + COOLDOWN_MS);

        player.level().playSound(null, entity.getX(), entity.getY(), entity.getZ(),
                SoundEvents.EXPERIENCE_ORB_PICKUP, SoundSource.PLAYERS, 0.5f, 1.2f);

        ActionSearchParams.Builder builder = new ActionSearchParams.Builder();
        if (entity instanceof ServerPlayer target) {
            Set<Negatable<UUID>> playerIds = new HashSet<>();
            playerIds.add(Negatable.allow(target.getUUID()));
            builder.setSourcePlayerIds(playerIds);
        } else {
            BlockPos pos = entity.blockPosition();
            builder.setBounds(BoundingBox.fromCorners(pos, pos));
        }

        ActionSearchParams params = builder.build();
        LAST_PARAMS.put(uuid, params);
        CURRENT_PAGE.put(uuid, 1);

        String entityName = entity.getName().getString();
        String entityType = entity.getType().getDescriptionId();
        MinecraftServer server = player.level().getServer();

        Ledger.getApi().searchActions(params, 1).thenAcceptAsync(results ->
                server.execute(() -> {
                    player.sendSystemMessage(Component.literal(
                            "§8───── §bЕнтіті: §f" + entityName
                                    + " §7(" + entityType + ") §8─────"));
                    handleResults(player, results, 1);
                }));

        return InteractionResult.SUCCESS;
    }

    private static void handleResults(ServerPlayer player, SearchResults results, int page) {
        List<ActionType> actions = results.getActions();
        int total = results.getPages();
        TOTAL_PAGES.put(player.getUUID(), total);

        player.sendSystemMessage(Component.literal(
                "§8───── §bLedger §7(" + page + "/" + total + ") §8─────"));

        if (actions.isEmpty()) {
            player.sendSystemMessage(Component.literal("§7Жодних дій не знайдено."));
            return;
        }

        // Використовуємо op source щоб action.getMessage працювало для всіх гравців
        CommandSourceStack opSource = player.level().getServer()
                .createCommandSourceStack()
                .withEntity(player)
                .withPermission(4);

        for (ActionType action : actions) {
            try {
                player.sendSystemMessage(action.getMessage(opSource));
            } catch (Exception e) {
                player.sendSystemMessage(Component.literal("§c[Помилка відображення]"));
            }
        }

        if (total > 1) {
            Component nav = Component.literal("§8--------- ");
            if (page > 1) {
                nav = nav.copy().append(
                        Component.literal("§6<< ").withStyle(s -> s
                                .withClickEvent(new ClickEvent.RunCommand("/inspect_page " + (page - 1)))
                                .withHoverEvent(new HoverEvent.ShowText(
                                        Component.literal("§7Сторінка " + (page - 1)))))
                );
            }
            nav = nav.copy().append(Component.literal("§f[" + page + "/" + total + "] "));
            if (page < total) {
                nav = nav.copy().append(
                        Component.literal("§6>>").withStyle(s -> s
                                .withClickEvent(new ClickEvent.RunCommand("/inspect_page " + (page + 1)))
                                .withHoverEvent(new HoverEvent.ShowText(
                                        Component.literal("§7Сторінка " + (page + 1)))))
                );
            }
            nav = nav.copy().append(Component.literal(" §8---------"));
            player.sendSystemMessage(nav);
        }
    }

    private static void clearPlayer(UUID uuid) {
        DURABILITY.remove(uuid);
        COOLDOWNS.remove(uuid);
        IS_ACTIVE.remove(uuid);
        LAST_PARAMS.remove(uuid);
        CURRENT_PAGE.remove(uuid);
        TOTAL_PAGES.remove(uuid);
    }

    private static boolean isInspectStick(ItemStack stack) {
        return stack.is(LastHope.INSPECT_STICK);
    }

    private static void executeLedgerCommand(ServerPlayer player) {
        MinecraftServer server = player.level().getServer();
        if (server != null) {
            CommandSourceStack source = server.createCommandSourceStack()
                    .withEntity(player)
                    .withPermission(4);
            server.getCommands().performPrefixedCommand(source, "ledger inspect");
        }
    }
}