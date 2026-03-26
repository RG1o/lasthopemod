package name.modid.item;

import eu.pb4.polymer.core.api.item.PolymerItem;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import xyz.nucleoid.packettweaker.PacketContext;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

public class CompressedPaperItem extends Item implements PolymerItem {

    public static Item register() {
        ResourceLocation id = ResourceLocation.fromNamespaceAndPath("lasthope", "compressed_paper");
        ResourceKey<Item> key = ResourceKey.create(BuiltInRegistries.ITEM.key(), id);
        return Registry.register(BuiltInRegistries.ITEM, key, new CompressedPaperItem(new Item.Properties().setId(key)));
    }

    public CompressedPaperItem(Properties properties) {
        super(properties);
    }

    @Override
    public Item getPolymerItem(ItemStack itemStack, PacketContext context) {
        return Items.PAPER;
    }

    @Override
    public ResourceLocation getPolymerItemModel(ItemStack itemStack, PacketContext context) {
        return ResourceLocation.fromNamespaceAndPath("lasthope", "compressed_paper");
    }
}