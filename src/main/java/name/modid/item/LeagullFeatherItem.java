package name.modid.item;

import eu.pb4.polymer.core.api.item.PolymerItem;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.jetbrains.annotations.Nullable;
import xyz.nucleoid.packettweaker.PacketContext;

public class LeagullFeatherItem extends Item implements PolymerItem {

    public static Item register() {
        ResourceLocation id = ResourceLocation.fromNamespaceAndPath("lasthope", "leagull_feather");
        ResourceKey<Item> key = ResourceKey.create(BuiltInRegistries.ITEM.key(), id);
        return Registry.register(BuiltInRegistries.ITEM, key, new CoinItem(new Item.Properties().setId(key).stacksTo(64)));
    }

    public LeagullFeatherItem(Properties properties) {
        super(properties);
    }

    @Override
    public Item getPolymerItem(ItemStack itemStack, @Nullable PacketContext context) {
        // Клієнт побачить золотий самородок
        return Items.FEATHER;
    }
}