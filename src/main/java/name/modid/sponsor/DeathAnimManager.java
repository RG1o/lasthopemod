package name.modid.sponsor;

import com.mojang.authlib.GameProfile;
import com.mojang.authlib.properties.Property;
import com.mojang.brigadier.context.CommandContext;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.network.chat.Component;
import name.modid.mixin.GraveTickManager;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.component.ItemLore;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

import java.util.*;
import java.util.concurrent.ConcurrentLinkedQueue;

@SuppressWarnings("unused")
public class DeathAnimManager {

    public enum DeathAnim { GRAVE, FLASH, EXPLODE, SOUL, SHATTER }

    private static final Map<UUID, DeathAnim> playerAnims = new HashMap<>();
    private static final Set<UUID>            OPEN_MENUS  = new HashSet<>();

    private record ScheduledTask(long targetTick, Runnable action) {}
    private static final Queue<ScheduledTask> TASK_QUEUE = new ConcurrentLinkedQueue<>();

    private static void scheduleTick(ServerLevel level, int delay, Runnable action) {
        TASK_QUEUE.add(new ScheduledTask(level.getGameTime() + delay, action));
    }
    private static void scheduleRemoval(ServerLevel level, ArmorStand e, int ticks) {
        scheduleTick(level, ticks, () -> { if (e.isAlive()) e.discard(); });
    }

    public static void register() {
        ServerTickEvents.END_SERVER_TICK.register(server -> {
            if (server.overworld() == null) return;
            long now = server.overworld().getGameTime();
            TASK_QUEUE.removeIf(t -> { if (now >= t.targetTick()) { t.action().run(); return true; } return false; });
        });

        ServerLivingEntityEvents.AFTER_DEATH.register((entity, source) -> {
            if (!(entity instanceof ServerPlayer player)) return;
            if (!SponsorChecker.isSponsor(player)) return;
            DeathAnim anim = playerAnims.get(player.getUUID());
            if (anim == null) return;
            ServerLevel level = (ServerLevel) player.level();
            Vec3 pos = player.position();
            GameProfile profile = player.getGameProfile();
            ItemStack[] armor = new ItemStack[4];
            EquipmentSlot[] slots = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};
            for (int i = 0; i < slots.length; i++) armor[i] = player.getItemBySlot(slots[i]).copy();
            level.getServer().execute(() -> play(level, pos, profile, anim, armor));
        });

        CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) ->
                dispatcher.register(Commands.literal("deathanim")
                        .requires(source -> source.hasPermission(0))
                        .executes(DeathAnimManager::sendHelp)
                        .then(Commands.literal("help").executes(DeathAnimManager::sendHelp))
                        .then(Commands.literal("off").executes(DeathAnimManager::disableAnim))
                        .then(Commands.literal("select").executes(DeathAnimManager::openSelectMenuCmd))
                )
        );
    }

    public static boolean isMenuOpen(ServerPlayer player) {
        return OPEN_MENUS.contains(player.getUUID());
    }

    public static void clearPlayerData(UUID uuid) { playerAnims.remove(uuid); }

    private static int sendHelp(CommandContext<CommandSourceStack> ctx) {
        ctx.getSource().sendSuccess(() -> Component.literal(
                "§6--- [ Death Anim / Анімація смерті ] ---\n" +
                        "§7Красива анімація при твоїй загибелі.\n" +
                        "\n" +
                        "§eКоманди:\n" +
                        "§b/deathanim select §7— меню вибору\n" +
                        "§b/deathanim off    §7— вимкнути\n" +
                        "§b/deathanim help   §7— ця довідка\n" +
                        "\n" +
                        "§7Варіанти:\n" +
                        "§b grave   §7— твоя голова на могилі\n" +
                        "§b flash   §7— спалах світла\n" +
                        "§b explode §7— вибух частинок\n" +
                        "§b soul    §7— душа по спіралі\n" +
                        "§b shatter §7— броня розлітається"
        ), false);
        return 1;
    }

    private static int openSelectMenuCmd(CommandContext<CommandSourceStack> ctx) {
        ServerPlayer player = ctx.getSource().getPlayer();
        if (player == null) return 0;
        if (!SponsorChecker.isSponsor(player)) {
            ctx.getSource().sendFailure(Component.literal("§cТільки для спонсорів!"));
            return 0;
        }
        openSelectMenu(player);
        return 1;
    }

    public static void openSelectMenu(ServerPlayer player) {
        OPEN_MENUS.add(player.getUUID());
        player.openMenu(new SimpleMenuProvider(
                (id, playerInv, p) -> {
                    ChestMenu menu = ChestMenu.oneRow(id, playerInv);
                    fillMenu(menu, player);
                    return menu;
                },
                Component.literal("§c✦ §4Анімація смерті")
        ));
    }

    private static void fillMenu(ChestMenu menu, ServerPlayer player) {
        DeathAnim current = playerAnims.get(player.getUUID());

        record AnimEntry(DeathAnim anim, net.minecraft.world.item.Item icon, String name, String desc) {}
        List<AnimEntry> entries = List.of(
                new AnimEntry(DeathAnim.GRAVE,   Items.PLAYER_HEAD,    "grave",   "§7Твоя голова на могилі"),
                new AnimEntry(DeathAnim.FLASH,   Items.GLOWSTONE,      "flash",   "§7Спалах світла"),
                new AnimEntry(DeathAnim.EXPLODE, Items.TNT,            "explode", "§7Вибух частинок"),
                new AnimEntry(DeathAnim.SOUL,    Items.SOUL_LANTERN,   "soul",    "§7Душа по спіралі"),
                new AnimEntry(DeathAnim.SHATTER, Items.NETHERITE_CHESTPLATE, "shatter", "§7Броня розлітається")
        );

        for (int i = 0; i < entries.size(); i++) {
            AnimEntry e = entries.get(i);
            boolean active = e.anim() == current;
            ItemStack stack = new ItemStack(e.icon());
            stack.set(DataComponents.CUSTOM_NAME, Component.literal(
                    active ? "§a✔ §c" + e.name() + " §7(активна)" : "§c" + e.name()));
            stack.set(DataComponents.LORE, new ItemLore(List.of(
                    Component.literal(e.desc()),
                    Component.literal(""),
                    Component.literal(active ? "§aЗараз активна" : "§eКлікни щоб вибрати")
            )));
            menu.getContainer().setItem(i, stack);
        }

        // Слот 8: вимкнути
        ItemStack off = new ItemStack(Items.BARRIER);
        off.set(DataComponents.CUSTOM_NAME, Component.literal("§cВимкнути анімацію"));
        menu.getContainer().setItem(8, off);

        // Філлер
        ItemStack filler = new ItemStack(Items.GRAY_STAINED_GLASS_PANE);
        filler.set(DataComponents.CUSTOM_NAME, Component.literal(""));
        for (int s = 0; s < 9; s++)
            if (menu.getContainer().getItem(s).isEmpty())
                menu.getContainer().setItem(s, filler.copy());
    }

    public static void handleMenuClick(ServerPlayer player, int slot) {
        OPEN_MENUS.remove(player.getUUID());
        player.closeContainer();

        if (slot == 8) {
            playerAnims.remove(player.getUUID());
            player.sendSystemMessage(Component.literal("§6Анімацію вимкнено."));
            return;
        }

        DeathAnim[] anims = {DeathAnim.GRAVE, DeathAnim.FLASH, DeathAnim.EXPLODE, DeathAnim.SOUL, DeathAnim.SHATTER};
        String[]    names = {"grave", "flash", "explode", "soul", "shatter"};
        if (slot >= 0 && slot < anims.length) {
            playerAnims.put(player.getUUID(), anims[slot]);
            player.sendSystemMessage(Component.literal("§aАнімацію §c" + names[slot] + " §aвстановлено!"));
        }
    }

    private static int disableAnim(CommandContext<CommandSourceStack> ctx) {
        ServerPlayer player = ctx.getSource().getPlayer();
        if (player != null) {
            playerAnims.remove(player.getUUID());
            ctx.getSource().sendSuccess(() -> Component.literal("§6Анімацію вимкнено."), false);
        }
        return 1;
    }

    private static void play(ServerLevel level, Vec3 pos, GameProfile profile, DeathAnim anim, ItemStack[] armor) {
        switch (anim) {
            case GRAVE   -> playGrave(level, pos, profile);
            case FLASH   -> playFlash(level, pos);
            case EXPLODE -> playExplode(level, pos);
            case SOUL    -> playSoul(level, pos);
            case SHATTER -> playShatter(level, pos, armor);
        }
    }

    private static void playGrave(ServerLevel level, Vec3 pos, GameProfile profile) {

        // === ARMOR STAND — падає зверху ===
        ArmorStand stand = new ArmorStand(level, pos.x, pos.y + 6.0, pos.z);
        stand.setInvisible(true);
        stand.setNoGravity(false);
        stand.setInvulnerable(true);

        byte flags = (byte)(
                ArmorStand.CLIENT_FLAG_SMALL |
                        ArmorStand.CLIENT_FLAG_NO_BASEPLATE |
                        ArmorStand.CLIENT_FLAG_MARKER  // CLIENT_FLAG_MARKER = 16 — не можна клікнути, нульовий хітбокс
        );
        stand.getEntityData().set(ArmorStand.DATA_CLIENT_FLAGS, flags);


        // === Скін гравця ===
        ItemStack skull = new ItemStack(Items.PLAYER_HEAD);
        CompoundTag ownerTag = new CompoundTag();
        ownerTag.putString("Name", profile.name());
        ownerTag.putString("Id", profile.id().toString());
        if (!profile.properties().get("textures").isEmpty()) {
            Property tex = profile.properties().get("textures").iterator().next();
            ListTag tList = new ListTag();
            CompoundTag tEntry = new CompoundTag();
            tEntry.putString("Value", tex.value());
            if (tex.hasSignature()) tEntry.putString("Signature", tex.signature());
            tList.add(tEntry);
            CompoundTag props = new CompoundTag();
            props.put("textures", tList);
            ownerTag.put("Properties", props);
        }
        CompoundTag skullTag = new CompoundTag();
        skullTag.put("SkullOwner", ownerTag);
        skull.set(DataComponents.CUSTOM_DATA, CustomData.of(skullTag));
        stand.setItemSlot(EquipmentSlot.HEAD, skull);
        level.addFreshEntity(stand);

        level.playSound(null, pos.x, pos.y, pos.z,
                SoundEvents.AMBIENT_SOUL_SAND_VALLEY_MOOD, SoundSource.PLAYERS, 0.8f, 0.6f);

        // === Scheduler через ServerTickEvents або власний список ===
        scheduleTask(level, 40, () -> {
            BlockPos base = BlockPos.containing(pos.x, pos.y, pos.z);

            level.setBlock(base.above(), Blocks.DIRT.defaultBlockState(), 3);
            level.setBlock(base.north(), Blocks.DIRT.defaultBlockState(), 3);
            level.setBlock(base.south(), Blocks.DIRT.defaultBlockState(), 3);

            stand.setPos(pos.x, pos.y + 1.0, pos.z);
            stand.setNoGravity(true);

            // Виправлені частинки — без BlockState
            level.sendParticles(ParticleTypes.LARGE_SMOKE,
                    pos.x, pos.y + 0.5, pos.z, 25, 0.4, 0.2, 0.4, 0.05);

            level.playSound(null, pos.x, pos.y, pos.z,
                    SoundEvents.GRAVEL_PLACE, SoundSource.PLAYERS, 1.2f, 0.7f);
            level.playSound(null, pos.x, pos.y, pos.z,
                    SoundEvents.PLAYER_HURT_DROWN, SoundSource.PLAYERS, 0.6f, 0.5f);

            scheduleTask(level, 3600, () -> {
                level.setBlock(base.above(), Blocks.AIR.defaultBlockState(), 3);
                level.setBlock(base.north(), Blocks.AIR.defaultBlockState(), 3);
                level.setBlock(base.south(), Blocks.AIR.defaultBlockState(), 3);
                stand.discard();
                level.sendParticles(ParticleTypes.POOF,
                        pos.x, pos.y + 1.0, pos.z, 15, 0.3, 0.3, 0.3, 0.05);
            });
        });
    }

    // === Хелпер для відкладених задач ===
    private static void scheduleTask(ServerLevel level, int delayTicks, Runnable task) {
        GraveTickManager.schedule(level, delayTicks, task);
    }

    private static void playFlash(ServerLevel level, Vec3 pos) {
        for (int i = 0; i < 24; i++) {
            double a = (2*Math.PI/24)*i;
            level.sendParticles(ParticleTypes.END_ROD, pos.x+Math.cos(a)*1.2, pos.y+0.1, pos.z+Math.sin(a)*1.2, 1, 0, 0.05, 0, 0.05);
        }
        scheduleTick(level, 5, () -> level.sendParticles(ParticleTypes.GLOW, pos.x, pos.y+1, pos.z, 40, 0.5, 0.8, 0.5, 0.05));
        level.playSound(null, pos.x, pos.y, pos.z, SoundEvents.LIGHTNING_BOLT_IMPACT, SoundSource.PLAYERS, 1f, 1.5f);
    }

    private static void playExplode(ServerLevel level, Vec3 pos) {
        level.sendParticles(ParticleTypes.EXPLOSION_EMITTER, pos.x, pos.y+0.5, pos.z, 1, 0, 0, 0, 0);
        level.sendParticles(ParticleTypes.FIREWORK, pos.x, pos.y+0.5, pos.z, 60, 0.5, 0.5, 0.5, 0.2);
        level.playSound(null, pos.x, pos.y, pos.z, SoundEvents.GENERIC_EXPLODE.value(), SoundSource.PLAYERS, 1f, 1.2f);
    }

    private static void playSoul(ServerLevel level, Vec3 pos) {
        for (int t = 0; t < 40; t++) {
            final int ft = t;
            scheduleTick(level, t, () -> {
                double a = ft*0.4, h = ft*0.08, r = Math.max(0.05, 0.6-ft*0.013);
                level.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, pos.x+Math.cos(a)*r, pos.y+h, pos.z+Math.sin(a)*r, 2, 0.05, 0.05, 0.05, 0.01);
            });
        }
        level.playSound(null, pos.x, pos.y, pos.z, SoundEvents.SOUL_SAND_BREAK, SoundSource.PLAYERS, 1f, 0.6f);
    }

    private static void playShatter(ServerLevel level, Vec3 pos, ItemStack[] armor) {
        double[] angles = {0, Math.PI/2, Math.PI, 3*Math.PI/2};
        for (int i = 0; i < armor.length; i++) {
            ItemStack disp = armor[i].isEmpty() ? new ItemStack(Items.BONE) : armor[i];
            ArmorStand f = new ArmorStand(level, pos.x, pos.y+0.5, pos.z);
            f.setInvisible(true); f.setInvulnerable(true);
            f.getEntityData().set(ArmorStand.DATA_CLIENT_FLAGS, (byte)(ArmorStand.CLIENT_FLAG_SMALL | ArmorStand.CLIENT_FLAG_NO_BASEPLATE));
            f.setItemSlot(EquipmentSlot.HEAD, disp);
            f.setDeltaMovement(Math.cos(angles[i])*0.4, 0.5+i*0.1, Math.sin(angles[i])*0.4);
            level.addFreshEntity(f); scheduleRemoval(level, f, 60);
        }
        level.sendParticles(ParticleTypes.CRIT, pos.x, pos.y+1, pos.z, 40, 0.4, 0.4, 0.4, 0.3);
        level.playSound(null, pos.x, pos.y, pos.z, SoundEvents.ARMOR_EQUIP_NETHERITE.value(), SoundSource.PLAYERS, 1f, 0.4f);
    }
}