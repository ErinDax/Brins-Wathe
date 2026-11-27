package cn.erindax.brinswathe.role;

import cn.erindax.brinswathe.component.TrapperComponent;
import cn.erindax.brinswathe.config.ModConfig;
import cn.erindax.brinswathe.entity.TrapperFangs;
import dev.doctor4t.wathe.cca.GameWorldComponent;
import dev.doctor4t.wathe.cca.PlayerShopComponent;
import dev.doctor4t.wathe.game.GameFunctions;
import java.util.UUID;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.projectile.EvokerFangs;
import org.BsXinQin.kinswathe.component.PlayerEffectComponent;

public final class TrapperTraps {
    private TrapperTraps() {
    }

    public static void checkTrap(ServerPlayer player, TrapperComponent comp) {
        for (UUID trapEntityId : comp.activeTrapEntityIds()) {
            var entity = player.serverLevel().getEntity(trapEntityId);
            if (entity == null || !entity.isAlive()) {
                comp.removeTrap(trapEntityId);
                continue;
            }
            for (ServerPlayer other : player.server.getPlayerList().getPlayers()) {
                if (other == player || other.level() != entity.level()) continue;
                if (!GameFunctions.isPlayerAliveAndSurvival(other)) continue;
                if (comp.isTrapped(other.getUUID())) continue;
                GameWorldComponent gameWorld = GameWorldComponent.KEY.get(other.level());
                if (gameWorld.canUseKillerFeatures(other)) continue;
                if (other.getBoundingBox().inflate(0.3D).intersects(entity.getBoundingBox())) {
                    PlayerEffectComponent effect = PlayerEffectComponent.KEY.get(other);
                    if (effect == null) continue;
                    effect.setStunTicks(TrapperComponent.TRAP_STUN_TICKS);
                    comp.trapPlayer(trapEntityId, other.getUUID());
                    payCatchReward(player);
                    other.level().playSound(
                        null,
                        other.blockPosition(),
                        SoundEvents.IRON_TRAPDOOR_CLOSE,
                        SoundSource.PLAYERS,
                        1.0F,
                        1.0F
                    );
                    entity.discard();
                    break;
                }
            }
        }
    }

    private static void payCatchReward(ServerPlayer trapper) {
        int reward = ModConfig.trapperCatchReward();
        if (reward <= 0) return;
        PlayerShopComponent shop = PlayerShopComponent.KEY.get(trapper);
        if (shop == null) return;
        shop.balance += reward;
        shop.sync();
        trapper.displayClientMessage(
            Component.translatable("message.brinswathe.trapper.catch_reward", reward),
            true
        );
    }

    public static boolean place(ServerPlayer player, boolean ignoreLimit) {
        TrapperComponent component = TrapperComponent.KEY.get(player);
        if (component == null) return false;
        if (!ignoreLimit && !component.canPlaceTrap()) return false;

        EvokerFangs trapEntity = new EvokerFangs(
            player.level(),
            player.getX(),
            player.getY(),
            player.getZ(),
            player.getYRot() * Mth.DEG_TO_RAD,
            Integer.MAX_VALUE,
            player
        );
        trapEntity.setSilent(true);
        ((TrapperFangs) trapEntity).brin$setTrapperTrap(true);
        trapEntity.addTag("brin_trapper_trap");
        if (!player.level().addFreshEntity(trapEntity)) return false;

        component.setTrap(trapEntity.getUUID(), ignoreLimit);
        player.level().playSound(
            null, player.blockPosition(), SoundEvents.CHAIN_PLACE, SoundSource.PLAYERS, 1.0F, 1.0F);
        return true;
    }
}
