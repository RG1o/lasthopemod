package name.modid.block;

import eu.pb4.polymer.core.api.block.PolymerBlock;
import name.modid.LastHope;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Registry;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Display.ItemDisplay;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.player.Player;
import xyz.nucleoid.packettweaker.PacketContext;

import java.util.List;

public class OldCameraBlock extends Block implements PolymerBlock {

    public static final EnumProperty<Direction> FACING = BlockStateProperties.HORIZONTAL_FACING;

    private static Item CAMERA_ITEM;

    public static OldCameraBlock register() {
        ResourceLocation id = ResourceLocation.fromNamespaceAndPath("lasthope", "old_camera");
        ResourceKey<Block> blockKey = ResourceKey.create(Registries.BLOCK, id);

        OldCameraBlock block = new OldCameraBlock(
                BlockBehaviour.Properties.of()
                        .strength(0.5f)
                        .sound(SoundType.METAL)
                        .noOcclusion()
                        .setId(blockKey)
        );

        Registry.register(BuiltInRegistries.BLOCK, blockKey, block);
        // Предмет НЕ реєструємо тут — це робить OldCameraItem.register()
        return block;
    }

    public OldCameraBlock(Properties settings) {
        super(settings);
        this.registerDefaultState(this.defaultBlockState().setValue(FACING, Direction.NORTH));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext ctx) {
        return this.defaultBlockState().setValue(FACING, ctx.getHorizontalDirection().getOpposite());
    }

    @Override
    protected void onPlace(BlockState state, Level world, BlockPos pos, BlockState oldState, boolean movedByPiston) {
        if (world instanceof ServerLevel serverLevel) {
            removeDisplay(serverLevel, pos);
            spawnDisplay(serverLevel, pos, state);
        }
    }

    @Override
    protected void affectNeighborsAfterRemoval(BlockState state, ServerLevel serverLevel, BlockPos pos, boolean movedByPiston) {
        removeDisplay(serverLevel, pos);
        super.affectNeighborsAfterRemoval(state, serverLevel, pos, movedByPiston);
    }

    @Override
    public InteractionResult useWithoutItem(BlockState state, Level world, BlockPos pos,
                                            Player player, BlockHitResult hit) {
        if (!world.isClientSide()) {
            world.playSound(null, pos.getX(), pos.getY(), pos.getZ(),
                    SoundEvents.UI_BUTTON_CLICK, SoundSource.BLOCKS, 0.4f, 2.0f);
            if (world instanceof ServerLevel serverLevel) {
                serverLevel.sendParticles(
                        ParticleTypes.EXPLOSION,
                        pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5,
                        1, 0.0, 0.0, 0.0, 0.0
                );
            }
        }
        return InteractionResult.SUCCESS;
    }

    private void spawnDisplay(ServerLevel world, BlockPos pos, BlockState state) {
        ItemDisplay display = new ItemDisplay(EntityType.ITEM_DISPLAY, world);
        display.setItemStack(new ItemStack(LastHope.OLD_CAMERA_ITEM));
        display.setItemTransform(ItemDisplayContext.FIXED);
        display.setPos(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5);

        float yaw = switch (state.getValue(FACING)) {
            case NORTH -> 180f;
            case SOUTH -> 0f;
            case WEST -> 90f;
            case EAST -> -90f;
            default -> 0f;
        };
        display.setYRot(yaw);

        // Масштаб і позиція — підбери під свою модель
        display.setTransformation(new com.mojang.math.Transformation(
                new org.joml.Vector3f(0f, 0.35f, 0f),      // 1. Translation: піднімаємо центр на 0.35
                new org.joml.Quaternionf(),               // 2. Поворот
                new org.joml.Vector3f(2.5f, 2.5f, 2.5f),  // 3. Scale: X=1 (ширина), Y=1.7 (висота), Z=1 (глибина)
                new org.joml.Quaternionf()                // 4. Поворот
        ));


        display.addTag(displayTag(pos));
        world.addFreshEntity(display);
    }

    private void removeDisplay(ServerLevel world, BlockPos pos) {
        world.getEntities(EntityType.ITEM_DISPLAY,
                        new AABB(pos).inflate(1.0),
                        e -> e.getTags().contains(displayTag(pos)))
                .forEach(Entity::discard);
    }

    private String displayTag(BlockPos pos) {
        return "cam_at_" + pos.toShortString();
    }

    @Override
    public BlockState getPolymerBlockState(BlockState state, PacketContext context) {
        return Blocks.BARRIER.defaultBlockState();
    }

    @Override
    public BlockState getPolymerBreakEventBlockState(BlockState state, PacketContext context) {
        return Blocks.IRON_BLOCK.defaultBlockState();
    }
    @Override
    public List<ItemStack> getDrops(BlockState state, LootParams.Builder builder) {
        return List.of(new ItemStack(LastHope.OLD_CAMERA_ITEM));
    }
}