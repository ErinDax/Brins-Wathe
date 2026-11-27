package cn.erindax.brinswathe.component;

import cn.erindax.brinswathe.ModRoles;
import cn.erindax.brinswathe.config.Tunable;
import cn.erindax.brinswathe.role.CowboyDuel;
import dev.doctor4t.wathe.cca.GameWorldComponent;
import dev.doctor4t.wathe.game.GameConstants;
import dev.doctor4t.wathe.game.GameFunctions;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.ladysnake.cca.api.v3.component.ComponentKey;
import org.ladysnake.cca.api.v3.component.ComponentRegistry;
import org.ladysnake.cca.api.v3.component.sync.AutoSyncedComponent;
import org.ladysnake.cca.api.v3.component.tick.ClientTickingComponent;
import org.ladysnake.cca.api.v3.component.tick.ServerTickingComponent;

public class GhostAttendantComponent implements AutoSyncedComponent, ServerTickingComponent, ClientTickingComponent {
    public static final ComponentKey<GhostAttendantComponent> KEY = ComponentRegistry.getOrCreate(
        ResourceLocation.fromNamespaceAndPath("brinswathe", "ghost_attendant"),
        GhostAttendantComponent.class
    );

    private static final float DEFAULT_FLY_SPEED = 0.05F;

    private final Player player;
    private boolean wraith;
    @Nullable
    private UUID possessedTarget;
    private int possessTicks;
    private int possessCooldownTicks;
    private int xrayTicks;
    private int xrayCooldownTicks;
    private final Set<UUID> protectedPlayers = new HashSet<>();

    public GhostAttendantComponent(Player player) {
        this.player = player;
    }

    public boolean isWraith() {
        return this.wraith;
    }

    public boolean isPossessing() {
        return this.wraith && this.possessedTarget != null && this.possessTicks > 0;
    }

    @Nullable
    public UUID possessedTarget() {
        return this.possessedTarget;
    }

    public int possessTicks() {
        return this.possessTicks;
    }

    public int possessCooldownTicks() {
        return this.possessCooldownTicks;
    }

    public int xrayTicks() {
        return this.xrayTicks;
    }

    public int xrayCooldownTicks() {
        return this.xrayCooldownTicks;
    }

    public boolean hasProtected(UUID playerId) {
        return this.protectedPlayers.contains(playerId);
    }

    public static boolean isWraith(@Nullable Player player) {
        if (player == null || !player.isSpectator()) return false;
        GameWorldComponent game = GameWorldComponent.KEY.get(player.level());
        if (game == null || !game.isRunning() || !game.isRole(player, ModRoles.GHOST_ATTENDANT)) return false;
        GhostAttendantComponent comp = KEY.get(player);
        return comp != null && comp.wraith;
    }

    public static boolean isVisibleWraith(@Nullable Player player) {
        if (!isWraith(player)) return false;
        GhostAttendantComponent comp = KEY.get(player);
        return comp != null && !comp.isPossessing();
    }

    public static boolean hasActiveXray(@Nullable Player player) {
        if (!isWraith(player)) return false;
        GhostAttendantComponent comp = KEY.get(player);
        return comp != null && comp.xrayTicks > 0;
    }

    public void activateWraith(ServerPlayer serverPlayer) {
        this.wraith = true;
        this.possessedTarget = null;
        this.possessTicks = 0;
        this.possessCooldownTicks = 0;
        this.xrayTicks = 0;
        this.xrayCooldownTicks = 0;
        applyFlySpeed(serverPlayer, (float) Tunable.GHOST_ATTENDANT_FLY_SPEED.doubleValue());
        this.sync();
        serverPlayer.playNotifySound(SoundEvents.SOUL_ESCAPE.value(), SoundSource.PLAYERS, 1.0F, 0.75F);
        serverPlayer.displayClientMessage(
            Component.translatable("message.brinswathe.ghost_attendant.became_wraith")
                .withColor(ModRoles.GHOST_ATTENDANT.color()),
            true
        );
    }

    public static void handleXray(ServerPlayer serverPlayer) {
        if (!isWraith(serverPlayer)) return;
        GhostAttendantComponent comp = KEY.get(serverPlayer);
        if (comp == null || comp.xrayTicks > 0 || comp.xrayCooldownTicks > 0) return;
        comp.xrayTicks = Math.max(1, Tunable.GHOST_ATTENDANT_XRAY_DURATION_SECONDS.ticks());
        comp.xrayCooldownTicks = Math.max(0, Tunable.GHOST_ATTENDANT_XRAY_COOLDOWN_SECONDS.ticks());
        comp.sync();
        serverPlayer.playNotifySound(SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 0.8F, 1.3F);
    }

    public static void handlePossessPacket(ServerPlayer wraith, @Nullable UUID targetId) {
        if (targetId == null || !isWraith(wraith)) return;
        ServerPlayer target = wraith.server.getPlayerList().getPlayer(targetId);
        if (target == null || target.level() != wraith.level()) return;
        double limit = Tunable.GHOST_ATTENDANT_POSSESS_RANGE.doubleValue() + 1.0D;
        if (wraith.distanceToSqr(target) > limit * limit) return;
        tryPossess(wraith, target);
    }

    public static void tryPossess(ServerPlayer wraith, @Nullable Entity entity) {
        if (!isWraith(wraith)) return;
        GhostAttendantComponent comp = KEY.get(wraith);
        if (comp == null || comp.isPossessing()) return;
        if (!(entity instanceof ServerPlayer host)
            || host == wraith
            || host.level() != wraith.level()
            || !GameFunctions.isPlayerAliveAndSurvival(host)
            || MorticianComponent.isDisguisedPlayer(host)) {
            return;
        }
        if (comp.possessCooldownTicks > 0) {
            wraith.displayClientMessage(
                Component.translatable(
                    "message.brinswathe.ghost_attendant.possess_cooldown",
                    (comp.possessCooldownTicks + 19) / 20
                ),
                true
            );
            return;
        }
        if (comp.hasProtected(host.getUUID())) {
            wraith.playNotifySound(SoundEvents.VILLAGER_NO, SoundSource.PLAYERS, 0.8F, 0.9F);
            wraith.displayClientMessage(
                Component.translatable("message.brinswathe.ghost_attendant.already_protected", host.getDisplayName()),
                true
            );
            return;
        }

        int durationTicks = Math.max(20, Tunable.GHOST_ATTENDANT_POSSESS_DURATION_SECONDS.ticks());
        comp.possessedTarget = host.getUUID();
        comp.possessTicks = durationTicks;
        comp.sync();
        wraith.setCamera(host);
        wraith.playNotifySound(SoundEvents.RESPAWN_ANCHOR_CHARGE, SoundSource.PLAYERS, 0.6F, 1.4F);
        wraith.displayClientMessage(
            Component.translatable(
                "message.brinswathe.ghost_attendant.possessed",
                host.getDisplayName(),
                Tunable.GHOST_ATTENDANT_POSSESS_DURATION_SECONDS.intValue()
            ).withColor(ModRoles.GHOST_ATTENDANT.color()),
            true
        );
    }

    public static boolean tryBlockFatalDamage(
        GameWorldComponent game,
        Player victim,
        ResourceLocation deathReason
    ) {
        if (victim.level().isClientSide) return false;
        if (GameConstants.DeathReasons.FELL_OUT_OF_TRAIN.equals(deathReason)) return false;
        for (Player candidate : victim.level().players()) {
            if (!(candidate instanceof ServerPlayer wraith) || !isWraith(wraith)) continue;
            GhostAttendantComponent comp = KEY.get(wraith);
            if (comp == null || !comp.isPossessing()) continue;
            if (!victim.getUUID().equals(comp.possessedTarget)) continue;
            if (comp.hasProtected(victim.getUUID())) continue;

            comp.protectedPlayers.add(victim.getUUID());
            comp.endPossession(wraith, victim, true);
            victim.level().playSound(
                null,
                victim.blockPosition(),
                SoundEvents.TOTEM_USE,
                SoundSource.PLAYERS,
                0.65F,
                1.35F
            );
            victim.displayClientMessage(
                Component.translatable("message.brinswathe.ghost_attendant.warded_victim")
                    .withColor(ModRoles.GHOST_ATTENDANT.color()),
                true
            );
            wraith.displayClientMessage(
                Component.translatable("message.brinswathe.ghost_attendant.warded_self", victim.getDisplayName())
                    .withColor(ModRoles.GHOST_ATTENDANT.color()),
                true
            );
            return true;
        }
        return false;
    }

    public void endPossession(ServerPlayer wraith, @Nullable Entity host, boolean applyCooldown) {
        UUID previousHost = this.possessedTarget;
        this.possessedTarget = null;
        this.possessTicks = 0;
        if (applyCooldown) {
            this.possessCooldownTicks = Math.max(0, Tunable.GHOST_ATTENDANT_POSSESS_COOLDOWN_SECONDS.ticks());
        }
        Entity resolvedHost = host;
        if (resolvedHost == null && previousHost != null && wraith.getServer() != null) {
            resolvedHost = wraith.getServer().getPlayerList().getPlayer(previousHost);
        }
        wraith.setCamera(wraith);
        if (resolvedHost != null && resolvedHost.level() == wraith.level()) {
            wraith.connection.teleport(
                resolvedHost.getX(),
                resolvedHost.getY(),
                resolvedHost.getZ(),
                wraith.getYRot(),
                wraith.getXRot()
            );
        }
        this.sync();
    }

    @Override
    public void serverTick() {
        if (CowboyDuel.isActive()) return;
        if (!(this.player instanceof ServerPlayer serverPlayer)) return;
        GameWorldComponent game = GameWorldComponent.KEY.get(serverPlayer.level());
        if (!this.wraith) return;
        if (game == null
            || !game.isRunning()
            || !game.isRole(serverPlayer, ModRoles.GHOST_ATTENDANT)
            || !serverPlayer.isSpectator()) {
            this.deactivateWraith(serverPlayer);
            return;
        }

        float desiredSpeed = (float) Tunable.GHOST_ATTENDANT_FLY_SPEED.doubleValue();
        if (Math.abs(serverPlayer.getAbilities().getFlyingSpeed() - desiredSpeed) > 1.0E-4F) {
            applyFlySpeed(serverPlayer, desiredSpeed);
        }

        boolean shouldSync = false;
        if (this.xrayTicks > 0) {
            this.xrayTicks--;
            if (this.xrayTicks == 0) shouldSync = true;
        }
        if (this.xrayCooldownTicks > 0) {
            this.xrayCooldownTicks--;
            if (this.xrayCooldownTicks == 0) shouldSync = true;
        }
        if (this.possessCooldownTicks > 0) {
            this.possessCooldownTicks--;
            if (this.possessCooldownTicks == 0) shouldSync = true;
        }

        if (this.possessedTarget != null) {
            ServerPlayer host = serverPlayer.server.getPlayerList().getPlayer(this.possessedTarget);
            if (host == null
                || host.level() != serverPlayer.level()
                || !GameFunctions.isPlayerAliveAndSurvival(host)
                || serverPlayer.getCamera() != host) {
                this.endPossession(serverPlayer, host, true);
                return;
            }
            this.possessTicks--;
            if (this.possessTicks <= 0) {
                this.endPossession(serverPlayer, host, true);
                serverPlayer.playNotifySound(SoundEvents.SOUL_ESCAPE.value(), SoundSource.PLAYERS, 0.7F, 1.1F);
                serverPlayer.displayClientMessage(
                    Component.translatable("message.brinswathe.ghost_attendant.possess_ended"),
                    true
                );
                return;
            }
        }
        if (shouldSync) this.sync();
    }

    @Override
    public void clientTick() {
        if (CowboyDuel.isActive()) return;
        if (!this.wraith) return;
        float desiredSpeed = (float) Tunable.GHOST_ATTENDANT_FLY_SPEED.doubleValue();
        if (Math.abs(this.player.getAbilities().getFlyingSpeed() - desiredSpeed) > 1.0E-4F) {
            this.player.getAbilities().setFlyingSpeed(desiredSpeed);
        }
        if (this.xrayTicks > 0) this.xrayTicks--;
        if (this.xrayCooldownTicks > 0) this.xrayCooldownTicks--;
        if (this.possessTicks > 0) this.possessTicks--;
        if (this.possessCooldownTicks > 0) this.possessCooldownTicks--;
    }

    private void deactivateWraith(ServerPlayer serverPlayer) {
        if (this.possessedTarget != null && serverPlayer.getCamera() != serverPlayer) {
            serverPlayer.setCamera(serverPlayer);
        }
        this.wraith = false;
        this.possessedTarget = null;
        this.possessTicks = 0;
        this.possessCooldownTicks = 0;
        this.xrayTicks = 0;
        this.xrayCooldownTicks = 0;
        this.protectedPlayers.clear();
        applyFlySpeed(serverPlayer, DEFAULT_FLY_SPEED);
        this.sync();
    }

    public void reset() {
        if (this.player instanceof ServerPlayer serverPlayer) {
            this.deactivateWraith(serverPlayer);
            return;
        }
        this.wraith = false;
        this.possessedTarget = null;
        this.possessTicks = 0;
        this.possessCooldownTicks = 0;
        this.xrayTicks = 0;
        this.xrayCooldownTicks = 0;
        this.protectedPlayers.clear();
        this.player.getAbilities().setFlyingSpeed(DEFAULT_FLY_SPEED);
        this.sync();
    }

    private static void applyFlySpeed(ServerPlayer serverPlayer, float speed) {
        serverPlayer.getAbilities().setFlyingSpeed(speed);
        serverPlayer.onUpdateAbilities();
    }

    public void sync() {
        KEY.sync(this.player);
    }

    @Override
    public void readFromNbt(@NotNull CompoundTag tag, HolderLookup.Provider registryAccess) {
        boolean wasWraith = this.wraith;
        this.wraith = tag.getBoolean("wraith");
        this.possessedTarget = tag.hasUUID("possessedTarget") ? tag.getUUID("possessedTarget") : null;
        this.possessTicks = tag.getInt("possessTicks");
        this.possessCooldownTicks = tag.getInt("possessCooldownTicks");
        this.xrayTicks = tag.getInt("xrayTicks");
        this.xrayCooldownTicks = tag.getInt("xrayCooldownTicks");
        this.protectedPlayers.clear();
        ListTag list = tag.getList("protectedPlayers", Tag.TAG_INT_ARRAY);
        for (Tag element : list) {
            this.protectedPlayers.add(NbtUtils.loadUUID(element));
        }
        if (wasWraith && !this.wraith) {
            this.player.getAbilities().setFlyingSpeed(DEFAULT_FLY_SPEED);
        }
    }

    @Override
    public void writeToNbt(@NotNull CompoundTag tag, HolderLookup.Provider registryAccess) {
        tag.putBoolean("wraith", this.wraith);
        if (this.possessedTarget != null) tag.putUUID("possessedTarget", this.possessedTarget);
        tag.putInt("possessTicks", this.possessTicks);
        tag.putInt("possessCooldownTicks", this.possessCooldownTicks);
        tag.putInt("xrayTicks", this.xrayTicks);
        tag.putInt("xrayCooldownTicks", this.xrayCooldownTicks);
        ListTag list = new ListTag();
        for (UUID id : this.protectedPlayers) {
            list.add(NbtUtils.createUUID(id));
        }
        tag.put("protectedPlayers", list);
    }
}
