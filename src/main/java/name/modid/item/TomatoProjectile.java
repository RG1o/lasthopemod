package name.modid.item;

import eu.pb4.polymer.core.api.entity.PolymerEntity;
import eu.pb4.polymer.core.api.entity.PolymerEntityUtils;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.projectile.ThrowableItemProjectile;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import name.modid.LastHope;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.component.CustomModelData;
import xyz.nucleoid.packettweaker.PacketContext;

import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.Display.ItemDisplay;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import com.mojang.math.Transformation;

import java.util.List;

public class TomatoProjectile extends ThrowableItemProjectile implements PolymerEntity {

    // Скільки тіків клякса тримається (5-10 секунд = 100-200 тіків)
    // Рандом між 100 і 200
    private static final int SPLAT_MIN_TICKS = 100;
    private static final int SPLAT_MAX_TICKS = 200;

    public static EntityType<TomatoProjectile> register() {
        ResourceLocation id = ResourceLocation.fromNamespaceAndPath("lasthope", "tomato_splat");
        ResourceKey<EntityType<?>> key = ResourceKey.create(BuiltInRegistries.ENTITY_TYPE.key(), id);
        EntityType<TomatoProjectile> type = Registry.register(
                BuiltInRegistries.ENTITY_TYPE,
                id,
                EntityType.Builder.<TomatoProjectile>of(
                                (t, level) -> new TomatoProjectile(t, level), MobCategory.MISC)
                        .sized(0.25F, 0.25F)
                        .build(key)
        );
        PolymerEntityUtils.registerType(type);
        return type;
    }

    public TomatoProjectile(EntityType<TomatoProjectile> type, Level level) {
        super(type, level);
    }

    public TomatoProjectile(Level level, LivingEntity owner) {
        this(LastHope.TOMATO_PROJECTILE, level);
        this.setOwner(owner);
        this.setPos(owner.getX(), owner.getEyeY() - 0.1, owner.getZ());

        ItemStack stack = new ItemStack(LastHope.TOMATO);
        stack.set(DataComponents.CUSTOM_MODEL_DATA,
                new CustomModelData(List.of(1f), List.of(), List.of(), List.of()));
        this.setItem(stack);

        level.playSound(null, owner.getX(), owner.getEyeY(), owner.getZ(),
                SoundEvents.SNOWBALL_THROW, owner.getSoundSource(),
                0.5F, 0.4F / (level.getRandom().nextFloat() * 0.4F + 0.8F));
    }

    @Override
    protected void onHitEntity(EntityHitResult result) {
        super.onHitEntity(result);
        result.getEntity().hurt(this.damageSources().thrown(this, this.getOwner()), 2.0F);

        // Спавнимо клякси навколо точки попадання
        if (!this.level().isClientSide() && this.level() instanceof ServerLevel serverLevel) {
            spawnSplat(serverLevel, this.position(), null);
        }
    }

    @Override
    protected void onHit(HitResult result) {
        super.onHit(result);

        if (!this.level().isClientSide() && this.level() instanceof ServerLevel serverLevel) {
            if (result instanceof BlockHitResult blockHit) {
                spawnSplat(serverLevel, blockHit.getLocation(), blockHit.getDirection());
            }
        }

        if (!this.level().isClientSide()) {
            this.discard();
        }
    }

    /**
     * Спавнить ItemDisplay entity у вигляді клякси.
     *
     * @param serverLevel  серверний рівень
     * @param hitPos       точна точка попадання (з BlockHitResult.getLocation())
     * @param face         грань блока (NORTH/SOUTH/EAST/WEST/UP/DOWN), null якщо entity
     */
    private void spawnSplat(ServerLevel serverLevel, Vec3 hitPos, Direction face) {
        ItemDisplay display = new ItemDisplay(EntityType.ITEM_DISPLAY, serverLevel);

        // Зсув від поверхні щоб клякса не z-fight'ила з блоком
        double offset = 0.01;
        double x = hitPos.x;
        double y = hitPos.y;
        double z = hitPos.z;

        // Кватерніон для повороту дисплея перпендикулярно до грані
        Quaternionf rotation = new Quaternionf();

        if (face == null) {
            // Для entity hit — просто billboard, дивиться вперед
            rotation.identity();
        } else {
            switch (face) {
                case NORTH -> {
                    // Стіна з nord — дивиться на південь (до гравця)
                    z -= offset;
                    rotation.rotationY((float) Math.PI); // повернути 180° по Y
                }
                case SOUTH -> {
                    z += offset;
                    rotation.identity(); // за замовчуванням дивиться на південь
                }
                case EAST -> {
                    x += offset;
                    rotation.rotationY((float) (-Math.PI / 2)); // -90° по Y
                }
                case WEST -> {
                    x -= offset;
                    rotation.rotationY((float) (Math.PI / 2)); // +90° по Y
                }
                case UP -> {
                    // Стеля — повертаємо донизу
                    y += offset;
                    rotation.rotationX((float) (Math.PI / 2)); // -90° по X (дивиться вниз)
                }
                case DOWN -> {
                    // Підлога — дивиться вгору
                    y -= offset;
                    rotation.rotationX((float) (-Math.PI / 2)); // +90° по X (дивиться вгору)
                }
            }
        }

        display.setPos(x, y, z);

        // Налаштовуємо ItemStack з нашою текстурою клякси
        ItemStack splatItem = new ItemStack(Items.STICK);
        splatItem.set(DataComponents.ITEM_MODEL,
                ResourceLocation.fromNamespaceAndPath("lasthope", "tomato_splat"));
        display.setItemStack(splatItem);

        // Трохи рандомний розмір (0.8 - 1.4) для різноманітності
        float scale = 0.8f + serverLevel.getRandom().nextFloat() * 0.6f;

        // Трохи рандомний поворот по осі нормалі (щоб клякси виглядали по-різному)
        float randomAngle = serverLevel.getRandom().nextFloat() * (float) (2 * Math.PI);
        Quaternionf spinRotation = new Quaternionf();

        if (face == Direction.UP || face == Direction.DOWN) {
            spinRotation.rotationY(randomAngle);
        } else {
            spinRotation.rotationZ(randomAngle);
        }

        // Застосовуємо обертання: спочатку spin (рандом), потім face rotation
        Quaternionf finalRotation = new Quaternionf(rotation).mul(spinRotation);

        // Встановлюємо трансформацію через NBT напряму
        // Transformation: лівий поворот = finalRotation, scale = (scale, scale, scale)
        display.setTransformation(new Transformation(
                new Vector3f(0, 0, 0),          // translation (відносно позиції)
                finalRotation,                   // left rotation
                new Vector3f(scale, scale, scale), // scale
                new Quaternionf()                // right rotation (identity)
        ));

        // display_context = FIXED (не рухається як item у руці)
        display.setItemTransform(net.minecraft.world.item.ItemDisplayContext.FIXED);

        // Без shadow
        display.setShadowRadius(0f);
        display.setShadowStrength(0f);

        serverLevel.addFreshEntity(display);

        // Видаляємо через 100-200 тіків (5-10 секунд)
        int lifetime = SPLAT_MIN_TICKS + serverLevel.getRandom().nextInt(SPLAT_MAX_TICKS - SPLAT_MIN_TICKS);
        final net.minecraft.world.entity.Display.ItemDisplay finalDisplay = display;

        // Використовуємо ServerLevel tick scheduling через окремий підхід
        // Зберігаємо entity ID і видаляємо через TickScheduler
        TomatoSplatManager.schedule(serverLevel, display.getId(), lifetime);
    }

    @Override
    public EntityType<?> getPolymerEntityType(PacketContext context) {
        return EntityType.SNOWBALL;
    }

    @Override
    @SuppressWarnings("unchecked")
    public void modifyRawTrackedData(List<SynchedEntityData.DataValue<?>> data, ServerPlayer player, boolean initial) {
        ItemStack stack = new ItemStack(LastHope.TOMATO);
        stack.set(DataComponents.CUSTOM_MODEL_DATA,
                new CustomModelData(List.of(1f), List.of(), List.of(), List.of()));

        for (int i = 0; i < data.size(); i++) {
            SynchedEntityData.DataValue<?> value = data.get(i);
            if (value.id() == 8) {
                data.set(i, new SynchedEntityData.DataValue<>(
                        8,
                        net.minecraft.network.syncher.EntityDataSerializers.ITEM_STACK,
                        stack
                ));
            }
        }
    }

    @Override
    protected Item getDefaultItem() {
        return LastHope.TOMATO;
    }
}
