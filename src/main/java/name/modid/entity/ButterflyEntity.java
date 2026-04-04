//package name.modid.entity;
//
//import com.mojang.datafixers.DataFixUtils;
//import com.mojang.datafixers.types.Type;
//import eu.pb4.polymer.core.api.entity.PolymerEntity;
//import eu.pb4.polymer.core.api.entity.PolymerEntityUtils;
//import net.fabricmc.fabric.api.object.builder.v1.entity.FabricEntityType;
//import net.minecraft.SharedConstants;
//import net.minecraft.core.BlockPos;
//import net.minecraft.core.Registry;
//import net.minecraft.core.registries.BuiltInRegistries;
//import net.minecraft.core.registries.Registries;
//import net.minecraft.network.syncher.EntityDataAccessor;
//import net.minecraft.network.syncher.EntityDataSerializers;
//import net.minecraft.network.syncher.SynchedEntityData;
//import net.minecraft.resources.ResourceKey;
//import net.minecraft.resources.ResourceLocation;
//import net.minecraft.server.level.ServerLevel;
//import net.minecraft.tags.FluidTags;
//import net.minecraft.tags.ItemTags;
//import net.minecraft.util.RandomSource;
//import net.minecraft.util.datafix.DataFixers;
//import net.minecraft.util.datafix.fixes.References;
//import net.minecraft.world.DifficultyInstance;
//import net.minecraft.world.entity.*;
//import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
//import net.minecraft.world.entity.ai.attributes.Attributes;
//import net.minecraft.world.entity.ai.control.FlyingMoveControl;
//import net.minecraft.world.entity.ai.goal.*;
//import net.minecraft.world.entity.ai.navigation.FlyingPathNavigation;
//import net.minecraft.world.entity.ai.navigation.PathNavigation;
//import net.minecraft.world.entity.animal.Animal;
//import net.minecraft.world.entity.animal.FlyingAnimal;
//import net.minecraft.world.item.ItemStack;
//import net.minecraft.world.level.Level;
//import net.minecraft.world.level.LevelAccessor;
//import net.minecraft.world.level.LevelReader;
//import net.minecraft.world.level.ServerLevelAccessor;
//import net.minecraft.world.level.block.state.BlockState;
//import net.minecraft.world.level.pathfinder.PathType;
//import net.minecraft.world.level.storage.ValueInput;
//import net.minecraft.world.level.storage.ValueOutput;
//import org.jetbrains.annotations.Nullable;
//import xyz.nucleoid.packettweaker.PacketContext;
//
//import java.util.Map;
//
//public class ButterflyEntity extends Animal implements PolymerEntity, FlyingAnimal {
//
//    public static EntityType<ButterflyEntity> TYPE;
//
//    // Варіанти метелика
//    public enum Variant {
//        MONARCH,    // помаранчевий
//        BLUE,       // синій
//        WHITE,      // білий
//        YELLOW,     // жовтий
//        PURPLE      // фіолетовий
//    }
//
//    private static final EntityDataAccessor<String> VARIANT =
//            SynchedEntityData.defineId(ButterflyEntity.class, EntityDataSerializers.STRING);
//
//    public static EntityType<ButterflyEntity> register() {
//        ResourceLocation id = ResourceLocation.fromNamespaceAndPath("lasthope", "butterfly");
//
//        @SuppressWarnings("unchecked")
//        Map<String, Type<?>> types = (Map<String, Type<?>>) DataFixers.getDataFixer()
//                .getSchema(DataFixUtils.makeKey(
//                        SharedConstants.getCurrentVersion().dataVersion().version()))
//                .findChoiceType(References.ENTITY).types();
//        types.put(id.toString(), types.get(
//                BuiltInRegistries.ENTITY_TYPE.getKey(EntityType.BEE).toString()));
//
//        TYPE = Registry.register(
//                BuiltInRegistries.ENTITY_TYPE,
//                id,
//                FabricEntityType.Builder.createMob(ButterflyEntity::new, MobCategory.AMBIENT,
//                                x -> x.defaultAttributes(ButterflyEntity::createAttributes)
//                                        .spawnRestriction(SpawnPlacementTypes.ON_GROUND,
//                                                net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING,
//                                                ButterflyEntity::checkSpawnRules))
//                        .sized(0.4f, 0.3f)
//                        .build(ResourceKey.create(Registries.ENTITY_TYPE, id))
//        );
//
//        PolymerEntityUtils.registerType(TYPE);
//        return TYPE;
//    }
//
//    public static AttributeSupplier.Builder createAttributes() {
//        return Animal.createMobAttributes()
//                .add(Attributes.MAX_HEALTH, 2.0)
//                .add(Attributes.FLYING_SPEED, 0.4)
//                .add(Attributes.MOVEMENT_SPEED, 0.1);
//    }
//
//    public static boolean checkSpawnRules(EntityType<? extends Mob> type, LevelAccessor level,
//                                          EntitySpawnReason reason, BlockPos pos, RandomSource random) {
//        return level.canSeeSky(pos)
//                && !level.getBlockState(pos.below()).getFluidState().is(FluidTags.WATER);
//    }
//
//    public ButterflyEntity(EntityType<? extends Animal> type, Level level) {
//        super(type, level);
//        this.moveControl = new FlyingMoveControl(this, 1, true);
//        this.setPathfindingMalus(PathType.DANGER_FIRE, -1.0f);
//        this.setPathfindingMalus(PathType.WATER, -1.0f);
//        this.setPathfindingMalus(PathType.WATER_BORDER, 16.0f);
//    }
//
//    @Override
//    protected void defineSynchedData(SynchedEntityData.Builder builder) {
//        super.defineSynchedData(builder);
//        builder.define(VARIANT, Variant.MONARCH.name());
//    }
//
//    @Override
//    protected void registerGoals() {
//        this.goalSelector.addGoal(0, new FloatGoal(this));
//        this.goalSelector.addGoal(1, new BreedGoal(this, 1.0));
//        this.goalSelector.addGoal(2, new TemptGoal(this, 1.0, this::isFood, false));
//        this.goalSelector.addGoal(3, new WaterAvoidingRandomFlyingGoal(this, 1.0));
//        this.goalSelector.addGoal(4, new LookAtPlayerGoal(this, net.minecraft.world.entity.player.Player.class, 6.0f));
//    }
//
//    @Override
//    protected PathNavigation createNavigation(Level level) {
//        FlyingPathNavigation nav = new FlyingPathNavigation(this, level) {
//            public boolean isStableDestination(BlockPos pos) {
//                return this.level.getBlockState(pos.below()).isAir();
//            }
//        };
//        nav.setCanOpenDoors(false);
//        nav.setCanFloat(false);
//        return nav;
//    }
//
//    @Override
//    public float getWalkTargetValue(BlockPos pos, LevelReader reader) {
//        return reader.getBlockState(pos).isAir() ? 10.0f : 0.0f;
//    }
//
//    @Override
//    public boolean isFlying() {
//        return !this.onGround();
//    }
//
//    @Override
//    public boolean isFood(ItemStack stack) {
//        return stack.is(ItemTags.FLOWERS);
//    }
//
//    @Override
//    public boolean causeFallDamage(double fallDistance, float multiplier,
//                                   net.minecraft.world.damagesource.DamageSource source) {
//        return false;
//    }
//
//    @Override
//    protected void checkFallDamage(double y, boolean onGround, BlockState state, BlockPos pos) {}
//
//    @Override
//    protected void playStepSound(BlockPos pos, BlockState state) {}
//
//    public Variant getVariant() {
//        return Variant.valueOf(this.entityData.get(VARIANT));
//    }
//
//    public void setVariant(Variant variant) {
//        this.entityData.set(VARIANT, variant.name());
//    }
//
//    @Override
//    public SpawnGroupData finalizeSpawn(ServerLevelAccessor level,
//                                        DifficultyInstance difficulty,
//                                        EntitySpawnReason spawnReason,
//                                        @Nullable SpawnGroupData spawnData) {
//        Variant[] variants = Variant.values();
//        this.setVariant(variants[this.random.nextInt(variants.length)]);
//        return super.finalizeSpawn(level, difficulty, spawnReason, spawnData);
//    }
//
//    @Nullable
//    @Override
//    public AgeableMob getBreedOffspring(ServerLevel level, AgeableMob other) {
//        ButterflyEntity baby = TYPE.create(level, EntitySpawnReason.BREEDING);
//        if (baby != null) {
//            // Дитина успадковує варіант одного з батьків
//            baby.setVariant(random.nextBoolean() ? this.getVariant()
//                    : ((ButterflyEntity) other).getVariant());
//        }
//        return baby;
//    }
//
//    @Override
//    public void readAdditionalSaveData(ValueInput input) {
//        super.readAdditionalSaveData(input);
//        input.getString("Variant").ifPresent(v -> {
//            try {
//                setVariant(Variant.valueOf(v));
//            } catch (IllegalArgumentException ignored) {}
//        });
//    }
//
//    @Override
//    public void addAdditionalSaveData(ValueOutput output) {
//        super.addAdditionalSaveData(output);
//        output.putString("Variant", getVariant().name());
//    }
//
//    // Polymer — клієнт бачить бджолу
//    @Override
//    public EntityType<?> getPolymerEntityType(PacketContext context) {
//        return EntityType.BEE;
//    }
//
//    // Підміняємо tracked data — показуємо потрібну текстуру через CustomModelData
//    @Override
//    public void modifyRawTrackedData(java.util.List<SynchedEntityData.DataValue<?>> data,
//                                     net.minecraft.server.level.ServerPlayer player,
//                                     boolean initial) {
//        // Нічого не міняємо в tracked data бджоли —
//        // варіант відображається через ItemDisplay який спавниться окремо
//    }
//
//    @Override
//    public void tick() {
//        super.tick();
//        // Оновлюємо ItemDisplay якщо є
//        // (можна додати пізніше для відображення варіанту)
//    }
//
//    @Override
//    protected int getBaseExperienceReward(ServerLevel level) {
//        return 0;
//    }
//}