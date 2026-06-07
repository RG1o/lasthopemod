package name.modid.sponsor;

import com.mojang.brigadier.arguments.StringArgumentType;
import name.modid.LastHope;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.Map;
import java.util.Optional;

public class SponsorCommand {

    private static final long ONE_MONTH   = 30L  * 24 * 60 * 60;
    private static final long THREE_MONTHS = 90L * 24 * 60 * 60;

    // Рівень дозволу 3+ = "власник сервера", може давати назавжди
    private static final int OWNER_PERMISSION_LEVEL = 3;

    private static long parseDuration(String input) {
        return switch (input.toLowerCase()) {
            case "1m", "1month", "1місяць"  -> ONE_MONTH;
            case "3m", "3months", "3місяці" -> THREE_MONTHS;
            default -> {
                try { yield Long.parseLong(input); }
                catch (NumberFormatException e) { yield 0L; }
            }
        };
    }

        public static void register() {
            CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) -> {
                dispatcher.register(Commands.literal("sponsor")
                        .requires(source -> {
                            if (source.hasPermission(2)) return true;
                            if (!(source.getEntity() instanceof ServerPlayer player)) return true;
                            return LastHope.SPONSOR_MANAGER.isSponsor(player.getName().getString());
                        }) // Доступно всім для /sponsor item або /sponsor info
                        .executes(ctx -> openSponsorMenu(ctx.getSource()))

                        .then(Commands.literal("item")
                                .executes(ctx -> openSponsorMenu(ctx.getSource())))

                        .then(Commands.literal("info")
                                .executes(ctx -> sponsorTime(ctx.getSource())))

                        // Адмінські команди (Потрібен рівень 2+)
                        .then(Commands.literal("add")
                                .requires(source -> source.hasPermission(2))
                                .then(Commands.argument("player", StringArgumentType.word())
                                        .suggests((ctx, builder) -> {
                                            ctx.getSource().getServer().getPlayerList().getPlayers()
                                                    .forEach(p -> builder.suggest(p.getName().getString()));
                                            return builder.buildFuture();
                                        })
                                        .then(Commands.literal("1m")
                                                .executes(ctx -> giveSponsor(
                                                        ctx.getSource(),
                                                        StringArgumentType.getString(ctx, "player"),
                                                        ONE_MONTH
                                                ))
                                        )
                                        .then(Commands.literal("3m")
                                                .executes(ctx -> giveSponsor(
                                                        ctx.getSource(),
                                                        StringArgumentType.getString(ctx, "player"),
                                                        THREE_MONTHS
                                                ))
                                        )
                                        .then(Commands.literal("forever")
                                                .requires(source -> source.hasPermission(OWNER_PERMISSION_LEVEL))
                                                .executes(ctx -> giveSponsor(
                                                        ctx.getSource(),
                                                        StringArgumentType.getString(ctx, "player"),
                                                        0L
                                                ))
                                        )
                                        .then(Commands.argument("duration", StringArgumentType.word())
                                                .suggests((ctx, builder) -> {
                                                    builder.suggest("1m"); builder.suggest("3m"); builder.suggest("forever");
                                                    return builder.buildFuture();
                                                })
                                                .executes(ctx -> giveSponsor(
                                                        ctx.getSource(),
                                                        StringArgumentType.getString(ctx, "player"),
                                                        parseDuration(StringArgumentType.getString(ctx, "duration"))
                                                ))
                                        )
                                )
                        )

                        .then(Commands.literal("remove")
                                .requires(source -> source.hasPermission(2))
                                .then(Commands.argument("player", StringArgumentType.word())
                                        .executes(ctx -> removeSponsor(ctx.getSource(),
                                                StringArgumentType.getString(ctx, "player")))))

                        .then(Commands.literal("list")
                                .requires(source -> source.hasPermission(2))
                                .executes(ctx -> listSponsors(ctx.getSource())))

                        .then(Commands.literal("check")
                                .requires(source -> source.hasPermission(2))
                                .then(Commands.argument("player", StringArgumentType.word())
                                        .executes(ctx -> checkSponsor(ctx.getSource(),
                                                StringArgumentType.getString(ctx, "player")))))
                );
            });
        }
    // ─────────────────────────────────────────────────────────────────────────
    // Admin commands
    // ─────────────────────────────────────────────────────────────────────────

    private static int giveSponsor(CommandSourceStack source, String nick, long seconds) {
        boolean isOwner = source.hasPermission(OWNER_PERMISSION_LEVEL);
        String result = LastHope.SPONSOR_MANAGER.addSponsor(source.getServer(), nick, seconds, isOwner);

        if ("NO_FOREVER".equals(result)) {
            source.sendFailure(Component.literal(
                    "§cТи не можеш давати спонсорство назавжди!\n" +
                            "§7Максимальний термін: §e" + SponsorManager.formatTime(SponsorManager.MAX_ADMIN_DURATION) + "\n" +
                            "§7Щоб видати безстрокове спонсорство потрібен вищий рівень прав."
            ));
            return 0;
        }

        // Якщо seconds обрізалось до MAX — повідомляємо
        long actualSeconds = seconds;
        if (!isOwner && seconds > SponsorManager.MAX_ADMIN_DURATION) {
            actualSeconds = SponsorManager.MAX_ADMIN_DURATION;
            source.sendSuccess(() -> Component.literal(
                    "§e⚠ Термін обрізано до максимального: §f" + SponsorManager.formatTime(SponsorManager.MAX_ADMIN_DURATION)
            ), false);
        }

        final long finalSeconds = actualSeconds;
        String timeInfo = finalSeconds <= 0 ? "назавжди" : SponsorManager.formatTime(finalSeconds);
        source.sendSuccess(() -> Component.literal("§a✔ Гравцю §e" + nick + " §aвидано спонсорство на §e" + timeInfo + "§a!"), true);

        ServerPlayer target = source.getServer().getPlayerList().getPlayerByName(nick);
        if (target != null) {
            // Перевіряємо чи вже є мішечок в інвентарі
            boolean hasPouch = target.getInventory().getNonEquipmentItems().stream()
                    .anyMatch(s -> s.is(LastHope.ENDER_POUCH));

            if (!hasPouch) {
                ItemStack pouch = EnderPouchItem.createFor(target);
                target.getInventory().add(pouch);
                target.sendSystemMessage(Component.literal("§5✦ §dТи отримав Ендер мішечок!"));
            }
        }

        return 1;
    }

    private static int removeSponsor(CommandSourceStack source, String nick) {
        boolean removed = LastHope.SPONSOR_MANAGER.removeSponsor(source.getServer(), nick);
        if (removed) {
            source.sendSuccess(() -> Component.literal("§c✘ Спонсорство §e" + nick + " §cзнято."), true);
        } else {
            source.sendFailure(Component.literal("§e" + nick + " §cне є спонсором."));
        }
        return 1;
    }

    private static int listSponsors(CommandSourceStack source) {
        Map<String, SponsorManager.SponsorEntry> all = LastHope.SPONSOR_MANAGER.getAllSponsors();
        if (all.isEmpty()) {
            source.sendSuccess(() -> Component.literal("§7Список спонсорів порожній."), false);
            return 1;
        }
        source.sendSuccess(() -> Component.literal("§6=== Спонсори (" + all.size() + ") ==="), false);
        for (SponsorManager.SponsorEntry entry : all.values()) {
            source.sendSuccess(() -> Component.literal("§e" + entry.playerName + " §7— §f" + entry.getTimeLeft()), false);
        }
        return 1;
    }

    private static int checkSponsor(CommandSourceStack source, String nick) {
        Optional<SponsorManager.SponsorEntry> entry = LastHope.SPONSOR_MANAGER.getEntry(nick);
        if (entry.isPresent() && LastHope.SPONSOR_MANAGER.isSponsor(nick)) {
            SponsorManager.SponsorEntry sp = entry.get();
            source.sendSuccess(() -> Component.literal("§e" + nick + " §aє спонсором. §7Залишилось: §f" + sp.getTimeLeft()), false);
        } else {
            source.sendFailure(Component.literal("§e" + nick + " §cне є спонсором."));
        }
        return 1;
    }

    // ─────────────────────────────────────────────────────────────────────────
    // Player commands
    // ─────────────────────────────────────────────────────────────────────────

    private static int sponsorInfo(CommandSourceStack source) {
        ServerPlayer player = (ServerPlayer) source.getEntity();
        if (player == null) return 0;
        String name = player.getName().getString();
        boolean isSponsor = LastHope.SPONSOR_MANAGER.isSponsor(name);

        if (isSponsor) {
            Optional<SponsorManager.SponsorEntry> entry = LastHope.SPONSOR_MANAGER.getEntry(name);
            entry.ifPresent(sp -> source.sendSuccess(() -> Component.literal(
                    "§6★ §eСпонсорство активне!\n" +
                            "§7Статус: §a✔ Активний\n" +
                            "§7Залишилось: §f" + sp.getTimeLeft() + "\n" +
                            "§7Доступні функції: §b/sponsor item §7— відкрити меню"
            ), false));
        } else {
            source.sendSuccess(() -> Component.literal(
                    "§7Ти не є спонсором.\n§7Підтримай сервер щоб отримати §6[Спонсор]§7!"
            ), false);
        }
        return 1;
    }

    private static int sponsorTime(CommandSourceStack source) {
        ServerPlayer player = (ServerPlayer) source.getEntity();
        if (player == null) return 0;
        String name = player.getName().getString();
        Optional<SponsorManager.SponsorEntry> entry = LastHope.SPONSOR_MANAGER.getEntry(name);

        if (entry.isPresent() && LastHope.SPONSOR_MANAGER.isSponsor(name)) {
            SponsorManager.SponsorEntry sp = entry.get();
            source.sendSuccess(() -> Component.literal(
                    "§6★ §eТвоє спонсорство закінчиться через: §f" + sp.getTimeLeft()
            ), false);
        } else {
            source.sendFailure(Component.literal("§cТи не є спонсором."));
        }
        return 1;
    }

    // ─────────────────────────────────────────────────────────────────────────
    // /sponsor item — відкриває GUI-меню спонсора
    // ─────────────────────────────────────────────────────────────────────────

    private static int openSponsorMenu(CommandSourceStack source) {
        ServerPlayer player = (ServerPlayer) source.getEntity();
        if (player == null) return 0;

        if (!SponsorChecker.isSponsor(player)) { // було: SPONSOR_MANAGER.isSponsor(...)
            source.sendFailure(Component.literal("§cЦя функція тільки для спонсорів!"));
            return 0;
        }

        SponsorMenuHandler.open(player);
        return 1;
    }

}