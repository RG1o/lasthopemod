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

public class ShawarmaItem extends SimplePolymerItem {
    public static Item register() {
        ResourceLocation id = ResourceLocation.fromNamespaceAndPath("lasthope", "mutton_wrap");
        ResourceKey<Item> key = ResourceKey.create(BuiltInRegistries.ITEM.key(), ResourceLocation.fromNamespaceAndPath("lasthope", "shawarma"));

        return Registry.register(BuiltInRegistries.ITEM, key,
                new ShawarmaItem(new Item.Properties()
                        .setId(key)
                        .food(new FoodProperties.Builder()
                                .nutrition(12)
                                .saturationModifier(1.0f)
                                .build())
                        .component(DataComponents.ITEM_MODEL, id)
                )
        );
    }

    public ShawarmaItem(Properties properties) {
        super(properties);
    }

    @Override
    public Item getPolymerItem(ItemStack stack, PacketContext context) {
        return Items.RABBIT_STEW; // Бо шаурма — це майже як суп в лаваші :)
    }
}