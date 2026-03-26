package name.modid.item;

import eu.pb4.polymer.core.api.item.PolymerItem;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import xyz.nucleoid.packettweaker.PacketContext;
import org.jetbrains.annotations.Nullable;

public class CutterItem extends Item implements PolymerItem {

    public static Item register() {
        ResourceLocation id = ResourceLocation.fromNamespaceAndPath("lasthope", "cutter");
        ResourceKey<Item> key = ResourceKey.create(BuiltInRegistries.ITEM.key(), id);
        return Registry.register(BuiltInRegistries.ITEM, key, new CutterItem(new Item.Properties().setId(key).stacksTo(1)));
    }

    public CutterItem(Properties properties) {
        super(properties);
    }

    @Override
    public Item getPolymerItem(ItemStack itemStack, @Nullable PacketContext context) {
        // Клієнт побачить золотий самородок
        return Items.IRON_SWORD;
    }
}