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
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Display.ItemDisplay;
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
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.phys.AABB;
import xyz.nucleoid.packettweaker.PacketContext;

import java.util.List;

public class OldComputerBlock extends Block implements PolymerBlock {

    public static final EnumProperty<Direction> FACING = BlockStateProperties.HORIZONTAL_FACING;
    public static final BooleanProperty POWERED = BlockStateProperties.POWERED;

    public static OldComputerBlock register() {
        ResourceLocation id = ResourceLocation.fromNamespaceAndPath("lasthope", "old_computer");
        ResourceKey<Block> blockKey = ResourceKey.create(Registries.BLOCK, id);

        OldComputerBlock block = new OldComputerBlock(
                BlockBehaviour.Properties.of()
                        .strength(1.0f)
                        .sound(SoundType.METAL)
                        .noOcclusion()
                        .setId(blockKey)
        );

        Registry.register(BuiltInRegistries.BLOCK, blockKey, block);
        return block;
    }

    public OldComputerBlock(Properties settings) {
        super(settings);
        this.registerDefaultState(this.defaultBlockState()
                .setValue(FACING, Direction.NORTH)
                .setValue(POWERED, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, POWERED);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext ctx) {
        return this.defaultBlockState()
                .setValue(FACING, ctx.getHorizontalDirection().getOpposite())
                .setValue(POWERED, ctx.getLevel().hasNeighborSignal(ctx.getClickedPos()));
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


    private void spawnDisplay(ServerLevel world, BlockPos pos, BlockState state) {
        ItemDisplay display = new ItemDisplay(EntityType.ITEM_DISPLAY, world);
        display.setItemStack(new ItemStack(LastHope.OLD_COMPUTER_ITEM));
        display.setItemTransform(ItemDisplayContext.FIXED);

        display.setPos(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5);
        float yaw = switch (state.getValue(FACING)) {
            case NORTH -> 180f;
            case SOUTH -> 0f;
            case WEST -> 90f;
            case EAST -> -90f;
            default -> 0f;
        };
        display.setYRot(yaw);

        org.joml.Vector3f scale = new org.joml.Vector3f(2f, 2f, 2f);
        org.joml.Vector3f translation = new org.joml.Vector3f(0f, 0f, 0f); // 1 піксель від низу

        display.setTransformation(new com.mojang.math.Transformation(
                translation,
                new org.joml.Quaternionf(),
                scale,
                new org.joml.Quaternionf()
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
        return "oc_at_" + pos.toShortString();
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
        return List.of(new ItemStack(LastHope.OLD_COMPUTER_ITEM));
    }
}