package name.modid.item;

import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Brightness;
import net.minecraft.world.entity.Display.ItemDisplay;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.AABB;

public class ServerLevelHelper {

    private static final String TORCH_TAG = "lasthope_glow_torch";

    public static void placeGlowTorch(ServerLevel level, BlockPos pos) {
        // Видаляємо попередній якщо є (захист від дублювання)
        level.getEntities(EntityType.ITEM_DISPLAY,
                new AABB(pos).inflate(0.5),
                e -> e.getTags().contains(torchTag(pos))
        ).forEach(net.minecraft.world.entity.Entity::discard);

        ItemStack stack = new ItemStack(Items.TORCH);
        stack.set(DataComponents.ITEM_MODEL,
                ResourceLocation.fromNamespaceAndPath("lasthope", "glow_torch"));

        ItemDisplay display = new ItemDisplay(EntityType.ITEM_DISPLAY, level);
        display.setPos(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5);
        display.setItemStack(stack);
        display.setItemTransform(ItemDisplayContext.FIXED);
        display.setTransformation(new com.mojang.math.Transformation(
                new org.joml.Vector3f(0f, 0f, 0f),
                new org.joml.Quaternionf(0f, 0f, 0f, 1f),
                new org.joml.Vector3f(1.001f, 1.001f, 1.001f),
                new org.joml.Quaternionf(0f, 0f, 0f, 1f)
        ));
        display.setBrightnessOverride(new Brightness(15, 15)); // sky:15, block:15
        display.setShadowRadius(0f);
        display.setShadowStrength(1f);
        display.addTag(torchTag(pos));

        level.addFreshEntity(display);
    }

    private static String torchTag(BlockPos pos) {
        return TORCH_TAG + "_" + pos.toShortString();
    }
}