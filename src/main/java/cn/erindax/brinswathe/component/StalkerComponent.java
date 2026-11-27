package cn.erindax.brinswathe.component;

import cn.erindax.brinswathe.ModModifiers;
import cn.erindax.brinswathe.ModRoles;
import cn.erindax.brinswathe.role.CowboyDuel;
import cn.erindax.brinswathe.config.ModConfig;
import cn.erindax.brinswathe.config.Tunable;
import dev.doctor4t.wathe.cca.GameWorldComponent;
import dev.doctor4t.wathe.game.GameFunctions;
import java.util.UUID;
import net.minecraft.ChatFormatting;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.ladysnake.cca.api.v3.component.ComponentKey;
import org.ladysnake.cca.api.v3.component.ComponentRegistry;
import org.ladysnake.cca.api.v3.component.sync.AutoSyncedComponent;
import org.ladysnake.cca.api.v3.component.tick.ServerTickingComponent;

public class StalkerComponent implements AutoSyncedComponent, ServerTickingComponent {
    public static final ComponentKey<StalkerComponent> KEY = ComponentRegistry.getOrCreate(
        ResourceLocation.fromNamespaceAndPath("brinswathe", "stalker"),
        StalkerComponent.class
    );
    private static final int POSITION_SYNC_INTERVAL_TICKS = 10;
    private final Player player;
    @Nullable
    private UUID targetId;
    private int cooldownTicks;
    private double targetX;
    private double targetY;
    private double targetZ;
    public StalkerComponent(Player player) {
        this.player = player;
    }

    @Nullable
    public UUID targetId() {
        return this.targetId;
    }
    public int cooldownTicks() {
        return this.cooldownTicks;
    }

    public Vec3 lastKnownTargetPos() {
        return new Vec3(this.targetX, this.targetY, this.targetZ);
    }

    public static boolean tryTrackCopied(ServerPlayer stalker, ServerPlayer target) {
        GameWorldComponent gameWorld = GameWorldComponent.KEY.get(stalker.level());
        if (gameWorld.getGameStatus() != GameWorldComponent.GameStatus.ACTIVE) return false;
        if (!GameFunctions.isPlayerAliveAndSurvival(stalker)) return false;
        if (target == stalker || !GameFunctions.isPlayerAliveAndSurvival(target)) return false;
        if (!isAimedAt(stalker, target)) return false;
        StalkerComponent component = KEY.get(stalker);
        if (component == null || target.getUUID().equals(component.targetId)) return false;
        component.track(target);
        return true;
    }

    public static void tryTrack(ServerPlayer stalker, ServerPlayer target) {
        GameWorldComponent gameWorld = GameWorldComponent.KEY.get(stalker.level());
        if (!gameWorld.isRole(stalker, ModRoles.STALKER)) return;
        if (gameWorld.getGameStatus() != GameWorldComponent.GameStatus.ACTIVE) return;
        if (!GameFunctions.isPlayerAliveAndSurvival(stalker)) return;
        if (target == stalker || !GameFunctions.isPlayerAliveAndSurvival(target)) return;
        if (!isAimedAt(stalker, target)) return;
        StalkerComponent component = KEY.get(stalker);
        if (component == null) return;

        if (target.getUUID().equals(component.targetId)) {
            stalker.displayClientMessage(
                Component.translatable("message.brinswathe.stalker.already", target.getDisplayName())
                    .withStyle(ChatFormatting.GRAY),
                true
            );
            return;
        }
        if (component.cooldownTicks > 0) {
            stalker.displayClientMessage(
                Component.translatable("tip.kinswathe.cooldown", component.cooldownTicks / 20)
                    .withStyle(ChatFormatting.RED),
                true
            );
            return;
        }
        component.track(target);
    }

    public static boolean isAimedAt(Player stalker, Player target) {
        if (stalker.level() != target.level()) return false;
        double range = Tunable.STALKER_AIM_RANGE.doubleValue();
        Vec3 eye = stalker.getEyePosition();
        Vec3 end = eye.add(stalker.getViewVector(1.0F).scale(range));
        HitResult blockHit = stalker.level().clip(new ClipContext(
            eye, end, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, stalker));
        double maxDistSqr = blockHit.getType() == HitResult.Type.MISS
            ? range * range
            : eye.distanceToSqr(blockHit.getLocation());
        var clip = target.getBoundingBox().inflate(0.1D).clip(eye, end);
        return clip.isPresent() && eye.distanceToSqr(clip.get()) <= maxDistSqr;
    }
    private void track(ServerPlayer target) {
        this.targetId = target.getUUID();
        this.rememberPosition(target);
        int configuredSeconds = Math.max(0, ModConfig.skillCooldownSeconds("stalker"));
        boolean unlimited = ModModifiers.hasModifier(this.player, ModModifiers.FAST2FAST);
        this.cooldownTicks = unlimited ? 0 : configuredSeconds * 20;
        if (this.player instanceof ServerPlayer stalker) {
            stalker.playNotifySound(SoundEvents.SPYGLASS_USE, SoundSource.PLAYERS, 1.0F, 1.0F);
            stalker.displayClientMessage(
                Component.translatable(
                    unlimited
                        ? "message.brinswathe.stalker.tracking_unlimited"
                        : "message.brinswathe.stalker.tracking",
                    target.getDisplayName(),
                    configuredSeconds
                ).withStyle(ChatFormatting.LIGHT_PURPLE),
                false
            );
        }
        this.sync();
    }
    @Override
    public void serverTick() {
        if (CowboyDuel.isActive()) return;
        if (!(this.player instanceof ServerPlayer stalker)) return;
        GameWorldComponent gameWorld = GameWorldComponent.KEY.get(stalker.level());
        if ((!gameWorld.isRole(stalker, ModRoles.STALKER) && !gameWorld.isRole(stalker, ModRoles.COPYCAT))
            || !GameFunctions.isPlayerAliveAndSurvival(stalker)
            || gameWorld.getGameStatus() != GameWorldComponent.GameStatus.ACTIVE) {
            this.reset();
            return;
        }
        if (this.cooldownTicks > 0) {
            if (ModModifiers.hasModifier(stalker, ModModifiers.FAST2FAST)) {
                this.cooldownTicks = 0;
            } else {
                this.cooldownTicks--;
            }
            this.sync();
        }
        if (this.targetId == null || stalker.getServer() == null) return;
        ServerPlayer target = stalker.getServer().getPlayerList().getPlayer(this.targetId);
        if (target == null
            || target.level() != stalker.level()
            || !GameFunctions.isPlayerAliveAndSurvival(target)) {
            this.targetId = null;
            stalker.playNotifySound(SoundEvents.SOUL_ESCAPE.value(), SoundSource.PLAYERS, 0.7F, 0.8F);
            stalker.displayClientMessage(
                Component.translatable("message.brinswathe.stalker.lost").withStyle(ChatFormatting.GRAY),
                false
            );
            this.sync();
            return;
        }
        this.rememberPosition(target);
        if (stalker.tickCount % POSITION_SYNC_INTERVAL_TICKS == 0) this.sync();
    }
    private void rememberPosition(ServerPlayer target) {
        this.targetX = target.getX();
        this.targetY = target.getY();
        this.targetZ = target.getZ();
    }
    public void reset() {
        if (this.targetId == null && this.cooldownTicks <= 0) return;
        this.targetId = null;
        this.cooldownTicks = 0;
        this.sync();
    }

    public void sync() {
        KEY.sync(this.player);
    }
    @Override
    public void readFromNbt(@NotNull CompoundTag tag, HolderLookup.Provider registryAccess) {
        this.targetId = tag.hasUUID("targetId") ? tag.getUUID("targetId") : null;
        this.cooldownTicks = tag.getInt("cooldownTicks");
        this.targetX = tag.getDouble("targetX");
        this.targetY = tag.getDouble("targetY");
        this.targetZ = tag.getDouble("targetZ");
    }
    @Override
    public void writeToNbt(@NotNull CompoundTag tag, HolderLookup.Provider registryAccess) {
        if (this.targetId != null) tag.putUUID("targetId", this.targetId);
        tag.putInt("cooldownTicks", this.cooldownTicks);
        tag.putDouble("targetX", this.targetX);
        tag.putDouble("targetY", this.targetY);
        tag.putDouble("targetZ", this.targetZ);
    }
}
