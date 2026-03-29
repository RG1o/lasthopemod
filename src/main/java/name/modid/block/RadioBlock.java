package name.modid.block;

import eu.pb4.polymer.core.api.block.PolymerBlock;
import name.modid.LastHope;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;
import xyz.nucleoid.packettweaker.PacketContext;

public class RadioBlock extends Block implements PolymerBlock {
    public static final EnumProperty<Direction> FACING = BlockStateProperties.HORIZONTAL_FACING;
    protected static final VoxelShape SHAPE = Block.box(2.0, 0.0, 4.0, 14.0, 10.0, 12.0);

    public static Block register() {
        // 1. Створюємо ключ реєстрації заздалегідь
        ResourceKey<Block> blockKey = ResourceKey.create(
                Registries.BLOCK,
                ResourceLocation.fromNamespaceAndPath("lasthope", "radio")
        );

        // 2. Реєструємо блок, передаючи цей ключ у .id()
        return Registry.register(
                BuiltInRegistries.BLOCK,
                blockKey,
                new RadioBlock(BlockBehaviour.Properties.of()
                        .mapColor(MapColor.METAL)
                        .strength(1.5f)
                        .noOcclusion()
                        .setId(blockKey) // ОСЬ ЦЕЙ РЯДОК ВИПРАВЛЯЄ ТВОЮ ПОМИЛКУ
                )
        );
    }

    public RadioBlock(BlockBehaviour.Properties properties) {
        super(properties);
    }


    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING);
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter world, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    @Nullable
    @Override
    public BlockState getStateForPlacement(BlockPlaceContext ctx) {
        return this.defaultBlockState().setValue(FACING, ctx.getHorizontalDirection().getOpposite());
    }

    // ВИПРАВЛЕНО: У 1.21.1 onPlace тепер protected
    @Override
    protected void onPlace(BlockState state, Level world, BlockPos pos, BlockState oldState, boolean movedByPiston) {
        if (world instanceof ServerLevel serverLevel) {
            spawnDisplay(serverLevel, pos, state);
        }
    }

    @Override
    protected void affectNeighborsAfterRemoval(BlockState state, ServerLevel serverLevel, BlockPos pos, boolean movedByPiston) {
        removeDisplay(serverLevel, pos);
        super.affectNeighborsAfterRemoval(state, serverLevel, pos, movedByPiston);
    }

    private void spawnDisplay(ServerLevel world, BlockPos pos, BlockState state) {
        Display.ItemDisplay display = new Display.ItemDisplay(EntityType.ITEM_DISPLAY, world);

        ItemStack displayStack = new ItemStack(LastHope.RADIO_ITEM);
        display.setItemStack(displayStack);
        display.setItemTransform(ItemDisplayContext.FIXED);

        display.setPos(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5);

        float yaw = switch (state.getValue(FACING)) {
            case SOUTH -> 0f;
            case WEST -> 90f;
            case EAST -> -90f;
            default -> 180f;
        };
        display.setYRot(yaw);
        display.setTransformation(com.mojang.math.Transformation.identity());

        // ВИПРАВЛЕНО: Використовуємо однаковий формат тегу
        display.addTag("radio_at_" + pos.toShortString());

        world.addFreshEntity(display);
    }

    private void removeDisplay(ServerLevel world, BlockPos pos) {
        // ВИПРАВЛЕНО: Тег має бути ідентичним тому, що в spawnDisplay
        String tag = "radio_at_" + pos.toShortString();

        // Шукаємо в радіусі блоку
        world.getEntities(EntityType.ITEM_DISPLAY, new AABB(pos), e -> e.getTags().contains(tag))
                .forEach(e -> e.discard());
    }

    // ВИПРАВЛЕНО: Додано PacketContext в аргументи методу PolymerBlock
    @Override
    public BlockState getPolymerBlockState(BlockState state, PacketContext context) {
        return Blocks.BARRIER.defaultBlockState();
    }
}