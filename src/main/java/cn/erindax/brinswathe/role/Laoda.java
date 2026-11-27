package cn.erindax.brinswathe.role;

import cn.erindax.brinswathe.AbilityCost;
import cn.erindax.brinswathe.ModRoles;
import cn.erindax.brinswathe.ModSounds;
import cn.erindax.brinswathe.Pushed;
import cn.erindax.brinswathe.component.MorticianComponent;
import cn.erindax.brinswathe.config.ModConfig;
import cn.erindax.brinswathe.config.Tunable;
import cn.erindax.brinswathe.network.AbilityC2SPacket;
import dev.doctor4t.wathe.cca.GameWorldComponent;
import dev.doctor4t.wathe.game.GameFunctions;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSoundPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.BsXinQin.kinswathe.component.AbilityPlayerComponent;
import org.BsXinQin.kinswathe.component.PlayerEffectComponent;

public final class Laoda {
    private static final double SOUND_RANGE = 20.0D;

    private Laoda() {
    }

    public static void handleElbow(
        ServerPlayer player,
        GameWorldComponent gameWorld,
        AbilityPlayerComponent ability,
        AbilityC2SPacket payload
    ) {
        if (!gameWorld.isRole(player, ModRoles.LAODA) || !GameFunctions.isPlayerAliveAndSurvival(player)) return;
        if (ability == null || ability.cooldown > 0 || payload.targetId() == null) return;
        ServerPlayer target = player.server.getPlayerList().getPlayer(payload.targetId());
        if (target == null || !canElbow(player, target)) return;
        if (!AbilityCost.spend(player, "laoda")) return;
        applyElbow(player, target);
        ability.setAbilityCooldown(ModConfig.skillCooldownSeconds("laoda"));
    }

    public static boolean executeCopiedElbow(ServerPlayer player, ServerPlayer target) {
        if (!canElbow(player, target)) return false;
        applyElbow(player, target);
        return true;
    }

    public static boolean canElbow(Player attacker, Player target) {
        if (target == attacker || target.level() != attacker.level()) return false;
        if (!GameFunctions.isPlayerAliveAndSurvival(target) || MorticianComponent.isDisguisedPlayer(target)) {
            return false;
        }
        double range = Tunable.LAODA_ELBOW_RANGE.doubleValue();
        Vec3 eye = attacker.getEyePosition();
        AABB box = target.getBoundingBox().inflate(0.25D);
        if (box.contains(eye)) return true;
        Vec3 end = eye.add(attacker.getViewVector(1.0F).scale(range + 0.6D));
        Vec3 point = box.clip(eye, end).orElseGet(box::getCenter);
        if (eye.distanceToSqr(point) > (range + 0.6D) * (range + 0.6D)) return false;
        HitResult hit = attacker.level().clip(new ClipContext(
            eye,
            point,
            ClipContext.Block.COLLIDER,
            ClipContext.Fluid.NONE,
            attacker
        ));
        return hit.getType() == HitResult.Type.MISS
            || eye.distanceToSqr(hit.getLocation()) + 1.0E-4D >= eye.distanceToSqr(point);
    }

    private static void applyElbow(ServerPlayer attacker, ServerPlayer target) {
        int stunTicks = Math.max(1, Tunable.LAODA_ELBOW_STUN_SECONDS.ticks());
        PlayerEffectComponent effect = PlayerEffectComponent.KEY.get(target);
        if (effect != null && effect.stunTicks < stunTicks) {
            effect.setStunTicks(stunTicks);
        }
        if (target.isSleeping()) {
            target.stopSleepInBed(true, true);
        }
        float yawRad = attacker.getYRot() * Mth.DEG_TO_RAD;
        target.knockback(0.55D, Mth.sin(yawRad), -Mth.cos(yawRad));
        target.hurtMarked = true;
        Pushed.mark(target);
        attacker.swing(InteractionHand.MAIN_HAND, true);

        attacker.level().playSound(
            null,
            target.getX(),
            target.getEyeY(),
            target.getZ(),
            SoundEvents.PLAYER_ATTACK_STRONG,
            SoundSource.PLAYERS,
            1.0F,
            0.9F
        );
        playAttenuatedSound(attacker.serverLevel(), attacker.position(), ModSounds.LAODA_MAN);

        attacker.displayClientMessage(
            Component.translatable("message.brinswathe.laoda.elbowed_self", target.getDisplayName())
                .withColor(ModRoles.LAODA.color()),
            true
        );
        target.displayClientMessage(
            Component.translatable("message.brinswathe.laoda.elbowed_target", Tunable.LAODA_ELBOW_STUN_SECONDS.text())
                .withColor(ModRoles.LAODA.color()),
            true
        );
    }

    public static void playAttenuatedSound(ServerLevel level, Vec3 pos, SoundEvent sound) {
        long seed = level.getRandom().nextLong();
        double maxDistSqr = SOUND_RANGE * SOUND_RANGE;
        for (ServerPlayer listener : level.players()) {
            double distSqr = listener.distanceToSqr(pos.x, pos.y, pos.z);
            if (distSqr > maxDistSqr) continue;
            double dist = Math.sqrt(distSqr);
            float volume = Mth.clamp(1.0F - (float) (dist / SOUND_RANGE), 0.12F, 1.0F);
            listener.connection.send(new ClientboundSoundPacket(
                Holder.direct(sound),
                SoundSource.PLAYERS,
                pos.x,
                pos.y,
                pos.z,
                volume,
                1.0F,
                seed
            ));
        }
    }
}
