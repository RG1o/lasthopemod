package name.modid.item;

import eu.pb4.polymer.core.api.item.SimplePolymerItem;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import xyz.nucleoid.packettweaker.PacketContext;

public class CabbageRollsItem extends SimplePolymerItem {
    public static Item register() {
        ResourceLocation id = ResourceLocation.fromNamespaceAndPath("lasthope", "cabbage_rolls");
        ResourceKey<Item> key = ResourceKey.create(BuiltInRegistries.ITEM.key(), id);

        return Registry.register(BuiltInRegistries.ITEM, key,
                new CabbageRollsItem(new Item.Properties()
                        .setId(key)
                        .food(new FoodProperties.Builder()
                                .nutrition(8)
                                .saturationModifier(0.8f)
                                .build())
                        .component(DataComponents.ITEM_MODEL, id)
                )
        );
    }

    public CabbageRollsItem(Properties properties) {
        super(properties);
    }

    @Override
    public Item getPolymerItem(ItemStack stack, PacketContext context) {
        return Items.RABBIT_FOOT;
    }
}