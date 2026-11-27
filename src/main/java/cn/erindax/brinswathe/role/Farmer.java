package cn.erindax.brinswathe.role;

import cn.erindax.brinswathe.ModItems;
import cn.erindax.brinswathe.ModRoles;
import cn.erindax.brinswathe.Pushed;
import cn.erindax.brinswathe.component.MorticianComponent;
import cn.erindax.brinswathe.config.Tunable;
import dev.doctor4t.wathe.cca.GameWorldComponent;
import dev.doctor4t.wathe.cca.PlayerMoodComponent;
import dev.doctor4t.wathe.game.GameConstants;
import dev.doctor4t.wathe.game.GameFunctions;
import java.util.ArrayList;
import java.util.List;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.BsXinQin.kinswathe.component.GameSafeComponent;
import org.jetbrains.annotations.Nullable;

public final class Farmer {
    private static final String WHIP_HITS_TAG = "BrinWhipHits";

    private Farmer() {
    }

    public static void init() {
        AttackEntityCallback.EVENT.register((player, level, hand, entity, hitResult) -> {
            if (hand != InteractionHand.MAIN_HAND || !player.getMainHandItem().is(ModItems.WHIP)) {
                return InteractionResult.PASS;
            }
            if (!(entity instanceof Player target) || target == player) return InteractionResult.PASS;
            if (level.isClientSide) return InteractionResult.SUCCESS;
            if (!(player instanceof ServerPlayer attacker) || !(target instanceof ServerPlayer victim)) {
                return InteractionResult.PASS;
            }
            return knockbackWithWhip(attacker, victim)
                ? InteractionResult.SUCCESS
                : InteractionResult.FAIL;
        });
    }

    public static int remainingLeftUses(ItemStack stack) {
        int maxUses = Math.max(1, Tunable.FARMER_WHIP_MAX_LEFT_USES.intValue());
        CustomData data = stack.get(DataComponents.CUSTOM_DATA);
        int used = data == null ? 0 : Math.max(0, data.copyTag().getInt(WHIP_HITS_TAG));
        return Math.max(0, maxUses - used);
    }

    public static boolean hasClientAimedTarget(Player viewer) {
        return raycastTarget(viewer) != null;
    }

    @Nullable
    public static ServerPlayer findAimedTarget(ServerPlayer farmer) {
        Player found = raycastTarget(farmer);
        return found instanceof ServerPlayer sp ? sp : null;
    }

    @Nullable
    private static Player raycastTarget(Player viewer) {
        double range = Tunable.FARMER_WHIP_RANGE.doubleValue();
        Vec3 eye = viewer.getEyePosition();
        Vec3 look = viewer.getViewVector(1.0F);
        Vec3 end = eye.add(look.scale(range));
        HitResult blockHit = viewer.level().clip(new ClipContext(
            eye,
            end,
            ClipContext.Block.COLLIDER,
            ClipContext.Fluid.NONE,
            viewer
        ));
        if (blockHit.getType() != HitResult.Type.MISS) {
            end = blockHit.getLocation();
        }
        AABB box = viewer.getBoundingBox().expandTowards(look.scale(range)).inflate(1.0D);
        EntityHitResult entityHit = ProjectileUtil.getEntityHitResult(
            viewer.level(),
            viewer,
            eye,
            end,
            box,
            candidate -> candidate instanceof Player other
                && other != viewer
                && GameFunctions.isPlayerAliveAndSurvival(other)
                && !MorticianComponent.isDisguisedPlayer(other),
            0.25F
        );
        return entityHit != null && entityHit.getEntity() instanceof Player target ? target : null;
    }

    public static boolean dispatchRandomTask(ServerPlayer farmer, ServerPlayer target) {
        if (CowboyDuel.isActive() || Disarm.isDisarmed(farmer)) return false;
        if (GameSafeComponent.KEY.get(farmer.level()).isGameSafe) return false;
        if (!GameFunctions.isPlayerAliveAndSurvival(farmer) || !GameFunctions.isPlayerAliveAndSurvival(target)) {
            return false;
        }
        if (farmer == target || farmer.level() != target.level() || MorticianComponent.isDisguisedPlayer(target)) {
            return false;
        }
        if (farmer.getCooldowns().isOnCooldown(ModItems.WHIP)) return false;
        double limit = Tunable.FARMER_WHIP_RANGE.doubleValue() + 1.0D;
        if (farmer.distanceToSqr(target) > limit * limit) return false;

        GameWorldComponent game = GameWorldComponent.KEY.get(farmer.level());
        PlayerMoodComponent mood = PlayerMoodComponent.KEY.get(target);
        if (game == null || !game.isRunning() || mood == null) return false;

        PlayerMoodComponent.Task chosen = pickRandomTaskType(game, target, mood);
        if (chosen == null) {
            farmer.displayClientMessage(Component.translatable("message.brinswathe.farmer.tasks_full", target.getDisplayName()), true);
            return false;
        }

        mood.tasks.put(chosen, createTask(chosen));
        mood.sync();

        int cdTicks = Tunable.FARMER_WHIP_COOLDOWN_SECONDS.ticks();
        if (cdTicks > 0) {
            farmer.getCooldowns().addCooldown(ModItems.WHIP, cdTicks);
        }

        farmer.swing(InteractionHand.MAIN_HAND, true);
        farmer.level().playSound(
            null,
            farmer.getX(),
            farmer.getEyeY(),
            farmer.getZ(),
            SoundEvents.FISHING_BOBBER_RETRIEVE,
            SoundSource.PLAYERS,
            1.0F,
            0.7F
        );
        farmer.displayClientMessage(
            Component.translatable("message.brinswathe.farmer.whipped_task", target.getDisplayName())
                .withColor(ModRoles.FARMER.color()),
            true
        );
        target.playNotifySound(SoundEvents.LEASH_KNOT_PLACE, SoundSource.PLAYERS, 0.8F, 1.35F);
        target.displayClientMessage(
            Component.translatable("message.brinswathe.farmer.received_task")
                .withColor(ModRoles.FARMER.color()),
            true
        );
        return true;
    }

    @Nullable
    private static PlayerMoodComponent.Task pickRandomTaskType(
        GameWorldComponent game,
        ServerPlayer target,
        PlayerMoodComponent mood
    ) {
        if (game.isRole(target, ModRoles.LIANGZI)) {
            return mood.tasks.containsKey(PlayerMoodComponent.Task.EAT) ? null : PlayerMoodComponent.Task.EAT;
        }
        List<PlayerMoodComponent.Task> available = new ArrayList<>(4);
        for (PlayerMoodComponent.Task task : PlayerMoodComponent.Task.values()) {
            if (!mood.tasks.containsKey(task)) available.add(task);
        }
        if (available.isEmpty()) return null;
        return available.get(target.getRandom().nextInt(available.size()));
    }

    private static PlayerMoodComponent.TrainTask createTask(PlayerMoodComponent.Task type) {
        return switch (type) {
            case SLEEP -> new PlayerMoodComponent.SleepTask(GameConstants.SLEEP_TASK_DURATION);
            case OUTSIDE -> new PlayerMoodComponent.OutsideTask(GameConstants.OUTSIDE_TASK_DURATION);
            case EAT -> new PlayerMoodComponent.EatTask();
            case DRINK -> new PlayerMoodComponent.DrinkTask();
        };
    }

    private static boolean knockbackWithWhip(ServerPlayer attacker, ServerPlayer target) {
        if (CowboyDuel.isActive() || Disarm.isDisarmed(attacker)) return false;
        if (GameSafeComponent.KEY.get(attacker.level()).isGameSafe) return false;
        if (!GameFunctions.isPlayerAliveAndSurvival(attacker) || !GameFunctions.isPlayerAliveAndSurvival(target)) {
            return false;
        }
        if (MorticianComponent.isDisguisedPlayer(target)) return false;

        ItemStack stack = attacker.getMainHandItem();
        if (!stack.is(ModItems.WHIP)) return false;

        double strength = Tunable.FARMER_WHIP_KNOCKBACK.doubleValue();
        float yawRad = attacker.getYRot() * Mth.DEG_TO_RAD;
        target.knockback(strength, Mth.sin(yawRad), -Mth.cos(yawRad));
        target.hurtMarked = true;
        Pushed.mark(target);

        attacker.level().playSound(
            null,
            target.getX(),
            target.getEyeY(),
            target.getZ(),
            SoundEvents.PLAYER_ATTACK_KNOCKBACK,
            SoundSource.PLAYERS,
            1.0F,
            1.0F
        );
        attacker.level().playSound(
            null,
            attacker.getX(),
            attacker.getEyeY(),
            attacker.getZ(),
            SoundEvents.FISHING_BOBBER_RETRIEVE,
            SoundSource.PLAYERS,
            1.0F,
            0.6F
        );

        int maxUses = Math.max(1, Tunable.FARMER_WHIP_MAX_LEFT_USES.intValue());
        CustomData existing = stack.get(DataComponents.CUSTOM_DATA);
        CompoundTag tag = existing == null ? new CompoundTag() : existing.copyTag();
        int used = Math.max(0, tag.getInt(WHIP_HITS_TAG)) + 1;
        if (used >= maxUses) {
            stack.shrink(1);
            attacker.inventoryMenu.broadcastChanges();
            attacker.level().playSound(
                null,
                attacker.blockPosition(),
                SoundEvents.ITEM_BREAK,
                SoundSource.PLAYERS,
                1.0F,
                1.0F
            );
            attacker.displayClientMessage(Component.translatable("message.brinswathe.farmer.whip_broken"), true);
        } else {
            tag.putInt(WHIP_HITS_TAG, used);
            stack.set(DataComponents.CUSTOM_DATA, CustomData.of(tag));
            attacker.inventoryMenu.broadcastChanges();
            attacker.displayClientMessage(
                Component.translatable("message.brinswathe.farmer.whip_left_uses", maxUses - used),
                true
            );
        }
        return true;
    }
}
