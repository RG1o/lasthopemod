package name.modid.item;

import eu.pb4.polymer.core.api.item.PolymerItem;
import name.modid.LastHope;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import xyz.nucleoid.packettweaker.PacketContext;

public class CookieJarItem extends Item implements PolymerItem {

    public static Item register() {
        ResourceLocation id = ResourceLocation.fromNamespaceAndPath("lasthope", "cookie_jar");
        ResourceKey<Item> key = ResourceKey.create(BuiltInRegistries.ITEM.key(), id);

        CookieJarItem item = new CookieJarItem(new Item.Properties()
                .setId(key)
                .stacksTo(64)
                .component(DataComponents.ITEM_MODEL, id)
        );

        return Registry.register(BuiltInRegistries.ITEM, key, item);
    }

    public CookieJarItem(Properties properties) {
        super(properties);
    }

    @Override
    public @NotNull Item getPolymerItem(ItemStack itemStack, @Nullable PacketContext context) {
        return Items.GLASS;
    }

    // ДОДАЄМО ЦЕЙ МЕТОД, ЩОБ БЛОК СТАВИВСЯ
    @Override
    public @NotNull InteractionResult useOn(UseOnContext context) {
        Level level = context.getLevel();
        Player player = context.getPlayer();
        // Рахуємо позицію, куди ставимо (сусідній блок від того, по якому клікнули)
        BlockPos pos = context.getClickedPos().relative(context.getClickedFace());

        if (level.isClientSide()) return InteractionResult.SUCCESS;
        if (player == null) return InteractionResult.PASS;

        // Перевіряємо, чи там повітря (або можна замінити)
        if (level.getBlockState(pos).isAir() || level.getBlockState(pos).canBeReplaced()) {
            // Ставимо блок банки
            level.setBlock(pos, LastHope.COOKIE_JAR_BLOCK.defaultBlockState(), 3);

            // Забираємо предмет у гравця (якщо не в креативі)
            if (!player.isCreative()) {
                context.getItemInHand().shrink(1);
            }

            return InteractionResult.CONSUME;
        }

        return InteractionResult.PASS;
    }
}