package name.modid.item;

import eu.pb4.polymer.core.api.item.SimplePolymerItem;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import xyz.nucleoid.packettweaker.PacketContext;

public class TobaccoLeavesItem extends SimplePolymerItem {

    public static Item register() {
        ResourceLocation id = ResourceLocation.fromNamespaceAndPath("lasthope", "tobacco_leaves");
        ResourceKey<Item> key = ResourceKey.create(BuiltInRegistries.ITEM.key(), id);
        return Registry.register(BuiltInRegistries.ITEM, key,
                new TobaccoLeavesItem(new Item.Properties()
                        .setId(key)
                        .stacksTo(64)
                        .component(DataComponents.ITEM_MODEL, id)
                )
        );
    }

    public TobaccoLeavesItem(Properties properties) { super(properties); }

    @Override
    public Item getPolymerItem(ItemStack stack, PacketContext context) {
        return Items.LARGE_FERN;
    }
}