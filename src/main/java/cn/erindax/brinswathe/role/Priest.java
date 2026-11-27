package cn.erindax.brinswathe.role;

import cn.erindax.brinswathe.AbilityCost;
import cn.erindax.brinswathe.BrinsWathe;
import cn.erindax.brinswathe.ModRoles;
import cn.erindax.brinswathe.NoelleAccess;
import cn.erindax.brinswathe.Punishment;
import cn.erindax.brinswathe.component.FuneralComponent;
import cn.erindax.brinswathe.component.MediumComponent;
import cn.erindax.brinswathe.component.MorticianComponent;
import cn.erindax.brinswathe.component.ResurrectedComponent;
import cn.erindax.brinswathe.config.ModConfig;
import cn.erindax.brinswathe.config.Tunable;
import cn.erindax.brinswathe.entity.ArchivistSealedCorpse;
import cn.erindax.brinswathe.entity.BoneharvestedCorpse;
import cn.erindax.brinswathe.network.AbilityC2SPacket;
import dev.doctor4t.wathe.cca.GameWorldComponent;
import dev.doctor4t.wathe.cca.PlayerPoisonComponent;
import dev.doctor4t.wathe.cca.PlayerPsychoComponent;
import dev.doctor4t.wathe.cca.PlayerShopComponent;
import dev.doctor4t.wathe.entity.PlayerBodyEntity;
import dev.doctor4t.wathe.game.GameFunctions;
import java.util.UUID;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.BsXinQin.kinswathe.component.AbilityPlayerComponent;
import org.BsXinQin.kinswathe.component.PlayerEffectComponent;

public final class Priest {
    public static final ResourceLocation SACRIFICE_DEATH_REASON = BrinsWathe.id("priest_sacrifice");
    private static UUID sacrificing;

    private Priest() {
    }

    public static boolean isSacrificing(Player player) {
        return sacrificing != null && sacrificing.equals(player.getUUID());
    }

    public static boolean isIntactRealCorpse(PlayerBodyEntity body) {
        return MorticianComponent.isRealCorpse(body)
            && !((BoneharvestedCorpse) body).brin$isBoneharvested()
            && !NoelleAccess.isVultured(body)
            && ((ArchivistSealedCorpse) body).brin$getDeathGameTime() >= 0L;
    }

    public static void handleRevive(
        ServerPlayer player,
        GameWorldComponent gameWorld,
        AbilityPlayerComponent ability,
        AbilityC2SPacket payload
    ) {
        if (!gameWorld.isRole(player, ModRoles.PRIEST) || !GameFunctions.isPlayerAliveAndSurvival(player)) return;
        if (gameWorld.getGameStatus() != GameWorldComponent.GameStatus.ACTIVE) return;
        if (ability != null && ability.cooldown > 0) return;

        int cost = ModConfig.skillCost("priest");
        PlayerShopComponent shop = PlayerShopComponent.KEY.get(player);
        if (cost > 0 && (shop == null || shop.balance < cost)) return;
        if (payload.targetId() == null) return;

        Entity targetEntity = player.serverLevel().getEntity(payload.targetId());
        PlayerBodyEntity body = MorticianComponent.resolveTargetBody(targetEntity);
        if (body == null || !canReachBody(player, body)) return;

        if (!isIntactRealCorpse(body)) {
            player.displayClientMessage(Component.translatable("message.brinswathe.priest.invalid_corpse"), true);
            return;
        }

        ServerPlayer target = player.server.getPlayerList().getPlayer(body.getPlayerUuid());
        if (target == null
            || target == player
            || target.level() != player.level()
            || !target.isSpectator()
            || gameWorld.getRole(target) == null) {
            player.displayClientMessage(Component.translatable("message.brinswathe.priest.invalid_corpse"), true);
            return;
        }

        long deathGameTime = ((ArchivistSealedCorpse) body).brin$getDeathGameTime();
        long ageTicks = Math.max(body.tickCount, body.level().getGameTime() - deathGameTime);
        if (ageTicks > Tunable.PRIEST_MAX_DEATH_SECONDS.ticks()) {
            player.displayClientMessage(
                Component.translatable(
                    "message.brinswathe.priest.expired",
                    Tunable.PRIEST_MAX_DEATH_SECONDS.text()
                ),
                true
            );
            return;
        }

        if (!AbilityCost.spend(player, "priest")) return;

        if (body.getVehicle() instanceof Player carrier) {
            FuneralComponent carrierFuneral = FuneralComponent.KEY.get(carrier);
            if (carrierFuneral != null) carrierFuneral.putDown();
        }
        FuneralComponent priestFuneral = FuneralComponent.KEY.get(player);
        if (priestFuneral != null) priestFuneral.putDown();

        Vec3 revivePos = body.position();
        float reviveYaw = body.getYRot();
        body.discard();
        BoneharvesterCorpseManager.delayedCorpseAppearances.remove(target.getUUID());

        reviveTarget(target, revivePos, reviveYaw);
        sacrifice(player);

        player.playNotifySound(SoundEvents.TOTEM_USE, SoundSource.PLAYERS, 0.7F, 1.2F);
        target.playNotifySound(SoundEvents.TOTEM_USE, SoundSource.PLAYERS, 0.7F, 1.2F);
        player.displayClientMessage(
            Component.translatable("message.brinswathe.priest.sacrificed", target.getDisplayName())
                .withColor(ModRoles.PRIEST.color()),
            false
        );
        target.displayClientMessage(
            Component.translatable("message.brinswathe.priest.revived")
                .withColor(ModRoles.PRIEST.color()),
            true
        );
    }

    private static void reviveTarget(ServerPlayer target, Vec3 pos, float yaw) {
        if (target.isPassenger()) target.stopRiding();
        target.setCamera(target);
        target.setGameMode(GameType.ADVENTURE);
        target.connection.teleport(pos.x, pos.y, pos.z, yaw, 0.0F);
        target.setDeltaMovement(Vec3.ZERO);

        PlayerPoisonComponent poison = PlayerPoisonComponent.KEY.get(target);
        if (poison != null) poison.reset();
        PlayerEffectComponent effect = PlayerEffectComponent.KEY.get(target);
        if (effect != null && effect.stunTicks > 0) effect.reset();
        ResurrectedComponent resurrected = ResurrectedComponent.KEY.get(target);
        if (resurrected != null && resurrected.isResurrected) resurrected.reset();
        Punishment.cancel(target.getUUID());

        for (int slot = 0; slot < 9; slot++) {
            if (target.getInventory().getItem(slot).isEmpty()) {
                target.getInventory().selected = slot;
                break;
            }
        }

        MediumComponent medium = MediumComponent.KEY.get(target);
        if (medium != null) medium.reset();
        MediumComponent.resetTrainPlayer(target.getUUID());
    }

    private static void sacrifice(ServerPlayer priest) {
        if (priest.isPassenger()) priest.stopRiding();
        if (priest.isSleeping()) priest.stopSleeping();
        PlayerPsychoComponent psycho = PlayerPsychoComponent.KEY.get(priest);
        if (psycho != null && psycho.getPsychoTicks() > 0) psycho.stopPsycho();
        sacrificing = priest.getUUID();
        try {
            GameFunctions.killPlayer(priest, true, null, SACRIFICE_DEATH_REASON);
        } finally {
            sacrificing = null;
        }
    }

    private static boolean canReachBody(ServerPlayer player, PlayerBodyEntity body) {
        if (player.level() != body.level()) return false;
        double limit = Tunable.PRIEST_REVIVE_RANGE.doubleValue() + 0.75D;
        Vec3 eye = player.getEyePosition();
        AABB box = body.getBoundingBox().inflate(0.35D);
        if (box.contains(eye)) return true;
        Vec3 lookEnd = eye.add(player.getLookAngle().scale(limit));
        Vec3 targetPoint = box.clip(eye, lookEnd).orElseGet(() -> body.position().add(0.0D, 0.2D, 0.0D));
        if (eye.distanceToSqr(targetPoint) > limit * limit) return false;
        HitResult blockHit = player.level().clip(new ClipContext(
            eye,
            targetPoint,
            ClipContext.Block.COLLIDER,
            ClipContext.Fluid.NONE,
            player
        ));
        return blockHit.getType() == HitResult.Type.MISS
            || eye.distanceToSqr(blockHit.getLocation()) + 1.0E-4D >= eye.distanceToSqr(targetPoint);
    }
}
