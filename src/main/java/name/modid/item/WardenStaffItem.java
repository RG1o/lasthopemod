package name.modid.item;

import eu.pb4.polymer.core.api.item.PolymerItem;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSetEntityMotionPacket;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Unit;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Display.ItemDisplay;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.monster.warden.Warden;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUseAnimation;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import xyz.nucleoid.packettweaker.PacketContext;
import com.mojang.math.Transformation;

import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public class WardenStaffItem extends Item implements PolymerItem {

    private static final int SCULK_COST = 5;
    private static final float HEALTH_COST = 14.0f;
    private static final int XP_LEVELS_COST = 40;
    private static final long DESPAWN_TICKS = 1200L;
    private static final int CAST_TICKS = 100;
    private static final int EMERGE_TICKS = 60;

    private static final Map<Warden, UUID> WARDEN_OWNERS = new ConcurrentHashMap<>();
    private static final Map<Warden, Long> TRACKED_WARDENS = new ConcurrentHashMap<>();
    private static final Map<UUID, Long> CASTING_PLAYERS = new ConcurrentHashMap<>();
    private static final Map<UUID, Vec3> CAST_SPAWN_POS = new ConcurrentHashMap<>();
    private static final Set<UUID> COMPLETED_CASTS = ConcurrentHashMap.newKeySet();
    private static final Map<Warden, Long> EMERGING_WARDENS = new ConcurrentHashMap<>();
    private static final Map<Warden, UUID> EMERGING_WARDENS_DELAYED_ANGER = new ConcurrentHashMap<>();
    private static final Map<UUID, ItemDisplay> CAST_DISPLAY_STAFFS = new ConcurrentHashMap<>();

    public static Item register() {
        ResourceLocation id = ResourceLocation.fromNamespaceAndPath("lasthope", "warden_staff");
        ResourceKey<Item> key = ResourceKey.create(BuiltInRegistries.ITEM.key(), id);

        ServerTickEvents.END_SERVER_TICK.register(server -> {
            long currentTime = server.overworld().getGameTime();

            CASTING_PLAYERS.entrySet().removeIf(entry -> {
                UUID playerUUID = entry.getKey();
                long castStart = entry.getValue();
                long elapsed = currentTime - castStart;

                ServerPlayer player = server.getPlayerList().getPlayer(playerUUID);

                // --- ДОДАНО: Перевірка на смерть або вихід з сервера ---
                if (player == null || player.isDeadOrDying() || player.getHealth() <= 0) {
                    CAST_SPAWN_POS.remove(playerUUID);
                    removeDisplayStaff(playerUUID);
                    // Якщо гравець помер, ресурси не повертаємо (штраф)
                    return true;
                }

                ItemStack using = player.getUseItem();
                if (using.isEmpty() || !(using.getItem() instanceof WardenStaffItem)) {
                    if (!COMPLETED_CASTS.contains(playerUUID)) {
                        returnResources(player);
                        player.displayClientMessage(Component.literal("§cКаст скасовано!"), true);
                    }
                    CAST_SPAWN_POS.remove(playerUUID);
                    removeDisplayStaff(playerUUID);
                    return true;
                }

                Vec3 spawnPos = CAST_SPAWN_POS.get(playerUUID);
                if (spawnPos == null) {
                    removeDisplayStaff(playerUUID);
                    return true;
                }

                ServerLevel serverLevel = (ServerLevel) player.level();
                double progress = elapsed / (double) CAST_TICKS;

                updateDisplayStaff(serverLevel, player, elapsed, progress);
                playCastSounds(serverLevel, player, elapsed);
                spawnCastParticles(serverLevel, player, spawnPos, elapsed, progress);
                shakeCameraIfNeeded(player, elapsed);

                if (elapsed % 2 == 0) {
                    player.inventoryMenu.broadcastChanges();
                }

                if (elapsed >= CAST_TICKS) {
                    COMPLETED_CASTS.add(playerUUID);
                    spawnWarden(serverLevel, player, spawnPos, currentTime);
                    CAST_SPAWN_POS.remove(playerUUID);
                    removeDisplayStaff(playerUUID);
                    spawnFinalBurst(serverLevel, spawnPos);
                    serverLevel.playSound(null, spawnPos.x, spawnPos.y, spawnPos.z,
                            SoundEvents.WARDEN_EMERGE, SoundSource.HOSTILE, 2.0f, 0.8f);
                    shakeCameraStrong(player);
                    player.stopUsingItem();
                    return true;
                }

                return false;
            });

            // ... (решта логіки EMERGING_WARDENS та TRACKED_WARDENS залишається без змін)
            EMERGING_WARDENS.entrySet().removeIf(entry -> {
                Warden w = entry.getKey();
                long emergeStart = entry.getValue();
                if (!w.isAlive()) return true;
                if (currentTime - emergeStart >= EMERGE_TICKS) {
                    w.getBrain().eraseMemory(MemoryModuleType.IS_EMERGING);
                    w.setPose(Pose.STANDING);
                    return true;
                }
                w.setPose(Pose.EMERGING);
                w.getBrain().setMemory(MemoryModuleType.IS_EMERGING, Unit.INSTANCE);
                return false;
            });

            EMERGING_WARDENS_DELAYED_ANGER.entrySet().removeIf(entry -> {
                Warden w = entry.getKey();
                UUID ownerUUID = entry.getValue();
                Long spawnTime = TRACKED_WARDENS.get(w);
                if (spawnTime == null || !w.isAlive()) return true;
                if (currentTime - spawnTime >= EMERGE_TICKS) {
                    if (!(w.level() instanceof ServerLevel sl)) return true;
                    ServerPlayer closest = null;
                    double minDist = Double.MAX_VALUE;
                    for (ServerPlayer nearbyPlayer : sl.players()) {
                        if (!nearbyPlayer.getUUID().equals(ownerUUID)) {
                            w.increaseAngerAt(nearbyPlayer, 150, true);
                            double dist = nearbyPlayer.distanceToSqr(w);
                            if (dist < minDist) {
                                minDist = dist;
                                closest = nearbyPlayer;
                            }
                        }
                    }
                    if (closest != null) {
                        w.getBrain().setMemory(MemoryModuleType.ANGRY_AT, closest.getUUID());
                        w.getBrain().setMemory(MemoryModuleType.ATTACK_TARGET, closest);
                        w.setTarget(closest);
                    }
                    ServerPlayer owner = server.getPlayerList().getPlayer(ownerUUID);
                    if (owner != null) w.getAngerManagement().clearAnger(owner);
                    return true;
                }
                return false;
            });

            TRACKED_WARDENS.entrySet().removeIf(entry -> {
                Warden w = entry.getKey();
                long spawnTime = entry.getValue();
                UUID ownerUUID = WARDEN_OWNERS.get(w);
                long lifetime = currentTime - spawnTime;
                if (!w.isAlive()) {
                    WARDEN_OWNERS.remove(w);
                    return true;
                }
                if (lifetime < EMERGE_TICKS) {
                    w.getBrain().setMemory(MemoryModuleType.DIG_COOLDOWN, Unit.INSTANCE);
                }
                if (ownerUUID != null) {
                    ServerPlayer owner = server.getPlayerList().getPlayer(ownerUUID);
                    if (owner != null) {
                        w.getAngerManagement().clearAnger(owner);
                        LivingEntity target = w.getTarget();
                        if (target != null && target.getUUID().equals(ownerUUID)) {
                            w.setTarget(null);
                            w.getBrain().eraseMemory(MemoryModuleType.ATTACK_TARGET);
                            w.getBrain().eraseMemory(MemoryModuleType.ROAR_TARGET);
                            w.getBrain().eraseMemory(MemoryModuleType.ANGRY_AT);
                        }
                    }
                }
                if (lifetime >= DESPAWN_TICKS) {
                    w.discard();
                    WARDEN_OWNERS.remove(w);
                    return true;
                }
                return false;
            });
        });

        return Registry.register(BuiltInRegistries.ITEM, key,
                new WardenStaffItem(new Item.Properties()
                        .setId(key)
                        .stacksTo(1)
                        .component(DataComponents.ITEM_MODEL,
                                ResourceLocation.fromNamespaceAndPath("lasthope", "warden_staff"))
                )
        );
    }

    private static void updateDisplayStaff(ServerLevel level, ServerPlayer player, long elapsed, double progress) {
        ItemDisplay display = CAST_DISPLAY_STAFFS.get(player.getUUID());
        Vec3 targetSpawnPos = CAST_SPAWN_POS.get(player.getUUID());
        if (targetSpawnPos == null) return;

        if (display == null || !display.isAlive()) {
            display = new ItemDisplay(EntityType.ITEM_DISPLAY, level);
            ItemStack staffStack = new ItemStack(Items.STICK);
            staffStack.set(DataComponents.ITEM_MODEL,
                    ResourceLocation.fromNamespaceAndPath("lasthope", "warden_staff"));
            display.setItemStack(staffStack);
            display.setNoGravity(true);
            level.addFreshEntity(display);
            CAST_DISPLAY_STAFFS.put(player.getUUID(), display);
        }

        // --- ДОДАНО: Анімація вертикального польоту туди-назад ---
        Vec3 look = player.getLookAngle().normalize();
        Vec3 startPos = player.position().add(0, 1.5, 0).add(look.scale(0.5));
        double flightPath = (progress < 0.5) ? (progress * 2) : (1.0 - (progress - 0.5) * 2);
        Vec3 currentPos = startPos.lerp(targetSpawnPos.add(0, 2.0, 0), flightPath);

        display.snapTo(currentPos.x, currentPos.y, currentPos.z, 0, 0);

        float rotationAngle = (float) Math.toRadians(elapsed * 20f);
        Quaternionf rot = new Quaternionf().rotateX((float) Math.toRadians(0)).rotateY(rotationAngle);

        display.setTransformation(new Transformation(new Vector3f(0, 0, 0), rot, new Vector3f(1.2f, 1.2f, 1.2f), new Quaternionf()));
    }

    private static void removeDisplayStaff(UUID playerUUID) {
        ItemDisplay display = CAST_DISPLAY_STAFFS.remove(playerUUID);
        if (display != null && display.isAlive()) {
            display.discard();
        }
    }

    @Override
    public Item getPolymerItem(ItemStack itemStack, PacketContext context) {
        if (context != null && context.getPlayer() instanceof ServerPlayer sp) {
            // --- ДОДАНО: Предмет зникає з інвентаря під час касту ---
            if (CASTING_PLAYERS.containsKey(sp.getUUID())) {
                return Items.AIR;
            }
        }
        return Items.WOODEN_SWORD;
    }

    @Override
    public void modifyBasePolymerItemStack(ItemStack out, ItemStack stack, PacketContext context) {
        out.set(DataComponents.ITEM_MODEL, ResourceLocation.fromNamespaceAndPath("lasthope", "warden_staff"));
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        if (level.isClientSide() || !(player instanceof ServerPlayer serverPlayer))
            return InteractionResult.PASS;

        UUID uuid = player.getUUID();
        if (CASTING_PLAYERS.containsKey(uuid)) return InteractionResult.PASS;

        // --- ДОДАНО: Перевірка ресурсів з виводом у ACTION BAR ---
        if (player.getHealth() <= HEALTH_COST) {
            player.displayClientMessage(Component.literal("§c⚠ Недостатньо здоров'я!"), true);
            return InteractionResult.FAIL;
        }
        if (countSculk(player) < SCULK_COST) {
            player.displayClientMessage(Component.literal("§c⚠ Потрібно " + SCULK_COST + " блоків скалку!"), true);
            return InteractionResult.FAIL;
        }
        if (player.experienceLevel < XP_LEVELS_COST) {
            player.displayClientMessage(Component.literal("§c⚠ Необхідно " + XP_LEVELS_COST + " рівнів досвіду!"), true);
            return InteractionResult.FAIL;
        }

        // --- ДОДАНО: Обмеження дистанції 20 блоків ---
        var hitResult = player.pick(20.0D, 0.0F, false);
        Vec3 spawnPos = hitResult.getLocation();

        player.setHealth(player.getHealth() - HEALTH_COST);
        removeSculk(player, SCULK_COST);
        player.giveExperienceLevels(-XP_LEVELS_COST);

        ServerLevel serverLevel = (ServerLevel) level;
        CASTING_PLAYERS.put(uuid, serverLevel.getGameTime());
        CAST_SPAWN_POS.put(uuid, spawnPos);

        player.displayClientMessage(Component.literal("§5⚡ Викликаєте охоронця..."), true);
        serverLevel.playSound(null, player.getX(), player.getY(), player.getZ(),
                SoundEvents.SCULK_SHRIEKER_SHRIEK, SoundSource.BLOCKS, 1.0f, 0.5f);

        serverPlayer.startUsingItem(hand);
        serverPlayer.inventoryMenu.broadcastChanges();

        return InteractionResult.CONSUME;
    }

    // ... (решта методів: releaseUsing, spawnWarden, returnResources, і т.д. залишаються без змін)

    @Override
    public boolean releaseUsing(ItemStack stack, Level level, LivingEntity entity, int timeCharged) {
        if (level.isClientSide() || !(entity instanceof ServerPlayer player)) return false;
        UUID uuid = player.getUUID();
        if (COMPLETED_CASTS.contains(uuid)) {
            COMPLETED_CASTS.remove(uuid);
            return false;
        }
        if (CASTING_PLAYERS.containsKey(uuid)) {
            CASTING_PLAYERS.remove(uuid);
            removeDisplayStaff(uuid);
            returnResources(player);
            player.displayClientMessage(Component.literal("§cКаст скасовано!"), true);
            CAST_SPAWN_POS.remove(uuid);
        }
        return false;
    }

    private static void spawnWarden(ServerLevel level, ServerPlayer player, Vec3 pos, long currentTime) {
        Warden warden = new Warden(EntityType.WARDEN, level);
        warden.snapTo(pos.x, pos.y, pos.z, player.getYRot(), 0);
        level.addFreshEntity(warden);
        warden.setPose(Pose.EMERGING);
        warden.getBrain().setMemory(MemoryModuleType.IS_EMERGING, Unit.INSTANCE);
        warden.getBrain().setMemory(MemoryModuleType.DIG_COOLDOWN, Unit.INSTANCE);
        WARDEN_OWNERS.put(warden, player.getUUID());
        TRACKED_WARDENS.put(warden, currentTime);
        EMERGING_WARDENS.put(warden, currentTime);
        EMERGING_WARDENS_DELAYED_ANGER.put(warden, player.getUUID());
        player.displayClientMessage(Component.literal("§5Ваш охоронець прибув."), true);
    }

    private static void returnResources(ServerPlayer player) {
        player.setHealth(Math.min(player.getMaxHealth(), player.getHealth() + HEALTH_COST));
        player.giveExperienceLevels(XP_LEVELS_COST);
        ItemStack sculk = new ItemStack(Blocks.SCULK.asItem(), SCULK_COST);
        if (!player.getInventory().add(sculk)) player.drop(sculk, false);
    }

    @Override
    public ItemUseAnimation getUseAnimation(ItemStack stack) {
        return ItemUseAnimation.BOW;
    }

    @Override
    public int getUseDuration(ItemStack stack, LivingEntity entity) {
        return CAST_TICKS + 20;
    }

    public WardenStaffItem(Properties properties) {
        super(properties);
    }

    private int countSculk(Player player) {
        int count = 0;
        for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
            ItemStack s = player.getInventory().getItem(i);
            if (s.is(Blocks.SCULK.asItem())) count += s.getCount();
        }
        return count;
    }

    private void removeSculk(Player player, int amount) {
        int remaining = amount;
        for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
            if (remaining <= 0) break;
            ItemStack s = player.getInventory().getItem(i);
            if (s.is(Blocks.SCULK.asItem())) {
                int take = Math.min(s.getCount(), remaining);
                s.shrink(take);
                remaining -= take;
            }
        }
    }

    // ... (звуки, частки, тряска камери залишаються внизу класу)
    private static void playCastSounds(ServerLevel level, ServerPlayer player, long elapsed) {
        int heartbeatInterval = Math.max(5, 20 - (int) (elapsed / 5));
        if (elapsed % heartbeatInterval == 0) {
            level.playSound(null, player.getX(), player.getY(), player.getZ(),
                    SoundEvents.WARDEN_HEARTBEAT, SoundSource.HOSTILE,
                    0.8f, 0.9f + (float) (elapsed / (double) CAST_TICKS) * 0.4f);
        }
        if (elapsed % 7 == 0) {
            level.playSound(null, player.getX(), player.getY(), player.getZ(),
                    SoundEvents.WARDEN_TENDRIL_CLICKS, SoundSource.BLOCKS, 0.5f, 1.2f);
        }
        if (elapsed == CAST_TICKS / 2) {
            level.playSound(null, player.getX(), player.getY(), player.getZ(),
                    SoundEvents.WARDEN_NEARBY_CLOSER, SoundSource.HOSTILE, 1.5f, 1.0f);
        }
        if (elapsed == (int) (CAST_TICKS * 0.8)) {
            level.playSound(null, player.getX(), player.getY(), player.getZ(),
                    SoundEvents.WARDEN_AMBIENT, SoundSource.HOSTILE, 1.5f, 0.7f);
        }
    }

    private static void spawnCastParticles(ServerLevel level, ServerPlayer player, Vec3 spawnPos, long elapsed, double progress) {
        for (int i = 0; i < 3; i++) {
            double spiralAngle = elapsed * 0.3 + i * 2.094;
            double spiralRadius = 1.0 + Math.sin(elapsed * 0.05) * 0.3;
            double spiralHeight = (elapsed % 20) / 20.0 * 3.0;
            level.sendParticles(ParticleTypes.WITCH, player.getX() + Math.cos(spiralAngle) * spiralRadius, player.getY() + spiralHeight, player.getZ() + Math.sin(spiralAngle) * spiralRadius, 1, 0, 0, 0, 0.01);
        }
        double ringRadius = 3.0 - progress * 2.5;
        for (int i = 0; i < 16; i++) {
            double a = (i / 16.0) * Math.PI * 2;
            level.sendParticles(ParticleTypes.PORTAL, spawnPos.x + Math.cos(a) * ringRadius, spawnPos.y + 0.05, spawnPos.z + Math.sin(a) * ringRadius, 1, 0, 0.05, 0, 0.02);
        }
        if (elapsed % 3 == 0) {
            for (int i = 0; i < 4; i++) {
                level.sendParticles(ParticleTypes.SCULK_SOUL, spawnPos.x + (Math.random() - 0.5) * 2, spawnPos.y, spawnPos.z + (Math.random() - 0.5) * 2, 1, 0, 0.1, 0, 0.05);
            }
        }
    }

    private static void spawnFinalBurst(ServerLevel level, Vec3 pos) {
        for (int i = 0; i < 60; i++) {
            double a = Math.random() * Math.PI * 2;
            double b = (Math.random() - 0.5) * Math.PI;
            double r = 1.5 + Math.random();
            level.sendParticles(ParticleTypes.SCULK_SOUL, pos.x + Math.cos(a) * Math.cos(b) * r, pos.y + 1 + Math.sin(b) * r, pos.z + Math.sin(a) * Math.cos(b) * r, 1, 0, 0.1, 0, 0.1);
        }
    }

    private static void shakeCameraIfNeeded(ServerPlayer player, long elapsed) {
        if (elapsed % 10 == 0 && elapsed > 20) applyShake(player, 0.04f);
        if (elapsed > CAST_TICKS - 20 && elapsed % 4 == 0) applyShake(player, 0.09f);
    }

    private static void shakeCameraStrong(ServerPlayer player) {
        applyShake(player, 0.2f);
    }

    private static void applyShake(ServerPlayer player, float intensity) {
        float rx = (float) (Math.random() - 0.5) * intensity;
        float ry = (float) (Math.random() - 0.5) * intensity * 0.5f;
        float rz = (float) (Math.random() - 0.5) * intensity;
        player.connection.send(new ClientboundSetEntityMotionPacket(player.getId(), new Vec3(rx, ry, rz)));
    }
}