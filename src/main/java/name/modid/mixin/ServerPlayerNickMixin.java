package name.modid.mixin;

import name.modid.sponsor.NickManager;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.scores.PlayerTeam;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ServerPlayer.class)
public class ServerPlayerNickMixin {

    @Inject(method = "getTabListDisplayName", at = @At("HEAD"), cancellable = true)
    private void lasthope_injectNick(CallbackInfoReturnable<Component> cir) {
        ServerPlayer self = (ServerPlayer)(Object)this;
        Component nick = NickManager.getNick(self.getUUID());
        if (nick == null) return;

        MutableComponent result = Component.empty();

        PlayerTeam team = self.level().getScoreboard().getPlayersTeam(self.getScoreboardName());
        if (team != null && !team.getPlayerPrefix().getString().isEmpty()) {
            result.append(team.getPlayerPrefix());
        }

        result.append(nick);

        if (team != null && !team.getPlayerSuffix().getString().isEmpty()) {
            result.append(team.getPlayerSuffix());
        }

        cir.setReturnValue(result);
    }
}