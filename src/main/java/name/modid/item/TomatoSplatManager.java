package name.modid.item;

import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

/**
 * Менеджер кляксів томату.
 *
 * Зберігає список (serverLevel, entityId, ticksRemaining) і на кожному
 * серверному тіку зменшує лічильник. Коли він досягає 0 — дисcard entity.
 *
 * Реєструй через TomatoSplatManager.register() в onInitialize().
 */
public class TomatoSplatManager {

    private record SplatEntry(ServerLevel level, int entityId, int ticksLeft) {}

    private static final List<SplatEntry> pending = new ArrayList<>();

    /**
     * Зареєструвати splat entity для автоматичного видалення.
     *
     * @param level    рівень де спавнили entity
     * @param entityId ID entity (Display.getId())
     * @param ticks    кількість тіків до видалення
     */
    public static void schedule(ServerLevel level, int entityId, int ticks) {
        synchronized (pending) {
            pending.add(new SplatEntry(level, entityId, ticks));
        }
    }

    /**
     * Реєструє tick listener. Виклич один раз в LastHope.onInitialize().
     */
    public static void register() {
        ServerTickEvents.END_SERVER_TICK.register(TomatoSplatManager::onServerTick);
    }

    private static void onServerTick(MinecraftServer server) {
        synchronized (pending) {
            List<SplatEntry> updated = new ArrayList<>();

            for (SplatEntry entry : pending) {
                int newTicks = entry.ticksLeft() - 1;

                if (newTicks <= 0) {
                    // Час вийшов — видаляємо entity
                    Entity entity = entry.level().getEntity(entry.entityId());
                    if (entity != null) {
                        entity.discard();
                    }
                    // Не додаємо в updated — видалено
                } else {
                    updated.add(new SplatEntry(entry.level(), entry.entityId(), newTicks));
                }
            }

            pending.clear();
            pending.addAll(updated);
        }
    }
}
