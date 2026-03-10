package name.modid.item;

import eu.pb4.polymer.core.api.item.PolymerItem;
import net.minecraft.resources.ResourceLocation;
import xyz.nucleoid.packettweaker.PacketContext;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

public class CompositeItem extends Item implements PolymerItem {

    public CompositeItem(Properties properties) {
        super(properties);
    }

    @Override
    public Item getPolymerItem(ItemStack itemStack, PacketContext context) {
        return Items.RAW_COPPER;
    }

    @Override
    public ResourceLocation getPolymerItemModel(ItemStack itemStack, PacketContext context) {
        // Minecraft автоматично додасть "models/item/" до цього шляху
        return ResourceLocation.fromNamespaceAndPath("lasthope", "composite");
    }
}