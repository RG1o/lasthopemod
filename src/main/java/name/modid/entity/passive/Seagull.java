package name.modid.entity.passive;

import de.tomalbrc.bil.api.AnimatedEntity;
import de.tomalbrc.bil.core.holder.entity.EntityHolder;
import de.tomalbrc.bil.core.holder.entity.living.LivingEntityHolder;
import de.tomalbrc.bil.core.model.Model;
import de.tomalbrc.bil.file.loader.BbModelLoader;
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
import net.minecraft.util.RandomSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.control.FlyingMoveControl;
import net.minecraft.world.entity.ai.control.JumpControl;
import net.minecraft.world.entity.ai.goal.*;
import net.minecraft.world.entity.ai.navigation.FlyingPathNavigation;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.animal.FlyingAnimal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.tags.ItemTags;
import org.jetbrains.annotations.Nullable;

public class Seagull extends Animal implements AnimatedEntity, FlyingAnimal {

    public static final ResourceLocation ID = ResourceLocation.fromNamespaceAndPath("lasthope", "seagull");
    public static final Model MODEL = BbModelLoader.load(ID); // ← bbmodel, не ajmodel

    private final EntityHolder<Seagull> holder;
    private final Ingredient tempting = Ingredient.of(
            net.minecraft.world.item.Items.COD,
            net.minecraft.world.item.Items.SALMON,
            net.minecraft.world.item.Items.COOKED_COD,
            net.minecraft.world.item.Items.COOKED_SALMON,
            net.minecraft.world.item.Items.BREAD
    );

    // -------------------------------------------------------------------------
    // Registration
    // -------------------------------------------------------------------------

    public static EntityType<Seagull> register() {
        ResourceKey<EntityType<?>> key = ResourceKey.create(BuiltInRegistries.ENTITY_TYPE.key(), ID);

        EntityType<Seagull> type = Registry.register(
                BuiltInRegistries.ENTITY_TYPE,
                ID,
                EntityType.Builder.<Seagull>of(Seagull::new, MobCategory.CREATURE)
                        .sized(0.8F, 0.75F)
                        .clientTrackingRange(10)
                        .build(key)
        );

        FabricDefaultAttributeRegistry.register(type, Seagull.createAttributes());

        SpawnPlacements.register(
                type,
                SpawnPlacementTypes.ON_GROUND,
                Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                Mob::checkMobSpawnRules
        );

        return type;
    }

    // -------------------------------------------------------------------------
    // Attributes
    // -------------------------------------------------------------------------

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes()
                .add(Attributes.MOVEMENT_SPEED, 0.5)
                .add(Attributes.FLYING_SPEED, 1.0)
                .add(Attributes.MAX_HEALTH, 16.0)
                .add(Attributes.TEMPT_RANGE, 10.0); // ← додай це
    }

    // -------------------------------------------------------------------------
    // Constructor
    // -------------------------------------------------------------------------

    public Seagull(EntityType<? extends Animal> entityType, Level level) {
        super(entityType, level);
        this.moveControl = new FlyingMoveControl(this, 3, false);
        this.jumpControl = new JumpControl(this);
        this.navigation = new FlyingPathNavigation(this, level);
        ((FlyingPathNavigation) this.navigation).setCanOpenDoors(false);
        ((FlyingPathNavigation) this.navigation).setCanFloat(true);
        ((FlyingPathNavigation) this.navigation).setCanOpenDoors(true);

        this.holder = new MovementRotatingHolder<>(this, MODEL);
        EntityAttachment.ofTicking(this.holder, this);
    }

    // -------------------------------------------------------------------------
    // AnimatedEntity
    // -------------------------------------------------------------------------

    @Override
    public EntityHolder<Seagull> getHolder() {
        return this.holder;
    }

    @Override
    public void tick() {
        super.tick();
        if (this.tickCount % 2 == 0) {
            if (this.getDeltaMovement().y > 0.01 || (!this.onGround() && this.getDeltaMovement().lengthSqr() > 0.001)) {
                this.holder.getAnimator().playAnimation("fly", 0);
                this.holder.getAnimator().pauseAnimation("walk");
                this.holder.getAnimator().pauseAnimation("idle");
            } else if (this.walkAnimation.isMoving() && this.walkAnimation.speed() > 0.02f) {
                this.holder.getAnimator().playAnimation("walk", 0);
                this.holder.getAnimator().pauseAnimation("fly");
                this.holder.getAnimator().pauseAnimation("idle");
            } else {
                this.holder.getAnimator().playAnimation("idle", 0);
                this.holder.getAnimator().pauseAnimation("fly");
                this.holder.getAnimator().pauseAnimation("walk");
            }

            if (this.hurtTime > 0 || this.deathTime > 0) {
                this.holder.setColor(0xff7e7e);
            } else {
                this.holder.clearColor();
            }
        }
    }

    // -------------------------------------------------------------------------
    // Goals
    // -------------------------------------------------------------------------

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(1, new FloatGoal(this));
        this.goalSelector.addGoal(3, new TemptGoal(this, 1.0, item -> tempting.test(item), true));
        this.goalSelector.addGoal(4, new BreedGoal(this, 0.3));
        this.goalSelector.addGoal(4, new PanicGoal(this, 0.6));
        this.goalSelector.addGoal(7, new FlyingWanderGoal(this));
        this.goalSelector.addGoal(8, new RandomLookAroundGoal(this));
        this.goalSelector.addGoal(11, new LookAtPlayerGoal(this, Player.class, 10.0F));
    }
//
//    @Override
//    public boolean causeFallDamage(float fallDistance, float multiplier, net.minecraft.world.damagesource.DamageSource source) {
//        return false;
//    }
    // -------------------------------------------------------------------------
    // Misc
    // -------------------------------------------------------------------------

    @Override
    public boolean isFlying() {
        return !this.onGround();
    }

    @Override
    public boolean isFood(ItemStack stack) {
        return tempting.test(stack);
    }

    @Nullable
    @Override
    public Seagull getBreedOffspring(ServerLevel level, AgeableMob other) {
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


    @Override
    protected void dropCustomDeathLoot(ServerLevel level, DamageSource source, boolean recentlyHit) {
        super.dropCustomDeathLoot(level, source, recentlyHit);
        int count = 1 + level.random.nextInt(2); // 1-2 пера
        this.spawnAtLocation(level, new ItemStack(LastHope.LEAGULL_FEATHER, count));
    }
}