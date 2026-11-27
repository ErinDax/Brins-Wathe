package cn.erindax.brinswathe.mixin;

import cn.erindax.brinswathe.stats.MatchStatsManager;
import dev.doctor4t.wathe.cca.GameRoundEndComponent;
import dev.doctor4t.wathe.game.GameFunctions;
import java.util.List;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = GameRoundEndComponent.class, priority = 2000, remap = false)
public abstract class MatchStatsEndMixin {
    @Shadow
    @Final
    private Level world;

    @Inject(method = "setRoundEndData", at = @At("RETURN"))
    private void brinRecordMatchStats(
        List<ServerPlayer> players,
        GameFunctions.WinStatus winStatus,
        CallbackInfo ci
    ) {
        if (players == null || players.isEmpty() || this.world.isClientSide) return;
        MatchStatsManager.onRoundEnd(
            this.world,
            (GameRoundEndComponent) (Object) this,
            players,
            winStatus
        );
    }
}
