package cn.erindax.brinswathe.mixin.compat.stupidexpress;

import cn.erindax.brinswathe.component.MorticianComponent;
import cn.erindax.brinswathe.config.Tunable;
import cn.erindax.brinswathe.entity.ArchivistSealedCorpse;
import cn.erindax.brinswathe.entity.BoneharvestedCorpse;
import cn.erindax.brinswathe.voice.ModVoiceChatPlugin;
import dev.doctor4t.wathe.cca.GameWorldComponent;
import dev.doctor4t.wathe.entity.PlayerBodyEntity;
import dev.doctor4t.wathe.game.GameFunctions;
import net.fabricmc.fabric.api.event.player.UseEntityCallback;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import org.ladysnake.cca.api.v3.component.ComponentKey;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

@Pseudo
@Mixin(targets = "pro.fazeclan.river.stupid_express.role.necromancer.RevivalSelectionHandler")
public abstract class StupidExpressNecromancerRevivalMixin {
    @ModifyArg(
        method = "init",
        at = @At(
            value = "INVOKE",
            target = "Lnet/fabricmc/fabric/api/event/Event;register(Ljava/lang/Object;)V"
        ),
        index = 0,
        require = 0
    )
    private static Object brinPreventProtectedCorpseRevival(Object listener) {
        if (!(listener instanceof UseEntityCallback callback)) return listener;
        return (UseEntityCallback) (player, level, hand, entity, hitResult) -> {
            PlayerBodyEntity body = MorticianComponent.resolveTargetBody(entity);
            var role = GameWorldComponent.KEY.get(level).getRole(player);
            boolean isNecromancer = role != null
                && "stupid_express".equals(role.identifier().getNamespace())
                && "necromancer".equals(role.identifier().getPath());
            if (isNecromancer && body != null) {
                if (((ArchivistSealedCorpse) body).brin$isArchivistSealed()
                    || ((BoneharvestedCorpse) body).brin$isBoneharvested()) {
                    return InteractionResult.FAIL;
                }
                if (MorticianComponent.isDisguiseBody(body)
                    && player instanceof ServerPlayer necromancer
                    && level instanceof ServerLevel serverLevel) {
                    ServerPlayer skinPlayer = (ServerPlayer) serverLevel.getPlayerByUUID(body.getPlayerUuid());
                    if (skinPlayer == null || !skinPlayer.isSpectator()) {
                        if (!GameFunctions.isPlayerAliveAndSurvival(necromancer)) return InteractionResult.PASS;
                        if (!brinConsumeNecromancerCharge(necromancer, serverLevel)) return InteractionResult.PASS;
                        body.discard();
                        MorticianComponent.onTeammateOperated(body, true);
                        int glowTicks = Tunable.NECROMANCER_REVIVE_GLOW_SECONDS.ticks();
                        if (glowTicks > 0) {
                            necromancer.addEffect(new MobEffectInstance(MobEffects.GLOWING, glowTicks, 0, false, false));
                        }
                        return InteractionResult.SUCCESS;
                    }
                }
            }
            InteractionResult result = callback.interact(
                player,
                level,
                hand,
                body != null ? body : entity,
                hitResult
            );
            if (result.consumesAction()
                && body != null
                && player instanceof ServerPlayer necromancer
                && level instanceof ServerLevel serverLevel) {
                if (MorticianComponent.isDisguiseBody(body)) {
                    MorticianComponent.onTeammateOperated(body, true);
                }
                ServerPlayer revived = (ServerPlayer) serverLevel.getPlayerByUUID(body.getPlayerUuid());
                if (revived != null) {
                    int glowTicks = Tunable.NECROMANCER_REVIVE_GLOW_SECONDS.ticks();
                    if (glowTicks > 0) {
                        revived.addEffect(new MobEffectInstance(MobEffects.GLOWING, glowTicks, 0, false, false));
                        necromancer.addEffect(new MobEffectInstance(MobEffects.GLOWING, glowTicks, 0, false, false));
                    }
                    ModVoiceChatPlugin.addPlayer(necromancer.getUUID());
                    ModVoiceChatPlugin.addPlayer(revived.getUUID());
                }
            }
            return result;
        };
    }

    @Unique
    private static boolean brinConsumeNecromancerCharge(ServerPlayer necromancer, ServerLevel level) {
        try {
            Class<?> necroClass = Class.forName(
                "pro.fazeclan.river.stupid_express.role.necromancer.cca.NecromancerComponent"
            );
            Object necroKey = necroClass.getField("KEY").get(null);
            if (!(necroKey instanceof ComponentKey<?> worldKey)) return false;
            Object necroComp = worldKey.get(level);
            if (necroComp == null) return false;
            int revives = (Integer) necroClass.getMethod("getAvailableRevives").invoke(necroComp);
            if (revives < 1) return false;

            Class<?> cdClass = Class.forName("pro.fazeclan.river.stupid_express.cca.AbilityCooldownComponent");
            Object cdKey = cdClass.getField("KEY").get(null);
            if (!(cdKey instanceof ComponentKey<?> playerKey)) return false;
            Object cdComp = playerKey.get(necromancer);
            if (cdComp == null || (Boolean) cdClass.getMethod("hasCooldown").invoke(cdComp)) return false;

            cdClass.getMethod("setCooldown", int.class).invoke(cdComp, 3600);
            necroClass.getMethod("decreaseAvailableRevives").invoke(necroComp);
            necroClass.getMethod("sync").invoke(necroComp);
            return true;
        } catch (ReflectiveOperationException | RuntimeException ignored) {
            return false;
        }
    }
}
