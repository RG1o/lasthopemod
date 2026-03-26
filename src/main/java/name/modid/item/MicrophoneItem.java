package name.modid.item; // Заміни на свій пакет

import eu.pb4.polymer.core.api.item.PolymerItem;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import xyz.nucleoid.packettweaker.PacketContext;

public class MicrophoneItem extends Item implements PolymerItem {

    public static Item register() {
        // Змінили назву на microphone, залишили namespace lasthope
        ResourceLocation id = ResourceLocation.fromNamespaceAndPath("lasthope", "microphone");
        ResourceKey<Item> key = ResourceKey.create(BuiltInRegistries.ITEM.key(), id);

        // Встановили stacksTo(1), оскільки мікрофон логічніше носити по одному
        return Registry.register(BuiltInRegistries.ITEM, key, new MicrophoneItem(new Item.Properties().setId(key).stacksTo(1)));
    }

    public MicrophoneItem(Properties properties) {
        super(properties);
    }

    @Override
    public Item getPolymerItem(ItemStack itemStack, PacketContext context) {
        // Підміняємо на залізний злиток (або Items.STICK).
        // Це база, на яку потім накладеться текстура мікрофона з ресурспаку
        return Items.IRON_INGOT;
    }
}