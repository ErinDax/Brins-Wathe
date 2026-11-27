package cn.erindax.brinswathe.mixin;

import cn.erindax.brinswathe.ModRoles;
import dev.doctor4t.wathe.cca.GameWorldComponent;
import dev.doctor4t.wathe.cca.PlayerMoodComponent;
import java.util.Map;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = PlayerMoodComponent.class, remap = false)
public abstract class LiangziMoodMixin {
    @Shadow
    @Final
    private Player player;

    @Shadow
    @Final
    public Map<PlayerMoodComponent.Task, PlayerMoodComponent.TrainTask> tasks;

    @Inject(method = "generateTask", at = @At("HEAD"), cancellable = true)
    private void brinLiangziEatTaskOnly(CallbackInfoReturnable<PlayerMoodComponent.TrainTask> cir) {
        GameWorldComponent game = GameWorldComponent.KEY.get(this.player.level());
        if (game == null || !game.isRole(this.player, ModRoles.LIANGZI)) return;
        cir.setReturnValue(this.tasks.isEmpty() ? new PlayerMoodComponent.EatTask() : null);
    }
}
