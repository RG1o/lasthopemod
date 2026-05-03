//package name.modid.entity;
//
//import de.tomalbrc.bil.api.AnimatedEntity;
//import de.tomalbrc.bil.core.holder.entity.EntityHolder;
//import de.tomalbrc.bil.core.holder.entity.living.LivingEntityHolder;
//import de.tomalbrc.bil.core.model.Model;
//import de.tomalbrc.bil.file.loader.AjBlueprintLoader;
//import eu.pb4.polymer.virtualentity.api.attachment.EntityAttachment;
//import net.minecraft.core.BlockPos;
//import net.minecraft.core.Registry;
//import net.minecraft.core.registries.BuiltInRegistries;
//import net.minecraft.core.registries.Registries;
//import net.minecraft.resources.ResourceKey;
//import net.minecraft.resources.ResourceLocation;
//import net.minecraft.server.level.ServerLevel;
//import net.minecraft.sounds.SoundEvent;
//import net.minecraft.sounds.SoundEvents;
//import net.minecraft.util.Mth;
//import net.minecraft.world.damagesource.DamageSource;
//import net.minecraft.world.entity.*;
//import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
//import net.minecraft.world.entity.ai.attributes.Attributes;
//import net.minecraft.world.entity.ai.control.FlyingMoveControl;
//import net.minecraft.world.entity.ai.control.LookControl;
//import net.minecraft.world.entity.ai.goal.BreedGoal;
//import net.minecraft.world.entity.ai.goal.FloatGoal;
//import net.minecraft.world.entity.ai.goal.FollowParentGoal;
//import net.minecraft.world.entity.ai.goal.Goal;
//import net.minecraft.world.entity.ai.navigation.FlyingPathNavigation;
//import net.minecraft.world.entity.ai.navigation.PathNavigation;
//import net.minecraft.world.entity.ai.util.AirAndWaterRandomPos;
//import net.minecraft.world.entity.ai.util.HoverRandomPos;
//import net.minecraft.world.entity.animal.Animal;
//import net.minecraft.world.entity.animal.FlyingAnimal;
//import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;
//import net.minecraft.world.item.ItemStack;
//import net.minecraft.world.level.Level;
//import net.minecraft.world.level.LevelReader;
//import net.minecraft.world.level.block.state.BlockState;
//import net.minecraft.world.level.pathfinder.Path;
//import net.minecraft.world.level.pathfinder.PathType;
//import net.minecraft.world.phys.Vec3;
//import org.jetbrains.annotations.NotNull;
//import org.jetbrains.annotations.Nullable;
//
//import java.util.EnumSet;
//
//public class DragonflyEntity extends Animal implements AnimatedEntity, FlyingAnimal {
//
//    public static EntityType<DragonflyEntity> TYPE;
//    public static final ResourceLocation ID = ResourceLocation.fromNamespaceAndPath("lasthope", "dragonfly");
//    public static final Model MODEL = AjBlueprintLoader.load(ID);
//
//    protected LivingEntityHolder<DragonflyEntity> holder;
//
//    @Override
//    public EntityHolder<DragonflyEntity> getHolder() {
//        return this.holder;
//    }
//
//    public DragonflyEntity(EntityType<DragonflyEntity> entityType, Level world) {
//        super(entityType, world);
//        this.moveControl = new FlyingMoveControl(this, 20, true);
//        this.lookControl = new DragonflyLookControl(this);
//        this.setPathfindingMalus(PathType.WATER, -1.0F);
//        this.setPathfindingMalus(PathType.DANGER_FIRE, -1.0F);
//        this.xpReward = 1;
//
//        this.holder = new LivingEntityHolder<>(this, MODEL);
//        EntityAttachment.ofTicking(this.holder, this);
//    }
//
//    // ── Реєстрація ──────────────────────────────────────────────────────────
//
//    public static EntityType<DragonflyEntity> register() {
//        ResourceLocation id = ResourceLocation.fromNamespaceAndPath("lasthope", "dragonfly");
//
//        TYPE = Registry.register(
//                BuiltInRegistries.ENTITY_TYPE,
//                id,
//                EntityType.Builder.<DragonflyEntity>of(DragonflyEntity::new, MobCategory.AMBIENT)
//                        .sized(0.6F, 0.5F)
//                        .eyeHeight(0.25F)
//                        .clientTrackingRange(8)
//                        .build(ResourceKey.create(Registries.ENTITY_TYPE, id))
//        );
//
//        FabricDefaultAttributeRegistry.register(TYPE, createAttributes());
//
//        return TYPE;
//    }
//
//    // ── Атрибути ─────────────────────────────────────────────────────────────
//
//    public static AttributeSupplier.Builder createAttributes() {
//        return Animal.createAnimalAttributes()
//                .add(Attributes.MAX_HEALTH, 8.0D)
//                .add(Attributes.FOLLOW_RANGE, 16.0D)
//                .add(Attributes.FLYING_SPEED, 1.0D)
//                .add(Attributes.MOVEMENT_SPEED, 0.1D);
//    }
//
//    // ── Навігація ────────────────────────────────────────────────────────────
//
//    @Override
//    protected @NotNull PathNavigation createNavigation(Level world) {
//        FlyingPathNavigation nav = new FlyingPathNavigation(this, world) {
//            public boolean isStableDestination(BlockPos pos) {
//                BlockState state = this.level.getBlockState(pos);
//                return state.isAir() || !state.blocksMotion();
//            }
//        };
//        nav.setCanOpenDoors(false);
//        nav.setCanFloat(false);
//        return nav;
//    }
//
//    @Override
//    public float getWalkTargetValue(BlockPos pos, LevelReader world) {
//        return world.getBlockState(pos).isAir() ? 10.0F : 0.0F;
//    }
//
//    // ── Цілі (AI) ────────────────────────────────────────────────────────────
//
//    @Override
//    protected void registerGoals() {
//        this.goalSelector.addGoal(1, new FloatGoal(this));
//        this.goalSelector.addGoal(2, new BreedGoal(this, 1.0D));
//        this.goalSelector.addGoal(3, new FollowParentGoal(this, 1.0D));
//        this.goalSelector.addGoal(4, new WanderAroundGoal());
//    }
//
//    // ── Різне ────────────────────────────────────────────────────────────────
//
//    @Override
//    public boolean isFood(ItemStack itemStack) {
//        return false;
//    }
//
//    @Override
//    public boolean canBeLeashed() {
//        return true;
//    }
//
//    @Override
//    public boolean isPushable() {
//        return false;
//    }
//
//    @Override
//    protected void checkFallDamage(double heightDifference, boolean onGround,
//                                   BlockState state, BlockPos landedPosition) {
//    }
//
//    @Override
//    public boolean isFlying() {
//        return !this.onGround();
//    }
//
//    @Override
//    public boolean isNoGravity() {
//        return true;
//    }
//
//    // ── Звуки ────────────────────────────────────────────────────────────────
//
//    @Override
//    public SoundEvent getAmbientSound() {
//        return SoundEvents.BEE_LOOP;
//    }
//
//    @Nullable
//    @Override
//    protected SoundEvent getHurtSound(DamageSource source) {
//        return SoundEvents.BEE_HURT;
//    }
//
//    @Nullable
//    @Override
//    protected SoundEvent getDeathSound() {
//        return SoundEvents.BEE_DEATH;
//    }
//
//    @Override
//    protected float getSoundVolume() {
//        return Mth.nextFloat(random, 0.25F, 0.5F);
//    }
//
//    @Override
//    public boolean removeWhenFarAway(double d) {
//        return !this.hasCustomName();
//    }
//
//    @Override
//    public AgeableMob getBreedOffspring(ServerLevel world, AgeableMob entity) {
//        return TYPE.create(world, EntitySpawnReason.BREEDING);
//    }
//
//    // ── LookControl ──────────────────────────────────────────────────────────
//
//    static class DragonflyLookControl extends LookControl {
//        DragonflyLookControl(Mob entity) {
//            super(entity);
//        }
//
//        @Override
//        protected boolean resetXRotOnTick() {
//            return true;
//        }
//    }
//
//    // ── Блукання (WanderAroundGoal) ──────────────────────────────────────────
//
//    class WanderAroundGoal extends Goal {
//
//        WanderAroundGoal() {
//            this.setFlags(EnumSet.of(Goal.Flag.MOVE));
//        }
//
//        @Override
//        public boolean canUse() {
//            return DragonflyEntity.this.navigation.isDone()
//                    && DragonflyEntity.this.random.nextInt(10) == 0;
//        }
//
//        @Override
//        public boolean canContinueToUse() {
//            return DragonflyEntity.this.navigation.isInProgress();
//        }
//
//        @Override
//        public void start() {
//            Vec3 target = getRandomLocation();
//            if (target != null) {
//                BlockPos pos = BlockPos.containing(target);
//                try {
//                    Path path = DragonflyEntity.this.navigation.createPath(pos, 1);
//                    if (path != null) {
//                        DragonflyEntity.this.navigation.moveTo(path, 1.0D);
//                    }
//                } catch (Exception ignored) {
//                }
//            }
//            super.start();
//        }
//
//        private Vec3 getRandomLocation() {
//            Vec3 rot = DragonflyEntity.this.getViewVector(0.0F);
//
//            int h = 0;
//            BlockPos cur = DragonflyEntity.this.blockPosition();
//            for (int i = 1; i < 16; i++) {
//                if (DragonflyEntity.this.level().isEmptyBlock(cur.below(i))) {
//                    h++;
//                } else {
//                    break;
//                }
//            }
//
//            Vec3 airPos = HoverRandomPos.getPos(DragonflyEntity.this, 8, 7,
//                    rot.x, rot.z, (float) Math.PI / 2, 3, 1);
//
//            if (airPos != null) {
//                if (isInVoid(airPos)) {
//                    for (int i = 0; i < 8; i++) {
//                        airPos = HoverRandomPos.getPos(DragonflyEntity.this, 16, 7,
//                                rot.x, rot.z, (float) (Math.PI * 2), 3, 1);
//                        if (airPos != null && !isInVoid(airPos)) return airPos;
//                    }
//                    return null;
//                }
//                if (h > 5 && airPos.y() >= DragonflyEntity.this.blockPosition().getY()) {
//                    airPos = new Vec3(airPos.x, airPos.y - h * 0.5, airPos.z);
//                }
//                return airPos;
//            }
//
//            return AirAndWaterRandomPos.getPos(DragonflyEntity.this, 8, 4, -2,
//                    rot.x, rot.z, Math.PI / 2);
//        }
//
//        private boolean isInVoid(Vec3 pos) {
//            int h = 0;
//            BlockPos cur = BlockPos.containing(pos);
//            for (int i = 1; i < 128; i++) {
//                if (DragonflyEntity.this.level().isEmptyBlock(cur.below(i))) {
//                    h++;
//                } else {
//                    break;
//                }
//            }
//            return h > 100;
//        }
//    }
//}