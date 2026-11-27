package cn.erindax.brinswathe.component;

import cn.erindax.brinswathe.ModSounds;
import cn.erindax.brinswathe.role.CowboyDuel;
import cn.erindax.brinswathe.role.Laoda;
import dev.doctor4t.wathe.cca.GameWorldComponent;
import dev.doctor4t.wathe.game.GameFunctions;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.player.Player;
import org.jetbrains.annotations.NotNull;
import org.ladysnake.cca.api.v3.component.ComponentKey;
import org.ladysnake.cca.api.v3.component.ComponentRegistry;
import org.ladysnake.cca.api.v3.component.sync.AutoSyncedComponent;
import org.ladysnake.cca.api.v3.component.tick.ClientTickingComponent;
import org.ladysnake.cca.api.v3.component.tick.ServerTickingComponent;

public class LaodaComponent implements AutoSyncedComponent, ServerTickingComponent, ClientTickingComponent {
    public static final ComponentKey<LaodaComponent> KEY = ComponentRegistry.getOrCreate(
        ResourceLocation.fromNamespaceAndPath("brinswathe", "laoda"),
        LaodaComponent.class
    );

    private final Player player;
    private int propellerTicks;
    private boolean awaitingLanding;

    public LaodaComponent(Player player) {
        this.player = player;
    }

    public int propellerTicks() {
        return this.propellerTicks;
    }

    public static boolean hasPropeller(Player player) {
        if (!GameFunctions.isPlayerAliveAndSurvival(player)) return false;
        LaodaComponent comp = KEY.get(player);
        return comp != null && comp.propellerTicks > 0;
    }

    public void startFlight(ServerPlayer serverPlayer, int ticks) {
        this.propellerTicks = Math.max(1, ticks);
        this.awaitingLanding = false;
        serverPlayer.addEffect(new MobEffectInstance(MobEffects.LEVITATION, this.propellerTicks, 1, false, false, true));
        serverPlayer.resetFallDistance();
        this.sync();
    }

    @Override
    public void serverTick() {
        if (CowboyDuel.isActive()) return;
        if (this.propellerTicks <= 0 && !this.awaitingLanding) return;
        if (!(this.player instanceof ServerPlayer serverPlayer)) return;
        GameWorldComponent game = GameWorldComponent.KEY.get(serverPlayer.level());
        if (game == null || !game.isRunning() || !GameFunctions.isPlayerAliveAndSurvival(serverPlayer)) {
            this.reset();
            return;
        }
        serverPlayer.resetFallDistance();
        if (this.propellerTicks > 0) {
            this.propellerTicks--;
            if (this.propellerTicks <= 0) {
                serverPlayer.removeEffect(MobEffects.LEVITATION);
                if (serverPlayer.onGround()) {
                    Laoda.playAttenuatedSound(serverPlayer.serverLevel(), serverPlayer.position(), ModSounds.LAODA_OUT);
                } else {
                    this.awaitingLanding = true;
                }
                this.sync();
            }
            return;
        }
        if (this.awaitingLanding && serverPlayer.onGround()) {
            this.awaitingLanding = false;
            Laoda.playAttenuatedSound(serverPlayer.serverLevel(), serverPlayer.position(), ModSounds.LAODA_OUT);
        }
    }

    @Override
    public void clientTick() {
        if (CowboyDuel.isActive()) return;
        if (this.propellerTicks > 0) this.propellerTicks--;
    }

    public void reset() {
        if (this.propellerTicks <= 0 && !this.awaitingLanding) return;
        this.propellerTicks = 0;
        this.awaitingLanding = false;
        this.player.removeEffect(MobEffects.LEVITATION);
        this.sync();
    }

    public void sync() {
        KEY.sync(this.player);
    }

    @Override
    public void readFromNbt(@NotNull CompoundTag tag, HolderLookup.Provider registryAccess) {
        this.propellerTicks = tag.getInt("propellerTicks");
    }

    @Override
    public void writeToNbt(@NotNull CompoundTag tag, HolderLookup.Provider registryAccess) {
        tag.putInt("propellerTicks", this.propellerTicks);
    }
}
