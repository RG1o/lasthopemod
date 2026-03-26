package name.modid.sponsor;

import com.mojang.brigadier.arguments.StringArgumentType;
import name.modid.LastHope;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

import java.util.Map;
import java.util.Optional;

public class SponsorCommand {

    private static final long ONE_MONTH = 30L * 24 * 60 * 60;
    private static final long THREE_MONTHS = 90L * 24 * 60 * 60;

    private static long parseDuration(String input) {
        return switch (input.toLowerCase()) {
            case "1m", "1month", "1місяць" -> ONE_MONTH;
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
                    .requires(src -> src.hasPermission(2))

                    // /sponsor <нік> [тривалість] — адмін
                    .then(Commands.argument("nick", StringArgumentType.word())
                            .suggests((ctx, builder) -> {
                                ctx.getSource().getServer().getPlayerList().getPlayers()
                                        .forEach(p -> builder.suggest(p.getName().getString()));
                                return builder.buildFuture();
                            })
                            .then(Commands.argument("duration", StringArgumentType.word())
                                    .suggests((ctx, builder) -> {
                                        builder.suggest("1m", Component.literal("1 місяць"));
                                        builder.suggest("3m", Component.literal("3 місяці"));
                                        return builder.buildFuture();
                                    })
                                    .executes(ctx -> giveSponsor(
                                            ctx.getSource(),
                                            StringArgumentType.getString(ctx, "nick"),
                                            parseDuration(StringArgumentType.getString(ctx, "duration"))
                                    ))
                            )
                            .executes(ctx -> giveSponsor(
                                    ctx.getSource(),
                                    StringArgumentType.getString(ctx, "nick"),
                                    0
                            ))
                    )

                    // /sponsor remove <нік> — адмін
                    .then(Commands.literal("remove")
                            .requires(src -> src.hasPermission(2))
                            .then(Commands.argument("nick", StringArgumentType.word())
                                    .suggests((ctx, builder) -> {
                                        LastHope.SPONSOR_MANAGER.getAllSponsors().values()
                                                .forEach(e -> builder.suggest(e.playerName));
                                        return builder.buildFuture();
                                    })
                                    .executes(ctx -> removeSponsor(
                                            ctx.getSource(),
                                            StringArgumentType.getString(ctx, "nick")
                                    ))
                            )
                    )

                    // /sponsor list — адмін
                    .then(Commands.literal("list")
                            .requires(src -> src.hasPermission(2))
                            .executes(ctx -> listSponsors(ctx.getSource()))
                    )

                    // /sponsor check <нік> — адмін
                    .then(Commands.literal("check")
                            .requires(src -> src.hasPermission(2))
                            .then(Commands.argument("nick", StringArgumentType.word())
                                    .suggests((ctx, builder) -> {
                                        LastHope.SPONSOR_MANAGER.getAllSponsors().values()
                                                .forEach(e -> builder.suggest(e.playerName));
                                        return builder.buildFuture();
                                    })
                                    .executes(ctx -> checkSponsor(
                                            ctx.getSource(),
                                            StringArgumentType.getString(ctx, "nick")
                                    ))
                            )
                    )

                    // /sponsor info — для гравця
                    .then(Commands.literal("info")
                            .requires(src -> src.getEntity() instanceof ServerPlayer)
                            .executes(ctx -> sponsorInfo(ctx.getSource()))
                    )
                    .then(Commands.literal("f")
                            .requires(src -> src.getEntity() instanceof ServerPlayer)
                            .executes(ctx -> sponsorInfo(ctx.getSource()))
                    )

                    // /sponsor time — для гравця
                    .then(Commands.literal("time")
                            .requires(src -> src.getEntity() instanceof ServerPlayer)
                            .executes(ctx -> sponsorTime(ctx.getSource()))
                    )
                    .then(Commands.literal("t")
                            .requires(src -> src.getEntity() instanceof ServerPlayer)
                            .executes(ctx -> sponsorTime(ctx.getSource()))
                    )
            );
        });
    }

    private static int giveSponsor(CommandSourceStack source, String nick, long seconds) {
        LastHope.SPONSOR_MANAGER.addSponsor(source.getServer(), nick, seconds);
        String timeInfo = seconds <= 0 ? "назавжди" : SponsorManager.formatTime(seconds);
        source.sendSuccess(() -> Component.literal("§a✔ Гравцю §e" + nick + " §aвидано спонсорство на §e" + timeInfo + "§a!"), true);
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

    private static int sponsorInfo(CommandSourceStack source) {
        ServerPlayer player = (ServerPlayer) source.getEntity();
        String name = player.getName().getString();
        boolean isSponsor = LastHope.SPONSOR_MANAGER.isSponsor(name);

        if (isSponsor) {
            Optional<SponsorManager.SponsorEntry> entry = LastHope.SPONSOR_MANAGER.getEntry(name);
            entry.ifPresent(sp -> source.sendSuccess(() -> Component.literal(
                    "§6★ §eСпонсорство активне!\n" +
                            "§7Статус: §a✔ Активний\n" +
                            "§7Залишилось: §f" + sp.getTimeLeft()
            ), false));
        } else {
            source.sendSuccess(() -> Component.literal(
                    "§7Ти не є спонсором.\n" +
                            "§7Підтримай сервер щоб отримати §6[Спонсор]§7!"
            ), false);
        }
        return 1;
    }

    private static int sponsorTime(CommandSourceStack source) {
        ServerPlayer player = (ServerPlayer) source.getEntity();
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
}