package cn.erindax.brinswathe.entity;

import cn.erindax.brinswathe.ModEntities;
import cn.erindax.brinswathe.ModItems;
import cn.erindax.brinswathe.ModRoles;
import cn.erindax.brinswathe.ModSounds;
import cn.erindax.brinswathe.component.MorticianComponent;
import cn.erindax.brinswathe.config.Tunable;
import dev.doctor4t.wathe.game.GameFunctions;
import net.minecraft.core.Holder;
import net.minecraft.core.particles.ItemParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSoundPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.ThrowableItemProjectile;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import org.BsXinQin.kinswathe.component.PlayerEffectComponent;
import org.jetbrains.annotations.NotNull;

public class IceBallEntity extends ThrowableItemProjectile {
    private static final double SOUND_RANGE = 24.0D;
    private static final double VERTICAL_REACH = 2.5D;

    public IceBallEntity(EntityType<? extends IceBallEntity> type, Level level) {
        super(type, level);
    }

    public IceBallEntity(Level level, LivingEntity shooter) {
        super(ModEntities.ICE_BALL, shooter, level);
    }

    @Override
    @NotNull
    protected Item getDefaultItem() {
        return ModItems.ICE_BALL;
    }

    @Override
    protected boolean canHitEntity(@NotNull Entity target) {
        return false;
    }

    @Override
    protected void onHitBlock(@NotNull BlockHitResult result) {
        super.onHitBlock(result);
        if (!(this.level() instanceof ServerLevel serverLevel)) return;

        Vec3 hit = result.getLocation();
        double radius = Math.max(0.5D, Tunable.ICE_MAGE_BLAST_DIAMETER.doubleValue() / 2.0D);
        double radiusSqr = radius * radius;
        int freezeTicks = Math.max(1, Tunable.ICE_MAGE_FREEZE_SECONDS.ticks());
        Entity owner = this.getOwner();

        playAttenuatedExplosionSound(serverLevel, hit);
        serverLevel.sendParticles(
            ParticleTypes.SNOWFLAKE,
            hit.x,
            hit.y + 0.15D,
            hit.z,
            48,
            radius * 0.45D,
            0.35D,
            radius * 0.45D,
            0.06D
        );
        serverLevel.sendParticles(
            new ItemParticleOption(ParticleTypes.ITEM, ModItems.ICE_BALL.getDefaultInstance()),
            hit.x,
            hit.y + 0.15D,
            hit.z,
            24,
            0.25D,
            0.25D,
            0.25D,
            0.12D
        );

        String secondsText = Tunable.ICE_MAGE_FREEZE_SECONDS.text();
        for (ServerPlayer player : serverLevel.players()) {
            if (player == owner || !GameFunctions.isPlayerAliveAndSurvival(player)) continue;
            if (MorticianComponent.isDisguisedPlayer(player)) continue;
            if (Math.abs(player.getY() - hit.y) > VERTICAL_REACH
                && Math.abs(player.getEyeY() - hit.y) > VERTICAL_REACH) {
                continue;
            }
            double dx = player.getX() - hit.x;
            double dz = player.getZ() - hit.z;
            if (dx * dx + dz * dz > radiusSqr) continue;

            PlayerEffectComponent effect = PlayerEffectComponent.KEY.get(player);
            if (effect != null && effect.stunTicks < freezeTicks) {
                effect.setStunTicks(freezeTicks);
            }
            player.setTicksFrozen(Math.max(player.getTicksFrozen(), 135));
            player.setDeltaMovement(Vec3.ZERO);
            player.hurtMarked = true;
            player.displayClientMessage(
                Component.translatable("message.brinswathe.ice_mage.frozen", secondsText)
                    .withColor(ModRoles.ICE_MAGE.color()),
                true
            );
        }
        this.discard();
    }

    private static void playAttenuatedExplosionSound(ServerLevel level, Vec3 pos) {
        long seed = level.getRandom().nextLong();
        double maxDistSqr = SOUND_RANGE * SOUND_RANGE;
        for (ServerPlayer listener : level.players()) {
            double distSqr = listener.distanceToSqr(pos.x, pos.y, pos.z);
            if (distSqr > maxDistSqr) continue;
            double dist = Math.sqrt(distSqr);
            float volume = Mth.clamp(1.0F - (float) (dist / SOUND_RANGE), 0.12F, 1.0F);
            listener.connection.send(new ClientboundSoundPacket(
                Holder.direct(ModSounds.ICE_BALL_EXPLODE),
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
