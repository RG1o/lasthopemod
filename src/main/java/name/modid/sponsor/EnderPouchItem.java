package name.modid.sponsor;

import eu.pb4.polymer.core.api.item.PolymerItem;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.Level;
import net.minecraft.nbt.CompoundTag;
import name.modid.LastHope;
import org.jetbrains.annotations.NotNull;

import java.util.UUID;

public class EnderPouchItem extends Item implements PolymerItem {

    public static EnderPouchItem INSTANCE;

    private static final Component TITLE = Component.literal("§5✦ §dЕндер мішечок");

    public EnderPouchItem(Properties properties) {
        super(properties);
    }

    public static Item register() {
        ResourceLocation id = ResourceLocation.fromNamespaceAndPath("lasthope", "ender_pouch");
        ResourceKey<Item> key = ResourceKey.create(BuiltInRegistries.ITEM.key(), id);

        INSTANCE = new EnderPouchItem(
                new Item.Properties()
                        .setId(key)
                        .stacksTo(1)
                        .rarity(Rarity.EPIC)
                        .component(DataComponents.ITEM_MODEL, id)
        );

        return Registry.register(BuiltInRegistries.ITEM, id, INSTANCE);
    }

    public static ItemStack createFor(ServerPlayer player) {
        ItemStack stack = new ItemStack(INSTANCE);

        stack.set(
                DataComponents.CUSTOM_NAME,
                Component.literal("§5✦ §d" + player.getName().getString() + "§5's мішечок")
        );

        CompoundTag tag = new CompoundTag();
        tag.putString("OwnerUUID", player.getUUID().toString());

        stack.set(
                DataComponents.CUSTOM_DATA,
                CustomData.of(tag)
        );

        return stack;
    }

    private boolean isOwner(ItemStack stack, Player player) {
        var data = stack.get(DataComponents.CUSTOM_DATA);
        if (data == null) return false;

        CompoundTag tag = data.copyTag();

        try {
            UUID ownerUUID = UUID.fromString(tag.getString("OwnerUUID").orElse(""));
            return ownerUUID.equals(player.getUUID());
        } catch (Exception e) {
            return false;
        }
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);

        if (!isOwner(stack, player)) {
            if (!level.isClientSide()) {
                ((ServerPlayer) player).sendSystemMessage(Component.literal("§cЦей мішечок не твій!"));
            }
            return InteractionResult.FAIL;
        }

        if (!level.isClientSide() && player instanceof ServerPlayer serverPlayer) {
            if (!LastHope.SPONSOR_MANAGER.isSponsor(serverPlayer.getName().getString())) {
                serverPlayer.sendSystemMessage(Component.literal("§cТвоя спонсорка закінчилась!"));
                return InteractionResult.FAIL;
            }

            var enderInv = serverPlayer.getEnderChestInventory();
            enderInv.startOpen(serverPlayer);

            // Анонімний підклас ChestMenu — override removed() викликається при закритті меню
            serverPlayer.openMenu(new SimpleMenuProvider(
                    (id, playerInv, p) -> new ChestMenu(
                            net.minecraft.world.inventory.MenuType.GENERIC_9x3, id, playerInv, enderInv, 3
                    ) {
                        @Override
                        public void removed(net.minecraft.world.entity.player.Player who) {
                            super.removed(who);
                            enderInv.stopOpen(serverPlayer);
                        }
                    },
                    TITLE
            ));

            level.playSound(null, player.blockPosition(),
                    SoundEvents.ENDER_CHEST_OPEN,
                    SoundSource.BLOCKS, 0.5f, 1.0f);
        }

        return InteractionResult.SUCCESS;
    }

    @Override
    public boolean isFoil(ItemStack stack) {
        return true;
    }

    @Override
    public Item getPolymerItem(ItemStack stack, @NotNull xyz.nucleoid.packettweaker.PacketContext context) {
        return Items.PAPER;
    }
}