package cn.erindax.brinswathe.component;

import cn.erindax.brinswathe.ModRoles;
import cn.erindax.brinswathe.config.Tunable;
import cn.erindax.brinswathe.role.CowboyDuel;
import dev.doctor4t.wathe.api.Role;
import dev.doctor4t.wathe.api.WatheRoles;
import dev.doctor4t.wathe.cca.GameWorldComponent;
import dev.doctor4t.wathe.game.GameFunctions;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.ladysnake.cca.api.v3.component.ComponentKey;
import org.ladysnake.cca.api.v3.component.ComponentRegistry;
import org.ladysnake.cca.api.v3.component.sync.AutoSyncedComponent;
import org.ladysnake.cca.api.v3.component.tick.ClientTickingComponent;
import org.ladysnake.cca.api.v3.component.tick.ServerTickingComponent;

public class CopycatComponent implements AutoSyncedComponent, ServerTickingComponent, ClientTickingComponent {
    public static final ComponentKey<CopycatComponent> KEY = ComponentRegistry.getOrCreate(
        ResourceLocation.fromNamespaceAndPath("brinswathe", "copycat"),
        CopycatComponent.class
    );

    private final Player player;
    private String copiedRoleId = "";
    private int useCount;
    private int cooldownTicks;
    private boolean awaitingFinish;
    private boolean recallMarked;
    private double recallX;
    private double recallY;
    private double recallZ;

    public CopycatComponent(Player player) {
        this.player = player;
    }

    public boolean hasCopiedSkill() {
        return this.copiedRoleId != null && !this.copiedRoleId.isEmpty();
    }

    public String copiedRoleId() {
        return this.copiedRoleId == null ? "" : this.copiedRoleId;
    }

    @Nullable
    public ResourceLocation copiedRoleLocation() {
        return this.hasCopiedSkill() ? ResourceLocation.tryParse(this.copiedRoleId) : null;
    }

    @Nullable
    public Role copiedRole() {
        ResourceLocation id = this.copiedRoleLocation();
        if (id == null) return null;
        for (Role role : WatheRoles.ROLES) {
            if (id.equals(role.identifier())) return role;
        }
        return null;
    }

    public int cooldownTicks() {
        return this.cooldownTicks;
    }

    public int useCount() {
        return this.useCount;
    }

    public boolean isAwaitingFinish() {
        return this.awaitingFinish;
    }

    public boolean isRecallMarked() {
        return this.recallMarked;
    }

    public double recallX() {
        return this.recallX;
    }

    public double recallY() {
        return this.recallY;
    }

    public double recallZ() {
        return this.recallZ;
    }

    public void learn(ResourceLocation roleId) {
        this.copiedRoleId = roleId.toString();
        this.awaitingFinish = false;
        this.recallMarked = false;
        this.sync();
    }

    public void markRecallPosition(double x, double y, double z) {
        this.recallMarked = true;
        this.recallX = x;
        this.recallY = y;
        this.recallZ = z;
        this.sync();
    }

    public void markAwaitingFinish() {
        this.awaitingFinish = true;
        this.sync();
    }

    public void finishCopiedSkill() {
        this.copiedRoleId = "";
        this.awaitingFinish = false;
        this.recallMarked = false;
        this.useCount++;
        this.cooldownTicks = Math.max(0, this.useCount * Tunable.COPYCAT_COOLDOWN_STEP_SECONDS.ticks());
        this.sync();
    }

    @Override
    public void serverTick() {
        if (CowboyDuel.isActive()) return;
        if (!(this.player instanceof ServerPlayer serverPlayer)) return;
        GameWorldComponent game = GameWorldComponent.KEY.get(serverPlayer.level());
        if (game == null
            || !game.isRunning()
            || !game.isRole(serverPlayer, ModRoles.COPYCAT)
            || !GameFunctions.isPlayerAliveAndSurvival(serverPlayer)) {
            return;
        }
        if (this.cooldownTicks > 0) {
            this.cooldownTicks--;
            if (this.cooldownTicks == 0) this.sync();
        }
        if (this.awaitingFinish && !isActiveCopiedSkillRunning(serverPlayer)) {
            PuppeteerControlComponent puppeteer = PuppeteerControlComponent.KEY.get(serverPlayer);
            if (puppeteer != null && !puppeteer.storedPuppets.isEmpty()) {
                puppeteer.reset();
            }
            this.finishCopiedSkill();
        }
    }

    private boolean isActiveCopiedSkillRunning(ServerPlayer serverPlayer) {
        ResourceLocation id = this.copiedRoleLocation();
        if (id == null) return false;
        if (ModRoles.ILLUSIONIST.identifier().equals(id)) {
            IllusionistComponent comp = IllusionistComponent.KEY.get(serverPlayer);
            return comp != null && !comp.cloneEntityIds.isEmpty();
        }
        if (ModRoles.MORTICIAN.identifier().equals(id)) {
            MorticianComponent comp = MorticianComponent.KEY.get(serverPlayer);
            return comp != null && comp.isDisguised();
        }
        if (ModRoles.PUPPETEER.identifier().equals(id)) {
            PuppeteerControlComponent comp = PuppeteerControlComponent.KEY.get(serverPlayer);
            return comp != null && comp.isControlling();
        }
        if (ModRoles.MEDIUM.identifier().equals(id)) {
            MediumComponent comp = MediumComponent.KEY.get(serverPlayer);
            return comp != null && comp.channelTicks > 0;
        }
        if (ModRoles.STALKER.identifier().equals(id)) {
            StalkerComponent comp = StalkerComponent.KEY.get(serverPlayer);
            return comp != null && comp.hasActiveCamera();
        }
        if ("starexpress".equals(id.getNamespace()) && "muzzler".equals(id.getPath())) {
            MuzzlerAbilityComponent comp = MuzzlerAbilityComponent.KEY.get(serverPlayer.level());
            return comp != null && comp.ticksOf(serverPlayer) > 0;
        }
        return false;
    }

    @Override
    public void clientTick() {
        if (CowboyDuel.isActive()) return;
        if (this.cooldownTicks > 0) this.cooldownTicks--;
    }

    public void reset() {
        this.copiedRoleId = "";
        this.useCount = 0;
        this.cooldownTicks = 0;
        this.awaitingFinish = false;
        this.recallMarked = false;
        this.sync();
    }

    public void sync() {
        KEY.sync(this.player);
    }

    @Override
    public void readFromNbt(@NotNull CompoundTag tag, HolderLookup.Provider registryAccess) {
        this.copiedRoleId = tag.getString("copiedRoleId");
        this.useCount = tag.getInt("useCount");
        this.cooldownTicks = tag.getInt("cooldownTicks");
        this.awaitingFinish = tag.getBoolean("awaitingFinish");
        this.recallMarked = tag.getBoolean("recallMarked");
        this.recallX = tag.getDouble("recallX");
        this.recallY = tag.getDouble("recallY");
        this.recallZ = tag.getDouble("recallZ");
    }

    @Override
    public void writeToNbt(@NotNull CompoundTag tag, HolderLookup.Provider registryAccess) {
        tag.putString("copiedRoleId", this.copiedRoleId == null ? "" : this.copiedRoleId);
        tag.putInt("useCount", this.useCount);
        tag.putInt("cooldownTicks", this.cooldownTicks);
        tag.putBoolean("awaitingFinish", this.awaitingFinish);
        tag.putBoolean("recallMarked", this.recallMarked);
        tag.putDouble("recallX", this.recallX);
        tag.putDouble("recallY", this.recallY);
        tag.putDouble("recallZ", this.recallZ);
    }
}
