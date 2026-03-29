//package name.modid.item;
//
//import eu.pb4.polymer.core.api.item.PolymerItem;
//import net.minecraft.core.Registry;
//import net.minecraft.core.component.DataComponents;
//import net.minecraft.core.registries.BuiltInRegistries;
//import net.minecraft.resources.ResourceKey;
//import net.minecraft.resources.ResourceLocation;
//import net.minecraft.world.item.Item;
//import net.minecraft.world.item.ItemStack;
//import net.minecraft.world.item.Items;
//import org.jetbrains.annotations.NotNull;
//import org.jetbrains.annotations.Nullable;
//import xyz.nucleoid.packettweaker.PacketContext;
//
//public class PrismarineIngotItem extends Item implements PolymerItem {
//
//    public static PrismarineIngotItem register() {
//        ResourceLocation id = ResourceLocation.fromNamespaceAndPath("lasthope", "prismarine_ingot");
//        ResourceKey<Item> key = ResourceKey.create(BuiltInRegistries.ITEM.key(), id);
//
//        PrismarineIngotItem item = new PrismarineIngotItem(new Item.Properties()
//                .setId(key)
//                .stacksTo(64)
//                .component(DataComponents.ITEM_MODEL, id)
//        );
//
//        return Registry.register(BuiltInRegistries.ITEM, key, item);
//    }
//
//    public PrismarineIngotItem(Properties properties) {
//        super(properties);
//    }
//
//    @Override
//    public @NotNull Item getPolymerItem(ItemStack itemStack, @Nullable PacketContext context) {
//        return Items.PRISMARINE_SHARD;
//    }
//}