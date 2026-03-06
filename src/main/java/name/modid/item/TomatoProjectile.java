package name.modid.item;

import eu.pb4.polymer.core.api.entity.PolymerEntity;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.ThrowableItemProjectile;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import name.modid.LastHope;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.HitResult;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.component.CustomModelData;
import xyz.nucleoid.packettweaker.PacketContext;
import java.util.List;

public class TomatoProjectile extends ThrowableItemProjectile implements PolymerEntity {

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

    @Override
    protected void onHit(HitResult result) {
        super.onHit(result);
        this.discard();
    }
}