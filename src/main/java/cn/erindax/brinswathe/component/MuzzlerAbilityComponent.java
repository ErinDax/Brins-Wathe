package cn.erindax.brinswathe.component;

import cn.erindax.brinswathe.registry.ModRoles;
import cn.erindax.brinswathe.role.CowboyDuel;
import dev.doctor4t.wathe.cca.GameWorldComponent;
import dev.doctor4t.wathe.game.GameFunctions;
import java.util.Iterator;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import org.aussiebox.starexpress.StarryExpressRoles;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.ladysnake.cca.api.v3.component.ComponentKey;
import org.ladysnake.cca.api.v3.component.ComponentRegistry;
import org.ladysnake.cca.api.v3.component.sync.AutoSyncedComponent;
import org.ladysnake.cca.api.v3.component.tick.ClientTickingComponent;
import org.ladysnake.cca.api.v3.component.tick.ServerTickingComponent;

public class MuzzlerAbilityComponent implements AutoSyncedComponent, ServerTickingComponent, ClientTickingComponent {
    public static final ComponentKey<MuzzlerAbilityComponent> KEY = ComponentRegistry.getOrCreate(
        ResourceLocation.fromNamespaceAndPath("brinswathe", "muzzler_ability"),
        MuzzlerAbilityComponent.class
    );

    private final Level level;
    private final Map<UUID, Integer> activeTicks = new ConcurrentHashMap<>();

    public MuzzlerAbilityComponent(Level level) {
        this.level = level;
    }

    public static boolean isAnyActive(@Nullable Level level) {
        if (level == null) return false;
        MuzzlerAbilityComponent component = KEY.get(level);
        return component != null && component.isActive();
    }

    public static boolean isDeafened(@Nullable Player listener) {
        if (listener == null || GameFunctions.isPlayerSpectatingOrCreative(listener)) return false;
        Level level = listener.level();
        GameWorldComponent game = GameWorldComponent.KEY.get(level);
        if (game != null && game.isRole(listener, StarryExpressRoles.MUZZLER)) {
            return false;
        }
        MuzzlerAbilityComponent component = KEY.get(level);
        return component != null && component.isActive() && component.ticksOf(listener.getUUID()) <= 0;
    }

    public boolean isActive() {
        return !this.activeTicks.isEmpty();
    }

    public int ticksOf(@Nullable Player player) {
        return player == null ? 0 : this.ticksOf(player.getUUID());
    }

    public int ticksOf(@Nullable UUID playerId) {
        if (playerId == null) return 0;
        return this.activeTicks.getOrDefault(playerId, 0);
    }

    public void activate(UUID playerId, int ticks) {
        if (ticks <= 0) {
            if (this.activeTicks.remove(playerId) != null) this.sync();
            return;
        }
        this.activeTicks.put(playerId, ticks);
        this.sync();
    }

    public void clearPlayer(UUID playerId) {
        if (this.activeTicks.remove(playerId) != null) {
            this.sync();
        }
    }

    public void reset() {
        if (this.activeTicks.isEmpty()) return;
        this.activeTicks.clear();
        this.sync();
    }

    public void sync() {
        KEY.sync(this.level);
    }

    @Override
    public void serverTick() {
        if (this.activeTicks.isEmpty()) return;
        GameWorldComponent game = GameWorldComponent.KEY.get(this.level);
        if (CowboyDuel.isActive() || game.getGameStatus() != GameWorldComponent.GameStatus.ACTIVE) {
            this.reset();
            return;
        }
        boolean changed = false;
        Iterator<Map.Entry<UUID, Integer>> it = this.activeTicks.entrySet().iterator();
        while (it.hasNext()) {
            Map.Entry<UUID, Integer> entry = it.next();
            Player muzzler = this.level.getPlayerByUUID(entry.getKey());
            if (muzzler == null
                || !GameFunctions.isPlayerAliveAndSurvival(muzzler)
                || (!game.isRole(muzzler, StarryExpressRoles.MUZZLER)
                    && !game.isRole(muzzler, ModRoles.COPYCAT))) {
                it.remove();
                changed = true;
                continue;
            }
            int next = entry.getValue() - 1;
            if (next <= 0) {
                it.remove();
                changed = true;
            } else {
                entry.setValue(next);
            }
        }
        if (changed) this.sync();
    }

    @Override
    public void clientTick() {
        if (this.activeTicks.isEmpty()) return;
        for (Map.Entry<UUID, Integer> entry : this.activeTicks.entrySet()) {
            int current = entry.getValue();
            if (current > 1) {
                entry.setValue(current - 1);
            }
        }
    }

    @Override
    public void readFromNbt(@NotNull CompoundTag tag, HolderLookup.Provider registryAccess) {
        this.activeTicks.clear();
        ListTag list = tag.getList("active", Tag.TAG_COMPOUND);
        for (int i = 0; i < list.size(); i++) {
            CompoundTag item = list.getCompound(i);
            if (!item.hasUUID("id")) continue;
            int ticks = item.getInt("ticks");
            if (ticks > 0) this.activeTicks.put(item.getUUID("id"), ticks);
        }
    }

    @Override
    public void writeToNbt(@NotNull CompoundTag tag, HolderLookup.Provider registryAccess) {
        ListTag list = new ListTag();
        for (Map.Entry<UUID, Integer> entry : this.activeTicks.entrySet()) {
            CompoundTag item = new CompoundTag();
            item.putUUID("id", entry.getKey());
            item.putInt("ticks", entry.getValue());
            list.add(item);
        }
        tag.put("active", list);
    }
}
