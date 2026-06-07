package name.modid.entity.passive; // ← змін на свій пакет

import de.tomalbrc.bil.api.AnimatedEntity;
import de.tomalbrc.bil.core.holder.entity.EntityHolder;
import de.tomalbrc.bil.core.model.Model;
import de.tomalbrc.bil.file.loader.AjBlueprintLoader;
import eu.pb4.polymer.virtualentity.api.attachment.EntityAttachment;
import name.modid.entity.goals.FlyingWanderGoal; // ← свій пакет
import name.modid.util.MovementRotatingHolder;   // ← свій пакет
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
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.control.FlyingMoveControl;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.navigation.FlyingPathNavigation;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.animal.FlyingAnimal;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.pathfinder.PathType;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.entity.SpawnPlacementTypes;
import net.minecraft.world.level.levelgen.Heightmap;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

public class Butterfly extends Animal implements AnimatedEntity, FlyingAnimal {
    public static final ResourceLocation ID = ResourceLocation.fromNamespaceAndPath("lasthope", "butterfly");// ← свій modid
    public static final Model MODEL = AjBlueprintLoader.load(ID);
    private final MovementRotatingHolder<Butterfly> holder;

    private int color;
    private String variant = "default";

    private final String[] variants = {"default", "1", "2"};

    public static EntityType<Butterfly> register() {
        ResourceLocation id = ResourceLocation.fromNamespaceAndPath("lasthope", "butterfly");
        ResourceKey<EntityType<?>> key = ResourceKey.create(BuiltInRegistries.ENTITY_TYPE.key(), id);
        EntityType<Butterfly> type = Registry.register(
                BuiltInRegistries.ENTITY_TYPE,
                id,
                EntityType.Builder.<Butterfly>of(Butterfly::new, MobCategory.AMBIENT)
                        .sized(0.25F, 0.25F)
                        .eyeHeight(0.1F)
                        .clientTrackingRange(8)
                        .build(key)
        );
        FabricDefaultAttributeRegistry.register(type, Butterfly.createAttributes());
        SpawnPlacements.register(type, SpawnPlacementTypes.NO_RESTRICTIONS, Heightmap.Types.MOTION_BLOCKING, Butterfly::checkButterflySpawnRules);
        return type;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Animal.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 1.0)
                .add(Attributes.FLYING_SPEED, 0.4)
                .add(Attributes.MOVEMENT_SPEED, 0.1);
    }

    public static boolean checkButterflySpawnRules(EntityType<? extends Mob> type, LevelAccessor level, EntitySpawnReason spawnType, BlockPos pos, RandomSource random) {
        return level.canSeeSky(pos);
    }

    @Override
    public EntityHolder<Butterfly> getHolder() {
        return this.holder;
    }

    public Butterfly(EntityType<? extends Animal> entityType, Level level) {
        super(entityType, level);

        this.moveControl = new FlyingMoveControl(this, 1, true);

        this.setPathfindingMalus(PathType.DANGER_FIRE, -1.0F);
        this.setPathfindingMalus(PathType.WATER, -1.0F);
        this.setPathfindingMalus(PathType.WATER_BORDER, 16.0F);
        this.setPathfindingMalus(PathType.COCOA, -1.0F);
        this.setPathfindingMalus(PathType.FENCE, -1.0F);

        this.holder = new MovementRotatingHolder<>(this, MODEL);
        EntityAttachment.ofTicking(this.holder, this);

        this.setColor(Color.hslToRgb(this.getRandom().nextFloat(), 0.99f, 0.65f));
        this.setVariant(this.variants[this.random.nextInt(this.variants.length)]);
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource damageSource) {
        return SoundEvents.WIND_CHARGE_BURST.value();
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.BREEZE_WIND_CHARGE_BURST.value();
    }

    private void setColor(int color) {
        if (this.color == color) return;
        this.color = color;
        this.holder.setColor(color);
    }

    private void setVariant(String variant) {
        if (this.variant.equals(variant)) return;
        this.variant = variant;
        this.holder.getVariantController().setVariant(variant);
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(0, new FloatGoal(this));
        this.goalSelector.addGoal(1, new FlyingWanderGoal(this));
    }

    @Override
    protected void checkFallDamage(double d, boolean bl, BlockState blockState, BlockPos blockPos) {}

//
//    @Override
//    public boolean causeFallDamage(float fallDistance, float damageMultiplier, DamageSource damageSource) {
//        return false;
//    }

    @Override
    protected void playStepSound(BlockPos blockPos, BlockState blockState) {}

    @Override
    @NotNull
    protected PathNavigation createNavigation(Level level) {
        FlyingPathNavigation nav = new FlyingPathNavigation(this, level) {
            public boolean isStableDestination(BlockPos blockPos) {
                return this.level.getBlockState(blockPos.below()).isAir();
            }
        };
        nav.setCanOpenDoors(false);
        nav.setCanFloat(false);
        return nav;
    }

    @Override
    public float getWalkTargetValue(BlockPos blockPos, LevelReader levelReader) {
        return levelReader.getBlockState(blockPos).isAir() ? 10.0F : 0.0F;
    }

    @Nullable
    @Override
    public AgeableMob getBreedOffspring(ServerLevel serverLevel, AgeableMob ageableMob) {
        return null;
    }

    @Override
    public boolean isFlying() {
        return !this.onGround();
    }

//    @Override
//    public int getExperienceReward() {
//        return 0;
//    }

    @Override
    public boolean isFood(ItemStack itemStack) {
        return itemStack.is(ItemTags.FLOWERS);
    }

    @Override
    public void readAdditionalSaveData(ValueInput tag) {
        super.readAdditionalSaveData(tag);
        this.setColor(tag.getInt("Color").orElse(this.color));
        String v = tag.getString("Variant").orElse("default");
        if (containsVariant(v)) this.setVariant(v);
    }

    @Override
    public void addAdditionalSaveData(ValueOutput tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("Color", this.color);
        tag.putString("Variant", this.variant);
    }

    private boolean containsVariant(String target) {
        for (String v : this.variants) {
            if (v.equals(target)) return true;
        }
        return false;
    }

    @Override
    public boolean removeWhenFarAway(double d) {
        return !this.isLeashed() && !this.hasCustomName();
    }


    static class Color {
        public static int hslToRgb(float h, float s, float l) {
            float r, g, b;
            if (s == 0f) {
                r = g = b = l;
            } else {
                float q = l < 0.5f ? l * (1 + s) : l + s - l * s;
                float p = 2 * l - q;
                r = hueToRgb(p, q, h + 1f/3f);
                g = hueToRgb(p, q, h);
                b = hueToRgb(p, q, h - 1f/3f);
            }
            return to255(r) << 16 | to255(g) << 8 | to255(b);
        }
        public static int to255(float v) { return (int)Math.min(255, 256*v); }
        public static float hueToRgb(float p, float q, float t) {
            if (t < 0f) t += 1f;
            if (t > 1f) t -= 1f;
            if (t < 1f/6f) return p + (q - p) * 6f * t;
            if (t < 1f/2f) return q;
            if (t < 2f/3f) return p + (q - p) * (2f/3f - t) * 6f;
            return p;
        }
    }
}