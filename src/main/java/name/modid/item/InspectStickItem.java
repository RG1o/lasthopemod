package name.modid.item;

import eu.pb4.polymer.core.api.item.PolymerItem;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.CustomData;
import xyz.nucleoid.packettweaker.PacketContext;
import org.jetbrains.annotations.Nullable;

public class InspectStickItem extends Item implements PolymerItem {

    public static final int MAX_DURABILITY = 5;

    public static Item register() {
        ResourceLocation id = ResourceLocation.fromNamespaceAndPath("lasthope", "inspect_stick");
        ResourceKey<Item> key = ResourceKey.create(BuiltInRegistries.ITEM.key(), id);
        return Registry.register(BuiltInRegistries.ITEM, key,
                new InspectStickItem(new Item.Properties().setId(key).stacksTo(1)));
    }

    public InspectStickItem(Properties properties) {
        super(properties);
    }

    @Override
    public Item getPolymerItem(ItemStack itemStack, @Nullable PacketContext context) {
        return Items.STICK;
    }

    public static int getDurability(ItemStack stack) {
        CustomData data = stack.get(DataComponents.CUSTOM_DATA);
        if (data == null) return MAX_DURABILITY;
        CompoundTag tag = data.copyTag();
        if (!tag.contains("InspectDur")) return MAX_DURABILITY;
        return tag.getIntOr("InspectDur", MAX_DURABILITY);
    }

    public static void setDurability(ItemStack stack, int value) {
        stack.update(DataComponents.CUSTOM_DATA,
                CustomData.EMPTY,
                existing -> {
                    CompoundTag tag = existing.copyTag();
                    tag.putInt("InspectDur", Math.max(0, value));
                    return CustomData.of(tag);
                });
    }
}