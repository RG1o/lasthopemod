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
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Display.ItemDisplay;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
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
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;
import xyz.nucleoid.packettweaker.PacketContext;

import java.util.List;

public class CookieJarBlock extends Block implements PolymerBlock {

    public static final EnumProperty<Direction> FACING = BlockStateProperties.HORIZONTAL_FACING;
    private static final VoxelShape SHAPE = Block.box(3, 0, 3, 13, 14, 13);

    public static CookieJarBlock register() {
        ResourceLocation id = ResourceLocation.fromNamespaceAndPath("lasthope", "cookie_jar");
        ResourceKey<Block> blockKey = ResourceKey.create(Registries.BLOCK, id);

        CookieJarBlock block = new CookieJarBlock(
                BlockBehaviour.Properties.of()
                        .strength(0.5f)
                        .sound(SoundType.GLASS)
                        .noOcclusion()
                        .setId(blockKey)
        );

        return Registry.register(BuiltInRegistries.BLOCK, blockKey, block);
    }

    public CookieJarBlock(Properties settings) {
        super(settings);
        this.registerDefaultState(this.defaultBlockState().setValue(FACING, Direction.NORTH));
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

    @Override
    protected void onPlace(BlockState state, Level world, BlockPos pos, BlockState oldState, boolean movedByPiston) {
        if (world instanceof ServerLevel serverLevel) {
            removeDisplay(serverLevel, pos);
            spawnDisplay(serverLevel, pos, state);
        }
        if (!state.is(oldState.getBlock())) {
            world.playSound(null, pos, SoundEvents.GLASS_PLACE, SoundSource.BLOCKS, 1f, 1.2f);
        }
    }

    @Override
    protected void affectNeighborsAfterRemoval(BlockState state, ServerLevel serverLevel, BlockPos pos, boolean movedByPiston) {
        removeDisplay(serverLevel, pos);
        super.affectNeighborsAfterRemoval(state, serverLevel, pos, movedByPiston);
    }

    private void spawnDisplay(ServerLevel world, BlockPos pos, BlockState state) {
        ItemDisplay display = new ItemDisplay(EntityType.ITEM_DISPLAY, world);
        display.setItemStack(new ItemStack(LastHope.COOKIE_JAR_ITEM));
        display.setItemTransform(ItemDisplayContext.FIXED);

        // Центруємо сутність
        display.setPos(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5);

        // Логіка повороту залежно від того, як гравець поставив блок
        float yaw = switch (state.getValue(FACING)) {
            case NORTH -> 180f;
            case SOUTH -> 0f;
            case WEST -> 90f;
            case EAST -> -90f;
            default -> 0f;
        };
        display.setYRot(yaw);

        world.addFreshEntity(display);
        display.addTag(displayTag(pos));
    }

    private void removeDisplay(ServerLevel world, BlockPos pos) {
        String tag = displayTag(pos);
        world.getEntities(EntityType.ITEM_DISPLAY, new AABB(pos).inflate(0.5),
                        e -> e.getTags().contains(tag))
                .forEach(Entity::discard);
    }

    private String displayTag(BlockPos pos) {
        return "jar_at_" + pos.toShortString();
    }

    @Override
    public BlockState getPolymerBlockState(BlockState state, PacketContext context) {
        // Як і в плиті — повертаємо бар'єр
        return Blocks.BARRIER.defaultBlockState();
    }

    @Override
    public List<ItemStack> getDrops(BlockState state, LootParams.Builder builder) {
        return List.of(new ItemStack(LastHope.COOKIE_JAR_ITEM));
    }
}