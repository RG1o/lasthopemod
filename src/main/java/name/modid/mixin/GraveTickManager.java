package name.modid.mixin;

import net.minecraft.server.level.ServerLevel;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

public class GraveTickManager {

    private static final List<ScheduledTask> TASKS = new CopyOnWriteArrayList<>();

    public record ScheduledTask(long triggerTick, Runnable action) {}

    public static void schedule(ServerLevel level, int delayTicks, Runnable action) {
        long triggerTick = level.getGameTime() + delayTicks;
        TASKS.add(new ScheduledTask(triggerTick, action));
    }

    public static void onServerTick(ServerLevel level) {
        long now = level.getGameTime();
        TASKS.removeIf(task -> {
            if (now >= task.triggerTick()) {
                task.action().run();
                return true;
            }
            return false;
        });
    }
}