package cn.erindax.brinswathe.entity;

import cn.erindax.brinswathe.registry.ModEntities;
import cn.erindax.brinswathe.role.CowboyDuel;
import cn.erindax.brinswathe.role.TourGuide;
import dev.doctor4t.wathe.cca.GameWorldComponent;
import dev.doctor4t.wathe.game.GameFunctions;
import java.util.UUID;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

public class TourStoneEntity extends Entity {
    @Nullable
    private UUID ownerId;

    public TourStoneEntity(EntityType<? extends TourStoneEntity> type, Level level) {
        super(type, level);
    }

    public TourStoneEntity(ServerPlayer owner) {
        this(ModEntities.TOUR_STONE, owner.level());
        this.ownerId = owner.getUUID();
        this.moveTo(owner.getX(), owner.getY(), owner.getZ(), owner.getYRot(), 0.0F);
    }

    @Nullable
    public UUID ownerId() {
        return this.ownerId;
    }

    @Override
    public void tick() {
        super.tick();
        if (!(this.level() instanceof ServerLevel level)) return;
        GameWorldComponent game = GameWorldComponent.KEY.get(level);
        if (!game.isRunning()) {
            this.discard();
            return;
        }
        if (CowboyDuel.isActive()) return;
        for (ServerPlayer player : level.players()) {
            if (player.getUUID().equals(this.ownerId) || !GameFunctions.isPlayerAliveAndSurvival(player)) continue;
            if (game.canUseKillerFeatures(player)) continue;
            if (!player.getBoundingBox().intersects(this.getBoundingBox().inflate(0.2D))) continue;
            TourGuide.startTour(level, this.position(), this.ownerId, player);
            this.discard();
            return;
        }
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
    }

    @Override
    protected void readAdditionalSaveData(@NotNull CompoundTag tag) {
        this.ownerId = tag.hasUUID("Owner") ? tag.getUUID("Owner") : null;
    }

    @Override
    protected void addAdditionalSaveData(@NotNull CompoundTag tag) {
        if (this.ownerId != null) tag.putUUID("Owner", this.ownerId);
    }
}
