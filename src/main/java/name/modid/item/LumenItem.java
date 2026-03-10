package name.modid.item;

import eu.pb4.polymer.core.api.item.PolymerItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import xyz.nucleoid.packettweaker.PacketContext;

public class LumenItem extends Item implements PolymerItem {
    public LumenItem(Properties properties) {
        super(properties);
    }

    @Override
    public Item getPolymerItem(ItemStack itemStack, PacketContext context) {
        // Підміняємо на аметист або зірку нижнього світу
        // Це те, що побачить клієнт, поки не завантажиться текстура
        return Items.AMETHYST_SHARD;
    }
}