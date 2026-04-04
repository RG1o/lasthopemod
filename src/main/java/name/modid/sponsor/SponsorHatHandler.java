package name.modid.sponsor;

import com.mojang.brigadier.context.CommandContext;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;

public class SponsorHatHandler {

    public static void register() {
        CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) ->
                dispatcher.register(Commands.literal("hat")
                        .requires(source -> source.hasPermission(0))
                        .executes(SponsorHatHandler::sendHelp)
                        .then(Commands.literal("help").executes(SponsorHatHandler::sendHelp))
                        .then(Commands.literal("on").executes(SponsorHatHandler::handleHatCommand))
                        .then(Commands.literal("off").executes(SponsorHatHandler::removeHat))
                )
        );
    }

    private static int sendHelp(CommandContext<CommandSourceStack> ctx) {
        ctx.getSource().sendSuccess(() -> Component.literal(
                "§6--- [ Hat / Капелюх ] ---\n" +
                        "§7Надінь будь-який предмет на голову.\n" +
                        "\n" +
                        "§eКоманди:\n" +
                        "§b/hat on  §7— надіти предмет з руки на голову\n" +
                        "§b/hat off §7— зняти предмет з голови в руку\n" +
                        "§b/hat help §7— ця довідка\n" +
                        "\n" +
                        "§7Візьми предмет у §eголовну руку§7\n" +
                        "§7та введи §b/hat on§7."
        ), false);
        return 1;
    }

    private static int handleHatCommand(CommandContext<CommandSourceStack> ctx) {
        ServerPlayer player = ctx.getSource().getPlayer();
        if (player == null) return 0;
        if (!SponsorChecker.isSponsor(player)) {
            ctx.getSource().sendFailure(Component.literal("§cТільки для спонсорів!"));
            return 0;
        }
        ItemStack hand = player.getItemInHand(InteractionHand.MAIN_HAND);
        if (hand.isEmpty()) {
            ctx.getSource().sendFailure(Component.literal("§cВізьміть предмет у руку!"));
            return 0;
        }
        ItemStack head = player.getItemBySlot(EquipmentSlot.HEAD);
        player.setItemSlot(EquipmentSlot.HEAD, hand.copy());
        player.setItemInHand(InteractionHand.MAIN_HAND, head.isEmpty() ? ItemStack.EMPTY : head.copy());
        if (!head.isEmpty() && head.isEmpty()) hand.setCount(0);
        ctx.getSource().sendSuccess(() -> Component.literal(
                "§a§e" + hand.getHoverName().getString() + " §aтепер на голові!"), false);
        return 1;
    }

    private static int removeHat(CommandContext<CommandSourceStack> ctx) {
        ServerPlayer player = ctx.getSource().getPlayer();
        if (player == null) return 0;
        if (!SponsorChecker.isSponsor(player)) {
            ctx.getSource().sendFailure(Component.literal("§cТільки для спонсорів!"));
            return 0;
        }
        ItemStack head = player.getItemBySlot(EquipmentSlot.HEAD);
        if (head.isEmpty()) {
            ctx.getSource().sendFailure(Component.literal("§cНа голові нічого немає!"));
            return 0;
        }
        player.setItemSlot(EquipmentSlot.HEAD, ItemStack.EMPTY);
        player.getInventory().add(head.copy());
        ctx.getSource().sendSuccess(() -> Component.literal("§6Предмет знято з голови."), false);
        return 1;
    }
}