package name.modid.item;

import eu.pb4.polymer.core.api.item.PolymerItem;
import net.minecraft.world.item.BlockItem; // Використовуємо BlockItem замість Aliased
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import xyz.nucleoid.packettweaker.PacketContext;
import org.jetbrains.annotations.Nullable;
import name.modid.LastHope;

public class TomatoSeedsItem extends BlockItem implements PolymerItem {

    public TomatoSeedsItem(Item.Properties properties) {
        // Передаємо БЛОК (рослину) та властивості предмета
        super(LastHope.TOMATO_CROP, properties);
    }

    @Override
    public Item getPolymerItem(ItemStack itemStack, @Nullable PacketContext context) {
        // Те, що бачить гравець без мода
        return Items.PUMPKIN_SEEDS;
    }
}