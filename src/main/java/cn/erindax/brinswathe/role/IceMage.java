package cn.erindax.brinswathe.role;

import cn.erindax.brinswathe.ModRoles;
import cn.erindax.brinswathe.config.ModConfig;
import dev.doctor4t.wathe.cca.GameWorldComponent;
import dev.doctor4t.wathe.cca.PlayerMoodComponent;
import dev.doctor4t.wathe.game.GameConstants;
import dev.doctor4t.wathe.game.GameFunctions;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import org.BsXinQin.kinswathe.component.AbilityPlayerComponent;

public final class IceMage {
    private IceMage() {
    }

    public static void handleChill(
        ServerPlayer player,
        GameWorldComponent gameWorld,
        AbilityPlayerComponent ability
    ) {
        if (!gameWorld.isRole(player, ModRoles.ICE_MAGE) || !GameFunctions.isPlayerAliveAndSurvival(player)) return;
        if (ability == null || ability.cooldown > 0) return;
        if (!castGlobalSleepTask(player, gameWorld)) return;
        ability.setAbilityCooldown(ModConfig.skillCooldownSeconds("ice_mage"));
    }

    public static boolean castGlobalSleepTask(ServerPlayer caster, GameWorldComponent gameWorld) {
        int affected = 0;
        for (ServerPlayer other : caster.serverLevel().players()) {
            if (other == caster || !GameFunctions.isPlayerAliveAndSurvival(other)) continue;
            if (gameWorld.isRole(other, ModRoles.LIANGZI)) continue;
            PlayerMoodComponent mood = PlayerMoodComponent.KEY.get(other);
            if (mood == null) continue;
            mood.tasks.put(
                PlayerMoodComponent.Task.SLEEP,
                new PlayerMoodComponent.SleepTask(GameConstants.SLEEP_TASK_DURATION)
            );
            mood.sync();
            other.playNotifySound(SoundEvents.POWDER_SNOW_STEP, SoundSource.PLAYERS, 0.9F, 0.7F);
            other.displayClientMessage(
                Component.translatable("message.brinswathe.ice_mage.chilled_target")
                    .withColor(ModRoles.ICE_MAGE.color()),
                true
            );
            affected++;
        }
        caster.playNotifySound(SoundEvents.GLASS_BREAK, SoundSource.PLAYERS, 0.8F, 0.75F);
        caster.displayClientMessage(
            Component.translatable("message.brinswathe.ice_mage.chilled_self", affected)
                .withColor(ModRoles.ICE_MAGE.color()),
            true
        );
        return true;
    }
}
