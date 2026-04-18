package name.modid.item;

import eu.pb4.polymer.core.api.item.SimplePolymerItem;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.component.DataComponents;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import xyz.nucleoid.packettweaker.PacketContext;

public class RicePanicleItem extends SimplePolymerItem {

    public static Item register() {
        ResourceLocation id = ResourceLocation.fromNamespaceAndPath("lasthope", "rice_panicle");
        ResourceKey<Item> key = ResourceKey.create(BuiltInRegistries.ITEM.key(), id);

        return Registry.register(BuiltInRegistries.ITEM, key,
                new RicePanicleItem(new Item.Properties()
                        .setId(key)
                        .stacksTo(64)
                        .food(new FoodProperties.Builder()
                                .nutrition(2)
                                .saturationModifier(0.3f)
                                .build())
                        .component(DataComponents.ITEM_MODEL, id)
                )
        );
    }

    public RicePanicleItem(Properties properties) {
        super(properties);
    }

    @Override
    public Item getPolymerItem(ItemStack stack, PacketContext context) {
        return Items.WHEAT;
    }
}