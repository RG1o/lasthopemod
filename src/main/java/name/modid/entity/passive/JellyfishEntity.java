package name.modid.entity.passive;

import eu.pb4.polymer.core.api.entity.PolymerEntity;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.RandomSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.RandomSwimmingGoal;
import net.minecraft.world.entity.animal.WaterAnimal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.pathfinder.PathType;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import xyz.nucleoid.packettweaker.PacketContext;

import java.util.List;

public class JellyfishEntity extends WaterAnimal implements PolymerEntity {

    public static EntityType<JellyfishEntity> TYPE;

    public enum Variant {
        BLUE  ("prisma:mobs/jellyfish/blue"),
        GREEN ("prisma:mobs/jellyfish/green"),
        ORANGE("prisma:mobs/jellyfish/orange"),
        PINK  ("prisma:mobs/jellyfish/pink"),
        WHITE ("prisma:mobs/jellyfish/white");

        public final String model;
        Variant(String model) { this.model = model; }

        public static Variant random(RandomSource rng) {
            Variant[] v = values();
            return v[rng.nextInt(v.length)];
        }
    }

    private Variant variant;

    public static EntityType<JellyfishEntity> register() {
        ResourceLocation id = ResourceLocation.fromNamespaceAndPath("lasthope", "jellyfish");
        ResourceKey<EntityType<?>> key = ResourceKey.create(BuiltInRegistries.ENTITY_TYPE.key(), id);
        TYPE = Registry.register(
                BuiltInRegistries.ENTITY_TYPE, id,
                EntityType.Builder.<JellyfishEntity>of(JellyfishEntity::new, MobCategory.WATER_CREATURE)
                        .sized(0.6F, 0.6F)
                        .eyeHeight(0.3F)
                        .clientTrackingRange(8)
                        .build(key)
        );
        FabricDefaultAttributeRegistry.register(TYPE, createAttributes());
        SpawnPlacements.register(TYPE, SpawnPlacementTypes.IN_WATER,
                Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                JellyfishEntity::checkSpawnRules);
        return TYPE;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return WaterAnimal.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 6.0)
                .add(Attributes.MOVEMENT_SPEED, 0.12);
    }

    public static boolean checkSpawnRules(EntityType<? extends Mob> type, LevelAccessor level,
                                          EntitySpawnReason reason, BlockPos pos, RandomSource rng) {
        return level.getBlockState(pos).is(Blocks.WATER)
                && level.getBlockState(pos.above()).is(Blocks.WATER);
    }

    public JellyfishEntity(EntityType<? extends WaterAnimal> type, Level world) {
        super(type, world);
        this.variant = Variant.random(world.getRandom());
        this.setSilent(true);
        this.setInvisible(true);
        this.setPathfindingMalus(PathType.WATER, 0.0F);
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(0, new RandomSwimmingGoal(this, 1.0, 40));
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (!this.level().isClientSide() && this.tickCount % 20 == 0) {
            this.level().getEntitiesOfClass(Player.class,
                    this.getBoundingBox().inflate(1.5),
                    p -> !p.isCreative() && !p.isSpectator()
            ).forEach(player ->
                    player.hurt(this.damageSources().mobAttack(this), 2.0F)
            );
        }
    }

    @Override
    public @NotNull EntityType<?> getPolymerEntityType(PacketContext context) {
        return EntityType.COD;
    }

    @Override
    public void modifyRawTrackedData(List<SynchedEntityData.DataValue<?>> data,
                                     ServerPlayer player, boolean initial) {
        PolymerEntity.super.modifyRawTrackedData(data, player, initial);
    }

    @Override protected @Nullable SoundEvent getAmbientSound() { return null; }
    @Override protected @Nullable SoundEvent getHurtSound(DamageSource s) { return SoundEvents.SQUID_HURT; }
    @Override protected @Nullable SoundEvent getDeathSound() { return SoundEvents.SQUID_DEATH; }

    @Override public @Nullable ItemStack getPickResult() { return ItemStack.EMPTY; }

    public Variant getVariant() { return variant; }
    public void setVariant(Variant v) { this.variant = v; }
}