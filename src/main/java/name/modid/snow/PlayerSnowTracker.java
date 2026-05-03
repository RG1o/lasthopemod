package name.modid.snow;

import net.minecraft.core.BlockPos;
import java.util.HashSet;
import java.util.Set;

public class PlayerSnowTracker {

    private static final Set<Long> playerPlacedSnow = new HashSet<>();

    public static void markPlaced(BlockPos pos) {
        playerPlacedSnow.add(pos.asLong());
    }

    public static boolean isPlayerPlaced(BlockPos pos) {
        return playerPlacedSnow.contains(pos.asLong());
    }

    public static void remove(BlockPos pos) {
        playerPlacedSnow.remove(pos.asLong());
    }
}
