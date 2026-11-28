package cn.erindax.brinswathe.component;

import cn.erindax.brinswathe.registry.ModRoles;
import cn.erindax.brinswathe.config.ModConfig;
import cn.erindax.brinswathe.config.Tunable;
import cn.erindax.brinswathe.entity.ArchivistSealedCorpse;
import cn.erindax.brinswathe.entity.MorticianDisguiseBody;
import cn.erindax.brinswathe.role.CowboyDuel;
import dev.doctor4t.wathe.cca.GameWorldComponent;
import dev.doctor4t.wathe.entity.PlayerBodyEntity;
import dev.doctor4t.wathe.game.GameFunctions;
import dev.doctor4t.wathe.index.WatheEntities;
import java.util.UUID;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.BsXinQin.kinswathe.component.AbilityPlayerComponent;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.ladysnake.cca.api.v3.component.ComponentKey;
import org.ladysnake.cca.api.v3.component.ComponentRegistry;
import org.ladysnake.cca.api.v3.component.sync.AutoSyncedComponent;
import org.ladysnake.cca.api.v3.component.tick.ClientTickingComponent;
import org.ladysnake.cca.api.v3.component.tick.ServerTickingComponent;

public class MorticianComponent implements AutoSyncedComponent, ServerTickingComponent, ClientTickingComponent {
    public static final ComponentKey<MorticianComponent> KEY = ComponentRegistry.getOrCreate(
        ResourceLocation.fromNamespaceAndPath("brinswathe", "mortician"),
        MorticianComponent.class
    );

    private static final double MOVE_TOLERANCE_SQR = 0.01D;

    private enum DisguiseEnd {
        MOVED,
        BODY_LOST,
        FORCED_EXPIRED,
        OWNER_LOST,
        RESET
    }

    private final Player player;
    private boolean disguised;
    @Nullable
    public UUID disguiseBodyId;
    @Nullable
    private Vec3 disguiseAnchor;
    private float disguiseYaw;
    private int forcedEndTicks;
    private int ambushTicks;
    private boolean ambushKnifeRefund;
    private int corpseShotCount;

    public MorticianComponent(Player player) {
        this.player = player;
    }

    public boolean isDisguised() {
        return this.disguised;
    }

    public int forcedEndTicks() {
        return this.forcedEndTicks;
    }

    public boolean markAmbushKnifeKill() {
        if (this.ambushTicks <= 0) return false;
        this.ambushTicks = 0;
        this.ambushKnifeRefund = true;
        return true;
    }

    public boolean consumeAmbushKnifeRefund() {
        if (!this.ambushKnifeRefund) return false;
        this.ambushKnifeRefund = false;
        return true;
    }

    @Override
    public void serverTick() {
        if (CowboyDuel.isActive()) return;
        if (!(this.player instanceof ServerPlayer serverPlayer)) return;
        if (this.ambushTicks > 0) {
            this.ambushTicks--;
            if (this.ambushTicks == 0) this.ambushKnifeRefund = false;
        }
        if (!this.disguised) return;
        if (!GameFunctions.isPlayerAliveAndSurvival(serverPlayer)) {
            this.endDisguise(serverPlayer, DisguiseEnd.OWNER_LOST);
            return;
        }
        if (this.forcedEndTicks > 0) {
            this.forcedEndTicks--;
            if (this.forcedEndTicks <= 0) {
                this.endDisguise(serverPlayer, DisguiseEnd.FORCED_EXPIRED);
                return;
            }
        }
        PlayerBodyEntity body = this.disguiseBody(serverPlayer);
        if (this.disguiseBodyId != null && body == null) {
            if (this.forcedEndTicks <= 0) {
                this.endDisguise(serverPlayer, DisguiseEnd.BODY_LOST);
                return;
            }
            this.disguiseBodyId = null;
        }
        if (this.disguiseAnchor == null) {
            this.disguiseAnchor = serverPlayer.position();
        } else if (serverPlayer.position().distanceToSqr(this.disguiseAnchor) > MOVE_TOLERANCE_SQR) {
            if (!serverPlayer.isShiftKeyDown()) {
                this.endDisguise(serverPlayer, DisguiseEnd.MOVED);
                return;
            }
            this.disguiseAnchor = serverPlayer.position();
        }
        if (body != null) {
            this.pinBody(serverPlayer, body);
        }
    }

    @Override
    public void clientTick() {
        if (this.forcedEndTicks > 0) this.forcedEndTicks--;
    }

    public boolean startDisguise(ServerPlayer serverPlayer, UUID skinId) {
        if (this.disguised) return false;

        PlayerBodyEntity body = new PlayerBodyEntity(WatheEntities.PLAYER_BODY, serverPlayer.level());
        MorticianDisguiseBody disguise = (MorticianDisguiseBody) body;
        disguise.brin$setMorticianDisguise(true);
        disguise.brin$setMortician(serverPlayer.getUUID());
        body.setPlayerUuid(skinId);
        body.setSilent(true);
        body.setInvulnerable(true);
        body.setNoGravity(true);
        body.noPhysics = true;
        float initialYaw = serverPlayer.getYRot();
        body.setPos(serverPlayer.getX(), serverPlayer.getY(), serverPlayer.getZ());
        body.setYRot(initialYaw);
        body.setYBodyRot(initialYaw);
        body.setYHeadRot(initialYaw);
        body.setXRot(0.0F);
        body.setDeltaMovement(Vec3.ZERO);
        if (!serverPlayer.level().addFreshEntity(body)) return false;
        this.disguised = true;
        this.disguiseBodyId = body.getUUID();
        this.disguiseAnchor = serverPlayer.position();
        this.disguiseYaw = initialYaw;
        this.forcedEndTicks = 0;
        serverPlayer.setDeltaMovement(Vec3.ZERO);
        serverPlayer.swinging = false;
        this.sync();
        serverPlayer.playNotifySound(SoundEvents.WOOL_FALL, SoundSource.PLAYERS, 0.8F, 0.7F);
        return true;
    }

    public void markTeammateOperated(boolean bodyRemoved) {
        if (!this.disguised) return;
        if (bodyRemoved) this.disguiseBodyId = null;
        if (this.forcedEndTicks <= 0) {
            this.forcedEndTicks = Math.max(1, Tunable.MORTICIAN_OPERATED_FORCED_END_SECONDS.ticks());
        }
        this.sync();
    }

    private void endDisguise(ServerPlayer serverPlayer, DisguiseEnd reason) {
        PlayerBodyEntity body = this.disguiseBody(serverPlayer);
        if (body != null) body.discard();
        this.disguised = false;
        this.disguiseBodyId = null;
        this.disguiseAnchor = null;
        this.disguiseYaw = 0.0F;
        this.forcedEndTicks = 0;

        if (reason != DisguiseEnd.RESET && GameFunctions.isPlayerAliveAndSurvival(serverPlayer)) {
            AbilityPlayerComponent ability = AbilityPlayerComponent.KEY.get(serverPlayer);
            if (ability != null) {
                ability.setAbilityCooldown(ModConfig.skillCooldownSeconds("mortician"));
            }
            if (reason != DisguiseEnd.OWNER_LOST) {
                this.ambushTicks = Math.max(0, ModConfig.skillDurationSeconds("mortician")) * 20;
                this.ambushKnifeRefund = false;
            }
            serverPlayer.playNotifySound(SoundEvents.WOOL_BREAK, SoundSource.PLAYERS, 0.8F, 1.2F);
        }
        this.sync();
    }

    private void pinBody(ServerPlayer serverPlayer, PlayerBodyEntity body) {
        if (this.disguiseAnchor == null) return;
        body.moveTo(this.disguiseAnchor.x, this.disguiseAnchor.y, this.disguiseAnchor.z, this.disguiseYaw, 0.0F);
        body.setYBodyRot(this.disguiseYaw);
        body.setYHeadRot(this.disguiseYaw);
        body.setDeltaMovement(Vec3.ZERO);
    }

    @Nullable
    public PlayerBodyEntity disguiseBody(ServerPlayer serverPlayer) {
        if (this.disguiseBodyId == null) return null;
        if (serverPlayer.serverLevel().getEntity(this.disguiseBodyId) instanceof PlayerBodyEntity body) {
            return body;
        }
        for (ServerLevel level : serverPlayer.server.getAllLevels()) {
            Entity entity = level.getEntity(this.disguiseBodyId);
            if (entity instanceof PlayerBodyEntity body) return body;
        }
        return null;
    }

    public static boolean isDisguiseBody(PlayerBodyEntity body) {
        return ((MorticianDisguiseBody) body).brin$isMorticianDisguise();
    }

    public static boolean isDisguisedPlayer(@Nullable Entity entity) {
        if (!(entity instanceof Player player)) return false;
        MorticianComponent comp = KEY.get(player);
        return comp != null && comp.isDisguised();
    }

    @Nullable
    public static PlayerBodyEntity resolveTargetBody(@Nullable Entity entity) {
        if (entity instanceof PlayerBodyEntity body) return body;
        if (entity instanceof ServerPlayer serverPlayer) {
            MorticianComponent comp = KEY.get(serverPlayer);
            if (comp != null && comp.isDisguised()) return comp.disguiseBody(serverPlayer);
        }
        return null;
    }

    @Nullable
    public static Player resolveDisguiseOwner(PlayerBodyEntity body) {
        if (!isDisguiseBody(body)) return null;
        UUID ownerId = ((MorticianDisguiseBody) body).brin$getMortician();
        if (ownerId == null) return null;
        Player owner = body.level().getPlayerByUUID(ownerId);
        if (owner == null || !GameFunctions.isPlayerAliveAndSurvival(owner)) return null;
        MorticianComponent comp = KEY.get(owner);
        return comp != null && comp.isDisguised() ? owner : null;
    }

    public static void onTeammateOperated(PlayerBodyEntity body, boolean bodyRemoved) {
        if (!isDisguiseBody(body)) return;
        UUID ownerId = ((MorticianDisguiseBody) body).brin$getMortician();
        if (ownerId == null) return;
        Player owner = body.level().getPlayerByUUID(ownerId);
        if (owner == null) return;
        MorticianComponent comp = KEY.get(owner);
        if (comp != null) comp.markTeammateOperated(bodyRemoved);
    }

    public static boolean isRealCorpse(PlayerBodyEntity body) {
        return !body.isRemoved()
            && !body.isInvisible()
            && !PuppeteerControlComponent.isPuppetModel(body)
            && !IllusionistComponent.isIllusionModel(body)
            && !isDisguiseBody(body)
            && !((ArchivistSealedCorpse) body).brin$isBodymakerForged();
    }

    public static boolean hasLivingMortician(@Nullable Level level) {
        if (level == null) return false;
        GameWorldComponent game = GameWorldComponent.KEY.get(level);
        if (!game.isRunning()) return false;
        for (UUID id : game.getAllWithRole(ModRoles.MORTICIAN)) {
            Player mortician = level.getPlayerByUUID(id);
            if (mortician != null && GameFunctions.isPlayerAliveAndSurvival(mortician)) return true;
        }
        return false;
    }

    public static void recordCorpseShot(ServerPlayer shooter) {
        GameWorldComponent game = GameWorldComponent.KEY.get(shooter.level());
        if (!game.isInnocent(shooter) || !hasLivingMortician(shooter.level())) return;
        MorticianComponent comp = KEY.get(shooter);
        if (comp != null) comp.corpseShotCount++;
    }

    public static int extraGunCooldownTicks(ServerPlayer shooter) {
        MorticianComponent comp = KEY.get(shooter);
        if (comp == null || comp.corpseShotCount <= 0) return 0;
        return comp.corpseShotCount * Tunable.MORTICIAN_CORPSE_SHOT_COOLDOWN_SECONDS.ticks();
    }

    public void reset() {
        this.ambushTicks = 0;
        this.ambushKnifeRefund = false;
        this.corpseShotCount = 0;
        if (this.player instanceof ServerPlayer serverPlayer && this.disguised) {
            this.endDisguise(serverPlayer, DisguiseEnd.RESET);
            return;
        }
        this.disguised = false;
        this.disguiseBodyId = null;
        this.disguiseAnchor = null;
        this.disguiseYaw = 0.0F;
        this.forcedEndTicks = 0;
        this.sync();
    }

    public void sync() {
        KEY.sync(this.player);
    }

    @Override
    public void readFromNbt(@NotNull CompoundTag tag, HolderLookup.Provider registryAccess) {
        this.disguised = tag.contains("disguised") ? tag.getBoolean("disguised") : tag.hasUUID("disguiseBodyId");
        this.disguiseBodyId = tag.hasUUID("disguiseBodyId") ? tag.getUUID("disguiseBodyId") : null;
        this.forcedEndTicks = tag.getInt("forcedEndTicks");
        this.ambushTicks = tag.getInt("ambushTicks");
        this.corpseShotCount = tag.getInt("corpseShotCount");
        this.disguiseYaw = tag.getFloat("disguiseYaw");
        this.disguiseAnchor = tag.contains("disguiseAnchorX")
            ? new Vec3(
                tag.getDouble("disguiseAnchorX"),
                tag.getDouble("disguiseAnchorY"),
                tag.getDouble("disguiseAnchorZ")
            )
            : null;
    }

    @Override
    public void writeToNbt(@NotNull CompoundTag tag, HolderLookup.Provider registryAccess) {
        tag.putBoolean("disguised", this.disguised);
        if (this.disguiseBodyId != null) tag.putUUID("disguiseBodyId", this.disguiseBodyId);
        tag.putInt("forcedEndTicks", this.forcedEndTicks);
        tag.putInt("ambushTicks", this.ambushTicks);
        tag.putInt("corpseShotCount", this.corpseShotCount);
        tag.putFloat("disguiseYaw", this.disguiseYaw);
        if (this.disguiseAnchor != null) {
            tag.putDouble("disguiseAnchorX", this.disguiseAnchor.x);
            tag.putDouble("disguiseAnchorY", this.disguiseAnchor.y);
            tag.putDouble("disguiseAnchorZ", this.disguiseAnchor.z);
        }
    }
}
