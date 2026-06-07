package name.modid.entity.passive;

import de.tomalbrc.bil.api.AnimatedEntity;
import de.tomalbrc.bil.core.holder.entity.EntityHolder;
import de.tomalbrc.bil.core.model.Model;
import de.tomalbrc.bil.file.loader.AjBlueprintLoader;
import eu.pb4.polymer.virtualentity.api.attachment.EntityAttachment;
import name.modid.LastHope;
import name.modid.entity.goals.FlyingWanderGoal;
import name.modid.util.MovementRotatingHolder;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.ItemTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.control.FlyingMoveControl;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.navigation.FlyingPathNavigation;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.animal.FlyingAnimal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.pathfinder.PathType;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

public class RoyalButterfly extends Animal implements AnimatedEntity, FlyingAnimal {

    public static final ResourceLocation ID = ResourceLocation.fromNamespaceAndPath("lasthope", "large_butterfly");
    public static final Model MODEL = AjBlueprintLoader.load(ID);

    private static final float VIRUS_CHANCE = 0.015f;

    private final MovementRotatingHolder<RoyalButterfly> holder;

    // -------------------------------------------------------------------------
    // Registration
    // -------------------------------------------------------------------------

    public static EntityType<RoyalButterfly> register() {
        ResourceKey<EntityType<?>> key = ResourceKey.create(BuiltInRegistries.ENTITY_TYPE.key(), ID);

        EntityType<RoyalButterfly> type = Registry.register(
                BuiltInRegistries.ENTITY_TYPE,
                ID,
                EntityType.Builder.<RoyalButterfly>of(RoyalButterfly::new, MobCategory.AMBIENT)
                        .sized(0.3F, 0.3F)
                        .eyeHeight(0.15F)
                        .clientTrackingRange(10)
                        .build(key)
        );

        FabricDefaultAttributeRegistry.register(type, RoyalButterfly.createAttributes());

        SpawnPlacements.register(
                type,
                SpawnPlacementTypes.NO_RESTRICTIONS,
                Heightmap.Types.MOTION_BLOCKING,
                RoyalButterfly::checkSpawnRules
        );

        return type;
    }

    // -------------------------------------------------------------------------
    // Attributes
    // -------------------------------------------------------------------------

    public static AttributeSupplier.Builder createAttributes() {
        return Animal.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 2.0)
                .add(Attributes.FLYING_SPEED, 0.45)
                .add(Attributes.MOVEMENT_SPEED, 0.12);
    }

    // -------------------------------------------------------------------------
    // Spawn rules
    // -------------------------------------------------------------------------

    public static boolean checkSpawnRules(
            EntityType<? extends Mob> type,
            LevelAccessor level,
            EntitySpawnReason reason,
            BlockPos pos,
            RandomSource random
    ) {
        return level.canSeeSky(pos) && random.nextInt(4) == 0;
    }

    // -------------------------------------------------------------------------
    // Constructor
    // -------------------------------------------------------------------------

    public RoyalButterfly(EntityType<? extends Animal> entityType, Level level) {
        super(entityType, level);

        this.moveControl = new FlyingMoveControl(this, 1, true);

        this.setPathfindingMalus(PathType.DANGER_FIRE, -1.0F);
        this.setPathfindingMalus(PathType.WATER, -1.0F);
        this.setPathfindingMalus(PathType.WATER_BORDER, 16.0F);
        this.setPathfindingMalus(PathType.COCOA, -1.0F);
        this.setPathfindingMalus(PathType.FENCE, -1.0F);

        this.holder = new MovementRotatingHolder<>(this, MODEL);
        EntityAttachment.ofTicking(this.holder, this);
    }

    // -------------------------------------------------------------------------
    // AnimatedEntity
    // -------------------------------------------------------------------------

    @Override
    public EntityHolder<RoyalButterfly> getHolder() {
        return this.holder;
    }

    @Override
    public void tick() {
        super.tick();
        if (!this.level().isClientSide()) {
            this.holder.getAnimator().playAnimation("fly");
        }
    }

    // -------------------------------------------------------------------------
    // Goals
    // -------------------------------------------------------------------------

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(0, new FloatGoal(this));
        this.goalSelector.addGoal(1, new FlyingWanderGoal(this));
    }

    // -------------------------------------------------------------------------
    // Navigation
    // -------------------------------------------------------------------------

    @Override
    @NotNull
    protected PathNavigation createNavigation(Level level) {
        FlyingPathNavigation nav = new FlyingPathNavigation(this, level) {
            @Override
            public boolean isStableDestination(BlockPos pos) {
                return this.level.getBlockState(pos.below()).isAir();
            }
        };
        nav.setCanOpenDoors(false);
        nav.setCanFloat(false);
        return nav;
    }

    @Override
    public float getWalkTargetValue(BlockPos pos, LevelReader reader) {
        return reader.getBlockState(pos).isAir() ? 10.0F : 0.0F;
    }

    // -------------------------------------------------------------------------
    // Sounds
    // -------------------------------------------------------------------------

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.WIND_CHARGE_BURST.value();
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.BREEZE_WIND_CHARGE_BURST.value();
    }

    // -------------------------------------------------------------------------
    // Misc
    // -------------------------------------------------------------------------

    @Override
    protected void checkFallDamage(double d, boolean bl, BlockState state, BlockPos pos) {}

    @Override
    protected void playStepSound(BlockPos pos, BlockState state) {}

    @Override
    public boolean isFlying() {
        return !this.onGround();
    }

    @Override
    public boolean isFood(ItemStack stack) {
        return stack.is(ItemTags.FLOWERS);
    }

    @Override
    public boolean removeWhenFarAway(double d) {
        return !this.isLeashed() && !this.hasCustomName();
    }

    @Nullable
    @Override
    public AgeableMob getBreedOffspring(ServerLevel level, AgeableMob other) {
        return null;
    }

    @Override
    public void readAdditionalSaveData(ValueInput tag) {
        super.readAdditionalSaveData(tag);
    }

    @Override
    public void addAdditionalSaveData(ValueOutput tag) {
        super.addAdditionalSaveData(tag);
    }

    // -------------------------------------------------------------------------
    // Вірус при контакті
    // -------------------------------------------------------------------------

    @Override
    public void playerTouch(Player player) {
        super.playerTouch(player);

        if (this.level().isClientSide()) return;

        // WITHER використовується як маркер "вірусу" — тільки ванільні ефекти
        if (player.hasEffect(MobEffects.WITHER)) return;

        if (this.getRandom().nextFloat() < VIRUS_CHANCE) {
            // Маркер вірусу + висушування
            player.addEffect(new MobEffectInstance(
                    MobEffects.WITHER,
                    2400,  // 2 хвилини
                    0,
                    false,
                    true
            ));
            // Голод
            player.addEffect(new MobEffectInstance(
                    MobEffects.HUNGER,
                    2400,
                    1,
                    false,
                    true
            ));
            // Одразу -2 серця при зараженні
            player.hurt(player.damageSources().generic(), 4.0f);
        }
    }

    // -------------------------------------------------------------------------
    // Loot
    // -------------------------------------------------------------------------

    @Override
    protected void dropCustomDeathLoot(ServerLevel level, DamageSource source, boolean recentlyHit) {
        super.dropCustomDeathLoot(level, source, recentlyHit);
        if (recentlyHit && this.random.nextFloat() < 0.20F) {
            this.spawnAtLocation(level, new ItemStack(LastHope.EMPEROR_WING_PATTERN));
        }
    }
}