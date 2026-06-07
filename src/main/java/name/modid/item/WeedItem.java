package name.modid.item;

import eu.pb4.polymer.core.api.item.PolymerItem;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import xyz.nucleoid.packettweaker.PacketContext;

public class WeedItem extends Item implements PolymerItem {

    public static Item register() {
        ResourceLocation id = ResourceLocation.fromNamespaceAndPath("lasthope", "weed");
        ResourceKey<Item> key = ResourceKey.create(BuiltInRegistries.ITEM.key(), id);
        return Registry.register(BuiltInRegistries.ITEM, key,
                new WeedItem(new Item.Properties()
                        .setId(key)
                        .stacksTo(16)
                        .food(new FoodProperties.Builder()
                                .nutrition(2)
                                .saturationModifier(0.1f)
                                .build())
                        .component(DataComponents.ITEM_MODEL, id)
                )
        );
    }

    public WeedItem(Properties properties) { super(properties); }

    @Override
    public @NotNull ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity entity) {
        ItemStack result = super.finishUsingItem(stack, level, entity);

        if (!level.isClientSide() && entity instanceof ServerPlayer sp) {
            sp.addEffect(new MobEffectInstance(MobEffects.SLOWNESS,   20 * 60,  0, false, true));
            sp.addEffect(new MobEffectInstance(MobEffects.LUCK,       20 * 120, 0, false, true));
            sp.addEffect(new MobEffectInstance(MobEffects.SATURATION, 20 * 30,  0, false, true));
            sp.addEffect(new MobEffectInstance(MobEffects.NAUSEA,     20 * 20,  0, false, true));
        }

        return result;
    }

    @Override
    public @NotNull Item getPolymerItem(ItemStack stack, @Nullable PacketContext context) {
        return Items.WHEAT;
    }
}