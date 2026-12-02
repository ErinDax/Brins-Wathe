package cn.erindax.brinswathe.mixin.shop;

import cn.erindax.brinswathe.registry.ModModifiers;
import cn.erindax.brinswathe.compat.NoelleAccess;
import cn.erindax.brinswathe.registry.ModRoles;
import cn.erindax.brinswathe.mode.SecretMurder;
import cn.erindax.brinswathe.component.SniperComponent;
import cn.erindax.brinswathe.component.ValentinaComponent;
import cn.erindax.brinswathe.config.ModConfig;
import cn.erindax.brinswathe.config.Tunable;
import cn.erindax.brinswathe.stats.MatchStatsManager;
import dev.doctor4t.wathe.api.Role;
import dev.doctor4t.wathe.cca.GameWorldComponent;
import dev.doctor4t.wathe.cca.PlayerMoodComponent;
import dev.doctor4t.wathe.cca.PlayerShopComponent;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = PlayerMoodComponent.class, priority = 500)
public abstract class TaskRewardMixin {
    @Unique
    private static final ResourceLocation BRIN_STARSTRUCK_ID =
        ResourceLocation.fromNamespaceAndPath("starexpress", "starstruck");

    @Shadow
    @Final
    private Player player;

    @Shadow
    @Mutable
    private int nextTaskTimer;

    @Shadow
    public abstract float getMood();

    @Unique
    private int brin$taskBalanceBefore;

    @Unique
    private int brin$taskReward;

    @Unique
    private int brin$taskTimerBefore;

    @Unique
    private boolean brin$restoreTaskTimer;

    @Unique
    private boolean brin$taskCompleted;

    @Unique
    private Map<UUID, Integer> brin$killerBalancesBefore;

    @Unique
    private boolean brin$taskmaster;

    @Inject(method = "setMood(F)V", at = @At("HEAD"))
    private void brinCaptureTaskBalance(float mood, CallbackInfo callback) {
        this.brin$taskReward = 0;
        this.brin$restoreTaskTimer = false;
        this.brin$taskCompleted = false;
        this.brin$killerBalancesBefore = null;
        this.brin$taskmaster = false;
        if (this.player.level().isClientSide || mood <= this.getMood()) return;
        this.brin$taskCompleted = true;

        if (brinIsStarstruck(this.player)) {
            this.brin$taskTimerBefore = this.nextTaskTimer;
            this.brin$restoreTaskTimer = true;
        }

        GameWorldComponent game = GameWorldComponent.KEY.get(this.player.level());
        Role role = game.getRole(this.player);
        if (role != null && "licensed_villain".equals(role.identifier().getPath())
            && "kinswathe".equals(role.identifier().getNamespace())) {
            this.nextTaskTimer = 0;
        }
        if (game.isRole(this.player, ModRoles.BERSERKER)) {
            this.brin$taskReward = Tunable.BERSERKER_TASK_REWARD.intValue();
        } else if (game.isRole(this.player, ModRoles.GAMBLER)) {
            this.brin$taskReward = Tunable.GAMBLER_TASK_REWARD.intValue();
        } else if (game.isRole(this.player, ModRoles.PENITENT)) {
            this.brin$taskReward = Tunable.PENITENT_TASK_REWARD.intValue();
        } else if (game.isRole(this.player, ModRoles.ARMS_DEALER)) {
            this.brin$taskReward = Tunable.ARMS_DEALER_TASK_REWARD.intValue();
        } else if (role != null && role.getMoodType() == Role.MoodType.REAL) {
            if (NoelleAccess.isRole(game, this.player, NoelleAccess.MIMIC_ID)) {
                this.brin$taskReward = Tunable.MIMIC_TASK_REWARD.intValue();
            } else {
                int min = Tunable.TASK_REWARD_MIN.intValue();
                int max = Math.max(min, Tunable.TASK_REWARD_MAX.intValue());
                this.brin$taskReward = min + this.player.getRandom().nextInt(max - min + 1);
            }
        } else if (role != null && !game.isInnocent(this.player) && role.canUseKiller()) {
            this.brin$taskmaster = ModModifiers.hasModifier(this.player, ModModifiers.TASKMASTER);
            this.brin$killerBalancesBefore = new HashMap<>();
            List<UUID> team = SecretMurder.isActive(game)
                ? List.of(this.player.getUUID())
                : game.getAllKillerTeamPlayers();
            for (UUID killerId : team) {
                Player killer = this.player.level().getPlayerByUUID(killerId);
                if (killer == null) continue;
                PlayerShopComponent shop = PlayerShopComponent.KEY.get(killer);
                if (shop != null) this.brin$killerBalancesBefore.put(killerId, shop.balance);
            }
        }
        if (this.brin$taskReward > 0) {
            this.brin$taskBalanceBefore = PlayerShopComponent.KEY.get(this.player).balance;
        }
    }

    @Inject(method = "setMood(F)V", at = @At("RETURN"))
    private void brinApplyTaskReward(float mood, CallbackInfo callback) {
        if (this.brin$restoreTaskTimer) {
            this.brin$restoreTaskTimer = false;
            if (this.nextTaskTimer <= 0 && this.brin$taskTimerBefore > 0) {
                this.nextTaskTimer = this.brin$taskTimerBefore;
            }
        }
        if (this.brin$taskCompleted) {
            this.brin$taskCompleted = false;
            MatchStatsManager.onTaskCompleted(this.player);
            GameWorldComponent game = GameWorldComponent.KEY.get(this.player.level());
            if (game.isRole(this.player, ModRoles.SNIPER)) {
                SniperComponent sniper = SniperComponent.KEY.get(this.player);
                if (sniper != null) sniper.recordTask(ModConfig.sniperTasksToReset());
            }
            if (game.isRole(this.player, ModRoles.VALENTINA)) {
                ValentinaComponent valentina = ValentinaComponent.KEY.get(this.player);
                if (valentina != null) valentina.recordTask();
            }
        }
        if (this.brin$killerBalancesBefore != null) {
            for (Map.Entry<UUID, Integer> entry : this.brin$killerBalancesBefore.entrySet()) {
                Player killer = this.player.level().getPlayerByUUID(entry.getKey());
                if (killer == null) continue;
                PlayerShopComponent shop = PlayerShopComponent.KEY.get(killer);
                if (shop == null) continue;
                boolean taskmaster = this.brin$taskmaster
                    && entry.getKey().equals(this.player.getUUID());
                int reward = taskmaster
                    ? Tunable.TASKMASTER_TASK_REWARD.intValue()
                    : Tunable.KILLER_TEAM_TASK_REWARD.intValue();
                shop.setBalance(entry.getValue() + reward);
                killer.displayClientMessage(
                    Component.literal(taskmaster
                        ? "任务大师完成任务，+" + reward + " 金币"
                        : "杀手完成任务，全队 +" + reward + " 金币"
                    ).withStyle(ChatFormatting.GOLD),
                    true
                );
            }
            this.brin$killerBalancesBefore = null;
        }
        if (this.brin$taskReward <= 0) return;
        PlayerShopComponent shop = PlayerShopComponent.KEY.get(this.player);
        shop.setBalance(this.brin$taskBalanceBefore + this.brin$taskReward);
        this.brin$taskReward = 0;
    }
    @Unique
    private static boolean brinIsStarstruck(Player player) {
        Role role = GameWorldComponent.KEY.get(player.level()).getRole(player);
        return role != null && BRIN_STARSTRUCK_ID.equals(role.identifier());
    }
}
