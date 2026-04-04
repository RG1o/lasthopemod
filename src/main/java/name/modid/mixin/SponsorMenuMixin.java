package name.modid.mixin;

import name.modid.sponsor.*;
import net.minecraft.network.protocol.game.ServerboundContainerClickPacket;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import net.minecraft.server.level.ServerPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ServerGamePacketListenerImpl.class)
public class SponsorMenuMixin {

    @Shadow
    public ServerPlayer player;

    @Inject(method = "handleContainerClick", at = @At("HEAD"), cancellable = true)
    private void onContainerClick(ServerboundContainerClickPacket packet, CallbackInfo ci) {
        if (SponsorMenuHandler.isOpen(player)) {
            SponsorMenuHandler.handleClick(player, packet.slotNum());
            ci.cancel(); return;
        }
        if (SponsorPatches.isSelectMenuOpen(player)) {
            SponsorPatches.handleMenuClick(player, packet.slotNum());
            ci.cancel(); return;
        }
        if (TrailManager.isMenuOpen(player)) {
            TrailManager.handleMenuClick(player, packet.slotNum());
            ci.cancel(); return;
        }
        if (DeathAnimManager.isMenuOpen(player)) {
            DeathAnimManager.handleMenuClick(player, packet.slotNum());
            ci.cancel(); return;
        }
        if (NickManager.isMenuOpen(player)) {
            NickManager.handleMenuClick(player, packet.slotNum());
            ci.cancel();
        }
    }
}