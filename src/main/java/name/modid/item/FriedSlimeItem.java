package name.modid.item;

import eu.pb4.polymer.core.api.item.PolymerItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.jetbrains.annotations.Nullable;
import xyz.nucleoid.packettweaker.PacketContext;

public class FriedSlimeItem extends Item implements PolymerItem {
    public FriedSlimeItem(Properties properties) {
        super(properties);
    }

    @Override
    public Item getPolymerItem(ItemStack itemStack, @Nullable PacketContext context) {
        // Клієнт побачить FriedSlime./gradlew runServer
        return Items.SLIME_BALL;
    }
}