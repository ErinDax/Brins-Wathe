package cn.erindax.brinswathe.component;

import cn.erindax.brinswathe.registry.ModRoles;
import cn.erindax.brinswathe.config.Tunable;
import cn.erindax.brinswathe.entity.StalkerCameraMine;
import cn.erindax.brinswathe.role.CowboyDuel;
import dev.doctor4t.wathe.cca.GameWorldComponent;
import dev.doctor4t.wathe.game.GameFunctions;
import java.util.List;
import java.util.UUID;
import net.minecraft.ChatFormatting;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.TicketType;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.EvokerFangs;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.ladysnake.cca.api.v3.component.ComponentKey;
import org.ladysnake.cca.api.v3.component.ComponentRegistry;
import org.ladysnake.cca.api.v3.component.sync.AutoSyncedComponent;
import org.ladysnake.cca.api.v3.component.tick.ClientTickingComponent;
import org.ladysnake.cca.api.v3.component.tick.ServerTickingComponent;

public class StalkerComponent implements AutoSyncedComponent, ServerTickingComponent, ClientTickingComponent {
    public static final ComponentKey<StalkerComponent> KEY = ComponentRegistry.getOrCreate(
        ResourceLocation.fromNamespaceAndPath("brinswathe", "stalker"),
        StalkerComponent.class
    );

    private static final double MINE_TRIGGER_REACH = 0.35D;

    private final Player player;
    @Nullable
    private UUID targetId;
    private String targetName = "";
    private int monitorRemainingTicks;
    private boolean watching;
    private int beingMonitoredTicks;
    private boolean copiedMineGranted;

    public StalkerComponent(Player player) {
        this.player = player;
    }

    @Nullable
    public UUID targetId() {
        return this.targetId;
    }

    public String targetName() {
        return this.targetName == null ? "" : this.targetName;
    }

    public int monitorRemainingTicks() {
        return this.monitorRemainingTicks;
    }

    public boolean hasActiveCamera() {
        return this.targetId != null && this.monitorRemainingTicks > 0;
    }

    public boolean isWatching() {
        return this.watching && this.hasActiveCamera();
    }

    public boolean isBeingMonitored() {
        return this.beingMonitoredTicks > 0;
    }

    public boolean copiedMineGranted() {
        return this.copiedMineGranted;
    }

    public void markCopiedMineGranted() {
        this.copiedMineGranted = true;
        this.sync();
    }

    public int cooldownTicks() {
        return 0;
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

    public static boolean toggleMonitoring(ServerPlayer stalker) {
        GameWorldComponent gameWorld = GameWorldComponent.KEY.get(stalker.level());
        if (gameWorld == null || gameWorld.getGameStatus() != GameWorldComponent.GameStatus.ACTIVE) return false;
        if (!gameWorld.isRole(stalker, ModRoles.STALKER) && !gameWorld.isRole(stalker, ModRoles.COPYCAT)) return false;
        if (!GameFunctions.isPlayerAliveAndSurvival(stalker)) return false;

        StalkerComponent comp = KEY.get(stalker);
        if (comp == null) return false;
        if (!comp.hasActiveCamera()) {
            stalker.displayClientMessage(
                Component.translatable("message.brinswathe.stalker.no_camera").withStyle(ChatFormatting.GRAY),
                true
            );
            return false;
        }

        if (comp.watching) {
            comp.watching = false;
            comp.sync();
            stalker.playNotifySound(SoundEvents.SPYGLASS_STOP_USING, SoundSource.PLAYERS, 0.9F, 1.0F);
            return true;
        }

        ServerPlayer target = stalker.server.getPlayerList().getPlayer(comp.targetId);
        if (target == null || target.level() != stalker.level() || !GameFunctions.isPlayerAliveAndSurvival(target)) {
            comp.clearCamera();
            stalker.displayClientMessage(
                Component.translatable("message.brinswathe.stalker.lost").withStyle(ChatFormatting.GRAY),
                true
            );
            return false;
        }

        comp.watching = true;
        comp.targetName = target.getGameProfile().getName();
        comp.sync();
        stalker.playNotifySound(SoundEvents.SPYGLASS_USE, SoundSource.PLAYERS, 1.0F, 1.0F);

        StalkerComponent targetComp = KEY.get(target);
        if (targetComp != null) {
            targetComp.refreshBeingMonitored();
        }
        target.playNotifySound(SoundEvents.NOTE_BLOCK_HAT.value(), SoundSource.PLAYERS, 0.7F, 1.6F);
        target.displayClientMessage(
            Component.translatable("tip.brinswathe.stalker.being_watched").withStyle(ChatFormatting.RED),
            true
        );
        return true;
    }

    public void attachCamera(ServerPlayer victim) {
        this.targetId = victim.getUUID();
        this.targetName = victim.getGameProfile().getName();
        this.monitorRemainingTicks = Math.max(20, Tunable.STALKER_MONITOR_DURATION_SECONDS.ticks());
        this.watching = false;
        this.sync();
        if (this.player instanceof ServerPlayer stalker) {
            stalker.playNotifySound(SoundEvents.EXPERIENCE_ORB_PICKUP, SoundSource.PLAYERS, 0.8F, 1.3F);
            stalker.displayClientMessage(
                Component.translatable("message.brinswathe.stalker.mine_triggered")
                    .withColor(ModRoles.STALKER.color()),
                true
            );
        }
    }

    private void refreshBeingMonitored() {
        boolean wasMonitored = this.beingMonitoredTicks > 0;
        this.beingMonitoredTicks = 6;
        if (!wasMonitored) this.sync();
    }

    @Override
    public void serverTick() {
        if (CowboyDuel.isActive()) return;
        if (!(this.player instanceof ServerPlayer serverPlayer)) return;
        GameWorldComponent gameWorld = GameWorldComponent.KEY.get(serverPlayer.level());
        if (gameWorld == null || gameWorld.getGameStatus() != GameWorldComponent.GameStatus.ACTIVE) {
            this.reset();
            return;
        }

        if (this.beingMonitoredTicks > 0) {
            this.beingMonitoredTicks--;
            if (this.beingMonitoredTicks == 0) this.sync();
        }

        if (GameFunctions.isPlayerAliveAndSurvival(serverPlayer)
            && !MorticianComponent.isDisguisedPlayer(serverPlayer)) {
            this.checkSteppedOnCameraMine(serverPlayer, gameWorld);
        }

        if ((!gameWorld.isRole(serverPlayer, ModRoles.STALKER) && !gameWorld.isRole(serverPlayer, ModRoles.COPYCAT))
            || !GameFunctions.isPlayerAliveAndSurvival(serverPlayer)) {
            if (this.targetId != null || this.watching || this.monitorRemainingTicks > 0) {
                this.clearCamera();
            }
            return;
        }

        if (this.targetId == null || this.monitorRemainingTicks <= 0) return;

        ServerPlayer target = serverPlayer.server.getPlayerList().getPlayer(this.targetId);
        if (target == null || target.level() != serverPlayer.level() || !GameFunctions.isPlayerAliveAndSurvival(target)) {
            boolean wasWatching = this.watching;
            this.clearCamera();
            if (wasWatching) {
                serverPlayer.playNotifySound(SoundEvents.SOUL_ESCAPE.value(), SoundSource.PLAYERS, 0.7F, 0.8F);
            }
            serverPlayer.displayClientMessage(
                Component.translatable("message.brinswathe.stalker.lost").withStyle(ChatFormatting.GRAY),
                true
            );
            return;
        }

        if (!this.watching) return;

        target.serverLevel().getChunkSource().addRegionTicket(
            TicketType.POST_TELEPORT,
            target.chunkPosition(),
            2,
            target.getId()
        );
        StalkerComponent targetComp = KEY.get(target);
        if (targetComp != null) {
            targetComp.refreshBeingMonitored();
        }
        this.monitorRemainingTicks--;
        if (this.monitorRemainingTicks <= 0) {
            this.clearCamera();
            serverPlayer.playNotifySound(SoundEvents.SPYGLASS_STOP_USING, SoundSource.PLAYERS, 0.9F, 0.9F);
            serverPlayer.displayClientMessage(
                Component.translatable("message.brinswathe.stalker.monitor_ended").withStyle(ChatFormatting.GRAY),
                true
            );
        } else if (this.monitorRemainingTicks % 20 == 0) {
            this.sync();
        }
    }

    private void checkSteppedOnCameraMine(ServerPlayer victim, GameWorldComponent gameWorld) {
        List<EvokerFangs> mines = victim.level().getEntitiesOfClass(
            EvokerFangs.class,
            victim.getBoundingBox().inflate(MINE_TRIGGER_REACH),
            candidate -> ((StalkerCameraMine) candidate).brin$isStalkerMine()
                && candidate.getOwner() != victim
        );
        if (mines.isEmpty()) return;
        EvokerFangs mine = mines.getFirst();
        Player owner = mine.getOwner() instanceof Player p ? p : null;
        mine.discard();
        if (!(owner instanceof ServerPlayer stalker) || !GameFunctions.isPlayerAliveAndSurvival(stalker)) return;
        if (!gameWorld.isRole(stalker, ModRoles.STALKER) && !gameWorld.isRole(stalker, ModRoles.COPYCAT)) return;
        StalkerComponent ownerComp = KEY.get(stalker);
        if (ownerComp != null) {
            ownerComp.attachCamera(victim);
        }
    }

    @Override
    public void clientTick() {
        if (CowboyDuel.isActive()) return;
        if (this.watching && this.monitorRemainingTicks > 0) {
            this.monitorRemainingTicks--;
        }
        if (this.beingMonitoredTicks > 0) {
            this.beingMonitoredTicks--;
        }
    }

    public void clearCamera() {
        this.targetId = null;
        this.targetName = "";
        this.monitorRemainingTicks = 0;
        this.watching = false;
        this.sync();
    }

    public void reset() {
        boolean changed = this.targetId != null
            || this.monitorRemainingTicks > 0
            || this.watching
            || this.beingMonitoredTicks > 0
            || this.copiedMineGranted;
        this.targetId = null;
        this.targetName = "";
        this.monitorRemainingTicks = 0;
        this.watching = false;
        this.beingMonitoredTicks = 0;
        this.copiedMineGranted = false;
        if (changed) this.sync();
    }

    public void sync() {
        KEY.sync(this.player);
    }

    @Override
    public void readFromNbt(@NotNull CompoundTag tag, HolderLookup.Provider registryAccess) {
        this.targetId = tag.hasUUID("targetId") ? tag.getUUID("targetId") : null;
        this.targetName = tag.getString("targetName");
        this.monitorRemainingTicks = tag.getInt("monitorRemainingTicks");
        this.watching = tag.getBoolean("watching");
        this.beingMonitoredTicks = tag.getInt("beingMonitoredTicks");
        this.copiedMineGranted = tag.getBoolean("copiedMineGranted");
    }

    @Override
    public void writeToNbt(@NotNull CompoundTag tag, HolderLookup.Provider registryAccess) {
        if (this.targetId != null) tag.putUUID("targetId", this.targetId);
        tag.putString("targetName", this.targetName == null ? "" : this.targetName);
        tag.putInt("monitorRemainingTicks", this.monitorRemainingTicks);
        tag.putBoolean("watching", this.watching);
        tag.putInt("beingMonitoredTicks", this.beingMonitoredTicks);
        tag.putBoolean("copiedMineGranted", this.copiedMineGranted);
    }
}
