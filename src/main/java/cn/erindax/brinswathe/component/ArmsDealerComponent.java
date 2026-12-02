package cn.erindax.brinswathe.component;

import cn.erindax.brinswathe.role.ArmsDealer;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import org.jetbrains.annotations.NotNull;
import org.ladysnake.cca.api.v3.component.ComponentKey;
import org.ladysnake.cca.api.v3.component.ComponentRegistry;
import org.ladysnake.cca.api.v3.component.sync.AutoSyncedComponent;
import org.ladysnake.cca.api.v3.component.tick.ClientTickingComponent;
import org.ladysnake.cca.api.v3.component.tick.ServerTickingComponent;

public class ArmsDealerComponent implements AutoSyncedComponent, ServerTickingComponent, ClientTickingComponent {
    public static final ComponentKey<ArmsDealerComponent> KEY = ComponentRegistry.getOrCreate(
        ResourceLocation.fromNamespaceAndPath("brinswathe", "arms_dealer"),
        ArmsDealerComponent.class
    );

    private final Player player;
    private int tradeTicks;

    public ArmsDealerComponent(Player player) {
        this.player = player;
    }

    public int tradeTicks() {
        return this.tradeTicks;
    }

    public boolean isTrading() {
        return this.tradeTicks > 0;
    }

    public void startTrade(int ticks) {
        this.tradeTicks = Math.max(1, ticks);
        this.sync();
    }

    public void endTrade() {
        if (this.tradeTicks <= 0) return;
        this.tradeTicks = 0;
        this.sync();
        if (this.player instanceof ServerPlayer serverPlayer) ArmsDealer.closeTrade(serverPlayer);
    }

    @Override
    public void serverTick() {
        if (this.tradeTicks <= 0 || !(this.player instanceof ServerPlayer serverPlayer)) return;
        if (--this.tradeTicks <= 0 || !ArmsDealer.canTrade(serverPlayer)) {
            this.tradeTicks = 1;
            this.endTrade();
            return;
        }
        if (this.tradeTicks % 20 == 0) ArmsDealer.broadcastTrade(serverPlayer);
    }

    @Override
    public void clientTick() {
        if (this.tradeTicks > 0) this.tradeTicks--;
    }

    public void reset() {
        this.endTrade();
        this.tradeTicks = 0;
        this.sync();
    }

    public void sync() {
        KEY.sync(this.player);
    }

    @Override
    public void readFromNbt(@NotNull CompoundTag tag, HolderLookup.Provider registryAccess) {
        this.tradeTicks = tag.getInt("tradeTicks");
    }

    @Override
    public void writeToNbt(@NotNull CompoundTag tag, HolderLookup.Provider registryAccess) {
        tag.putInt("tradeTicks", this.tradeTicks);
    }
}
