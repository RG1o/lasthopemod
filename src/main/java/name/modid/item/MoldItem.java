package name.modid.item;

import eu.pb4.polymer.core.api.item.PolymerItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import xyz.nucleoid.packettweaker.PacketContext;

public class MoldItem extends Item implements PolymerItem {
    public MoldItem(Properties properties) { super(properties); }

    @Override
    public Item getPolymerItem(ItemStack itemStack, PacketContext context) {
        return Items.BRICK; // Клієнт побачить цеглу, якщо не завантажить текстуру
    }
}