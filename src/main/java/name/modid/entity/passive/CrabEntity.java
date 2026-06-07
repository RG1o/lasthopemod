package name.modid.entity.passive;

import eu.pb4.polymer.core.api.entity.PolymerEntity;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.RandomSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.*;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.Heightmap;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import xyz.nucleoid.packettweaker.PacketContext;

import java.util.List;

public class CrabEntity extends Animal implements PolymerEntity {

    public static EntityType<CrabEntity> TYPE;

    public enum Variant {
        YELLOW("prisma:mobs/crab/crab1/move"),
        RED   ("prisma:mobs/crab/crab2/move"),
        BROWN ("prisma:mobs/crab/crab3/move"),
        CYAN  ("prisma:mobs/crab/crab4/move"),
        BLUE  ("prisma:mobs/crab/crab5/move");

        public final String model;
        Variant(String model) { this.model = model; }

        public static Variant random(RandomSource rng) {
            int r = rng.nextInt(21);
            if (r < 5)  return YELLOW;
            if (r < 10) return RED;
            if (r < 15) return BROWN;
            if (r < 20) return CYAN;
            return BLUE;
        }
    }

    private Variant variant;

    public static EntityType<CrabEntity> register() {
        ResourceLocation id = ResourceLocation.fromNamespaceAndPath("lasthope", "crab");
        ResourceKey<EntityType<?>> key = ResourceKey.create(BuiltInRegistries.ENTITY_TYPE.key(), id);
        TYPE = Registry.register(
                BuiltInRegistries.ENTITY_TYPE, id,
                EntityType.Builder.<CrabEntity>of(CrabEntity::new, MobCategory.CREATURE)
                        .sized(0.9F, 0.5F)
                        .eyeHeight(0.35F)
                        .clientTrackingRange(8)
                        .build(key)
        );
        FabricDefaultAttributeRegistry.register(TYPE, createAttributes());
        SpawnPlacements.register(TYPE, SpawnPlacementTypes.ON_GROUND,
                Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, CrabEntity::checkSpawnRules);
        return TYPE;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Animal.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 10.0)
                .add(Attributes.MOVEMENT_SPEED, 0.14)
                .add(Attributes.ARMOR, 2.0);
    }

    public static boolean checkSpawnRules(EntityType<? extends Mob> type, LevelAccessor level,
                                          EntitySpawnReason reason, BlockPos pos, RandomSource rng) {
        return level.getBlockState(pos.below()).is(Blocks.SAND)
                || level.getBlockState(pos.below()).is(Blocks.GRAVEL);
    }

    public CrabEntity(EntityType<? extends Animal> type, Level world) {
        super(type, world);
        this.variant = Variant.random(world.getRandom());
        this.setSilent(true);
        this.setInvisible(true);
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(0, new FloatGoal(this));
        this.goalSelector.addGoal(1, new WaterAvoidingRandomStrollGoal(this, 0.8));
        this.goalSelector.addGoal(2, new LookAtPlayerGoal(this,
                net.minecraft.world.entity.player.Player.class, 6.0F));
        this.goalSelector.addGoal(3, new RandomLookAroundGoal(this));
    }

    @Override
    public @NotNull EntityType<?> getPolymerEntityType(PacketContext context) {
        return EntityType.POLAR_BEAR;
    }

    @Override
    public void modifyRawTrackedData(List<SynchedEntityData.DataValue<?>> data,
                                     ServerPlayer player, boolean initial) {
        PolymerEntity.super.modifyRawTrackedData(data, player, initial);
    }

    @Override
    public boolean isFood(ItemStack stack) {
        return false;
    }

    @Override
    public @Nullable AgeableMob getBreedOffspring(ServerLevel level, AgeableMob other) {
        return null;
    }

    @Override protected @Nullable SoundEvent getAmbientSound() { return null; }
    @Override protected @Nullable SoundEvent getHurtSound(DamageSource s) { return SoundEvents.SPIDER_HURT; }
    @Override protected @Nullable SoundEvent getDeathSound() { return SoundEvents.SPIDER_DEATH; }

    @Override
    protected void dropCustomDeathLoot(ServerLevel level, DamageSource source, boolean recentlyHit) {}

    @Override public @Nullable ItemStack getPickResult() { return ItemStack.EMPTY; }

    public Variant getVariant() { return variant; }
    public void setVariant(Variant v) { this.variant = v; }
}