package name.modid.sponsor;

import eu.pb4.polymer.core.api.item.PolymerItem;
import net.fabricmc.fabric.api.event.player.UseEntityCallback;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.entity.boss.wither.WitherBoss;
import net.minecraft.world.entity.monster.ElderGuardian;
import net.minecraft.world.entity.monster.warden.Warden;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.level.storage.TagValueOutput;
import org.jetbrains.annotations.NotNull;

import java.util.function.Consumer;

public class MobTrapItem extends Item implements PolymerItem {

    private static final String MOB_DATA_KEY = "CapturedMobData";
    private static final String MOB_TYPE_KEY = "CapturedMobType";

    public MobTrapItem(Properties properties) {
        super(properties);
    }

    public static Item register() {
        ResourceLocation id = ResourceLocation.fromNamespaceAndPath("lasthope", "mob_catcher");
        ResourceKey<Item> key = ResourceKey.create(BuiltInRegistries.ITEM.key(), id);
        MobTrapItem item = new MobTrapItem(new Item.Properties().setId(key).stacksTo(1));

        // Реєструємо через евент — спрацьовує РАНІШЕ ніж посадка на моба
        UseEntityCallback.EVENT.register((player, world, hand, entity, hitResult) -> {
            ItemStack stack = player.getItemInHand(hand);

            // Тільки якщо в руці наш сачок
            if (!(stack.getItem() instanceof MobTrapItem trapItem)) return InteractionResult.PASS;
            // Тільки Shift+ПКМ
            if (!player.isShiftKeyDown()) return InteractionResult.PASS;
            // Тільки живі істоти
            if (!(entity instanceof LivingEntity target)) return InteractionResult.PASS;
            // Тільки серверна сторона
            if (world.isClientSide() || !(world instanceof ServerLevel serverLevel)) return InteractionResult.PASS;

            if (trapItem.hasCapturedMob(stack)) {
                player.displayClientMessage(Component.literal("§cСачок вже повний!"), true);
                return InteractionResult.FAIL;
            }

            if (target instanceof Player || trapItem.isBlacklisted(target)) {
                player.displayClientMessage(Component.literal("§cЦю істоту неможливо захопити!"), true);
                return InteractionResult.FAIL;
            }

            HolderLookup.Provider provider = serverLevel.registryAccess();
            TagValueOutput output = TagValueOutput.createWithContext(ProblemReporter.DISCARDING, provider);
            target.saveWithoutId(output);

            CompoundTag mobTag = output.buildResult();
            String typeId = BuiltInRegistries.ENTITY_TYPE.getKey(target.getType()).toString();

            ItemStack resultStack = stack.copy();
            CustomData.update(DataComponents.CUSTOM_DATA, resultStack, tag -> {
                tag.put(MOB_DATA_KEY, mobTag);
                tag.putString(MOB_TYPE_KEY, typeId);
            });

            player.setItemInHand(hand, resultStack);
            target.discard();

            player.displayClientMessage(Component.literal("§a✔ Захоплено: §e" + target.getType().getDescription().getString()), true);
            return InteractionResult.SUCCESS;
        });

        return Registry.register(BuiltInRegistries.ITEM, key, item);
    }

    @Override
    public Item getPolymerItem(ItemStack stack, @NotNull xyz.nucleoid.packettweaker.PacketContext context) {
        return hasCapturedMob(stack) ? Items.SPIDER_EYE : Items.GLASS_BOTTLE;
    }

    // --- ВИПУСК (Клац по блоку) ---
    @Override
    public @NotNull InteractionResult useOn(UseOnContext context) {
        Level level = context.getLevel();
        Player player = context.getPlayer();
        ItemStack stack = context.getItemInHand();
        InteractionHand hand = context.getHand();

        if (level.isClientSide() || player == null || !(level instanceof ServerLevel serverLevel)) return InteractionResult.PASS;

        if (!hasCapturedMob(stack)) return InteractionResult.PASS;

        CustomData customData = stack.get(DataComponents.CUSTOM_DATA);
        if (customData == null) return InteractionResult.PASS;

        CompoundTag root = customData.copyTag();
        String typeId = root.getString(MOB_TYPE_KEY).orElse("");
        CompoundTag mobData = root.getCompound(MOB_DATA_KEY).orElse(null);

        if (!typeId.isEmpty() && mobData != null) {
            EntityType<?> type = EntityType.byString(typeId).orElse(null);
            if (type != null) {
                Entity entity = type.create(serverLevel, EntitySpawnReason.LOAD);
                if (entity != null) {
                    entity.load(TagValueInput.create(ProblemReporter.DISCARDING, serverLevel.registryAccess(), mobData));

                    entity.setPos(context.getClickLocation().x, context.getClickLocation().y, context.getClickLocation().z);
                    serverLevel.addFreshEntity(entity);

                    ItemStack emptyStack = stack.copy();
                    emptyStack.remove(DataComponents.CUSTOM_DATA);
                    player.setItemInHand(hand, emptyStack);

                    player.displayClientMessage(Component.literal("§6✔ Істоту випущено!"), true);
                    return InteractionResult.SUCCESS;
                }
            }
        }
        return InteractionResult.FAIL;
    }

    public boolean hasCapturedMob(ItemStack stack) {
        CustomData data = stack.get(DataComponents.CUSTOM_DATA);
        return data != null && data.copyTag().contains(MOB_DATA_KEY);
    }

    public boolean isBlacklisted(LivingEntity entity) {
        return entity instanceof EnderDragon ||
                entity instanceof WitherBoss ||
                entity instanceof ElderGuardian ||
                entity instanceof Warden;
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, TooltipDisplay display, Consumer<Component> consumer, TooltipFlag flag) {
        if (hasCapturedMob(stack)) {
            CustomData data = stack.get(DataComponents.CUSTOM_DATA);
            String type = data != null ? data.copyTag().getString(MOB_TYPE_KEY).orElse("?") : "?";
            consumer.accept(Component.literal("§7Вміст: §e" + type));
            consumer.accept(Component.literal("§6[ПКМ по блоку] §7— випустити"));
        } else {
            consumer.accept(Component.literal("§8Пастка порожня"));
            consumer.accept(Component.literal("§b[Shift + Клац по істоті] §7— зловити"));
        }
    }


}