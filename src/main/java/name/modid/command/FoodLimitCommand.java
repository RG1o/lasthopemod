package name.modid.command;

import com.mojang.brigadier.arguments.StringArgumentType;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.network.chat.Component;

import java.util.Set;

public class FoodLimitCommand {

    public static void register() {
        CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) -> {
            dispatcher.register(Commands.literal("foodlimit")
                    .requires(source -> source.hasPermission(2))
                    .then(Commands.argument("player", EntityArgument.player())

                            .then(Commands.literal("only")
                                    .then(Commands.argument("item_id", StringArgumentType.word())
                                            .executes(ctx -> {
                                                ServerPlayer target = EntityArgument.getPlayer(ctx, "player");
                                                String id = StringArgumentType.getString(ctx, "item_id");
                                                resetTags(target);
                                                target.addTag("food_only_item_" + id);
                                                ctx.getSource().sendSuccess(() -> Component.literal("§aДозволено лише: §e" + id), true);
                                                return 1;
                                            })
                                    )
                            )

                            .then(Commands.literal("block")
                                    .then(Commands.argument("item_id", StringArgumentType.word())
                                            .executes(ctx -> {
                                                ServerPlayer target = EntityArgument.getPlayer(ctx, "player");
                                                String id = StringArgumentType.getString(ctx, "item_id");
                                                target.addTag("food_block_item_" + id);
                                                ctx.getSource().sendSuccess(() -> Component.literal("§aЗаблоковано: §e" + id), true);
                                                return 1;
                                            })
                                    )
                            )

                            .then(Commands.literal("type")
                                    .then(Commands.literal("no_meat").executes(ctx -> {
                                        ServerPlayer target = EntityArgument.getPlayer(ctx, "player");
                                        resetTags(target);
                                        target.addTag("food_type_no_meat");
                                        ctx.getSource().sendSuccess(() -> Component.literal("§aВегетаріанець!"), true);
                                        return 1;
                                    }))
                                    .then(Commands.literal("no_raw").executes(ctx -> {
                                        ServerPlayer target = EntityArgument.getPlayer(ctx, "player");
                                        resetTags(target);
                                        target.addTag("food_type_no_raw");
                                        ctx.getSource().sendSuccess(() -> Component.literal("§aЗаборонено сиру їжу!"), true);
                                        return 1;
                                    }))
                            )

                            .then(Commands.literal("group")
                                    .then(Commands.literal("potato").executes(ctx -> {
                                        ServerPlayer target = EntityArgument.getPlayer(ctx, "player");
                                        resetTags(target);
                                        target.addTag("food_group_potato");
                                        ctx.getSource().sendSuccess(() -> Component.literal("§aДозволено лише картоплю!"), true);
                                        return 1;
                                    }))

                                    .then(Commands.literal("golden").executes(ctx -> {
                                        ServerPlayer target = EntityArgument.getPlayer(ctx, "player");
                                        resetTags(target);
                                        target.addTag("food_group_golden");
                                        ctx.getSource().sendSuccess(() -> Component.literal("§aДозволено лише золоту їжу!"), true);
                                        return 1;
                                    }))
                            )

                            .then(Commands.literal("reset").executes(ctx -> {
                                ServerPlayer target = EntityArgument.getPlayer(ctx, "player");
                                resetTags(target);
                                ctx.getSource().sendSuccess(() -> Component.literal("§aОбмеження знято."), true);
                                return 1;
                            }))

                            .then(Commands.literal("info").executes(ctx -> {
                                ServerPlayer target = EntityArgument.getPlayer(ctx, "player");
                                Set<String> foodTags = target.getTags().stream()
                                        .filter(t -> t.startsWith("food_"))
                                        .collect(java.util.stream.Collectors.toSet());
                                String info = foodTags.isEmpty() ? "немає обмежень" : String.join(", ", foodTags);
                                ctx.getSource().sendSuccess(() -> Component.literal("§eОбмеження §f" + target.getName().getString() + "§e: " + info), false);
                                return 1;
                            }))
                    )
            );
        });
    }

    private static void resetTags(ServerPlayer player) {
        player.getTags().removeIf(tag -> tag.startsWith("food_"));
    }
}