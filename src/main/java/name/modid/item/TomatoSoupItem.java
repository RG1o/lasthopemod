package name.modid.item;

import eu.pb4.polymer.core.api.item.PolymerItem;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import xyz.nucleoid.packettweaker.PacketContext;
import org.jetbrains.annotations.Nullable;

public class TomatoSoupItem extends Item implements PolymerItem {

    public static Item register() {
        ResourceLocation id = ResourceLocation.fromNamespaceAndPath("lasthope", "tomato_soup");
        ResourceKey<Item> key = ResourceKey.create(BuiltInRegistries.ITEM.key(), id);
        return Registry.register(BuiltInRegistries.ITEM, key, new TomatoSoupItem(new Item.Properties().setId(key).stacksTo(1)));
    }

    public TomatoSoupItem(Properties properties) {
        // Додаємо параметри їжі до властивостей
        super(properties.food(new FoodProperties.Builder()
                        .nutrition(6)          // Відновлює 3 одиниці голоду
                        .saturationModifier(0.6f)   // Насичення
                        .build())
                .stacksTo(1));         // Супи зазвичай не стакаються
    }

    @Override
    public Item getPolymerItem(ItemStack itemStack, @Nullable PacketContext context) {
        // Клієнт без ресурспака бачить буряковий суп
        return Items.BEETROOT_SOUP;
    }

    @Override
    public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity entity) {
        // Викликаємо стандартну логіку поїдання
        ItemStack resultStack = super.finishUsingItem(stack, level, entity);

        // Якщо це гравець і він не в креативі — повертаємо порожню миску
        if (entity instanceof net.minecraft.world.entity.player.Player player && !player.getAbilities().instabuild) {
            return new ItemStack(Items.BOWL);
        }

        return resultStack;
    }
}