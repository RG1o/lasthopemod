package name.modid.item;

import eu.pb4.polymer.core.api.item.PolymerItem;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import xyz.nucleoid.packettweaker.PacketContext;
import org.jetbrains.annotations.Nullable;

public class TomatoItem extends Item implements PolymerItem {

    public TomatoItem(Properties properties) {
        // Додаємо властивості їжі безпосередньо в конструктор
        super(properties.food(new FoodProperties.Builder()
                .nutrition(2)          // Відновлює 1 "стегенце" (2 одиниці голоду)
                .saturationModifier(0.3f)   // Невеличке насичення (як у яблука чи буряка)
                .build()));
    }

    @Override
    public Item getPolymerItem(ItemStack itemStack, @Nullable PacketContext context) {
        // Клієнт без ресурспака бачитиме буряк
        return Items.BEETROOT;
    }
}