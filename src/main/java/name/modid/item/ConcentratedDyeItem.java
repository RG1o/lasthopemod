package name.modid.item;

import eu.pb4.polymer.core.api.item.PolymerItem;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.alchemy.Potion;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.alchemy.Potions;
import xyz.nucleoid.packettweaker.PacketContext;
import java.util.Optional;
import java.util.List;

public class ConcentratedDyeItem extends Item implements PolymerItem {
    private final int dyeColor; // Змінна для зберігання кольору

    public ConcentratedDyeItem(Item.Properties properties, int color) {
        super(properties);
        this.dyeColor = color;
    }

    @Override
    public Item getPolymerItem(ItemStack itemStack, PacketContext context) {
        return Items.POTION;
    }

    @Override
    public ResourceLocation getPolymerItemModel(ItemStack itemStack, PacketContext context) {
        return null;
    }

    @Override
    public ItemStack getPolymerItemStack(ItemStack itemStack, TooltipFlag tooltipType, PacketContext context) {
        ItemStack stack = PolymerItem.super.getPolymerItemStack(itemStack, tooltipType, context);

        Holder<Potion> waterPotion = Potions.WATER;

        // Використовуємо dyeColor, який ми передали при реєстрації
        PotionContents contents = new PotionContents(
                Optional.of(waterPotion),
                Optional.of(this.dyeColor),
                List.of(),
                Optional.empty()
        );

        stack.set(DataComponents.POTION_CONTENTS, contents);
        stack.set(DataComponents.CUSTOM_NAME, itemStack.getHoverName());

        return stack;
    }
}