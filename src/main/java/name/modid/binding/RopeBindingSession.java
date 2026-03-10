package name.modid.binding;

import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

/**
 * Зберігає інформацію про гравця, який зв'язує іншого гравця
 */
public class RopeBindingSession {
    public Player binder;
    public Player target;
    public Vec3 binderStartPos;
    public Vec3 targetStartPos;
    public int bindingTicks = 0;
    public int BINDING_DURATION_TICKS; // Динамічний час зв'язування
    public final int MAX_DISTANCE = 2; // Максимальна відстань для зв'язування

    public RopeBindingSession(Player binder, Player target, int durationTicks) {
        this.binder = binder;
        this.target = target;
        this.binderStartPos = binder.position();
        this.targetStartPos = target.position();
        this.BINDING_DURATION_TICKS = durationTicks;
    }

    /**
     * Перевіряємо чи гравці занадто далеко один від одного
     */
    public boolean isTooFar() {
        if (binder == null || binder.isRemoved() || target == null || target.isRemoved()) {
            return true;
        }
        return binder.distanceTo(target) > MAX_DISTANCE;
    }

    /**
     * Перевіряємо чи бувши пройти в полі зору
     */
    public boolean isTargetInBingerView() {
        if (binder == null || binder.isRemoved() || target == null || target.isRemoved()) {
            return false;
        }

        // Перевіряємо, чи гравець позаду бувши та у її полі зору
        Vec3 binderLook = binder.getForward();
        Vec3 toTarget = target.getEyePosition().subtract(binder.getEyePosition()).normalize();

        // Якщо кут між поглядом бувси та гравцем менше 90 градусів
        double dot = binderLook.dot(toTarget);
        if (dot > 0) {
            // Гравець у полі зору
            return true;
        }

        return false;
    }

    /**
     * Перевіряємо чи зв'язування завершено
     */
    public boolean isBindingComplete() {
        return bindingTicks >= BINDING_DURATION_TICKS;
    }
}
