package cn.erindax.brinswathe.entity;

import cn.erindax.brinswathe.config.Tunable;
import cn.erindax.brinswathe.registry.ModEntities;
import cn.erindax.brinswathe.registry.ModRoles;
import cn.erindax.brinswathe.role.CowboyDuel;
import cn.erindax.brinswathe.role.TourGuide;
import dev.doctor4t.wathe.cca.GameWorldComponent;
import java.util.UUID;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

public class MiniSpeakerEntity extends Entity {
    @Nullable
    private UUID ownerId;
    private int hits;
    private int nextSoundTicks = 20;

    public MiniSpeakerEntity(EntityType<? extends MiniSpeakerEntity> type, Level level) {
        super(type, level);
    }

    public MiniSpeakerEntity(ServerPlayer owner, Vec3 position) {
        this(ModEntities.MINI_SPEAKER, owner.level());
        this.ownerId = owner.getUUID();
        this.moveTo(position.x, position.y, position.z, owner.getYRot() + 180.0F, 0.0F);
    }

    @Override
    public void tick() {
        super.tick();
        if (!(this.level() instanceof ServerLevel level)) return;
        if (!GameWorldComponent.KEY.get(level).isRunning()) {
            this.discard();
            return;
        }
        if (CowboyDuel.isActive()) return;
        if (--this.nextSoundTicks <= 0) {
            this.nextSoundTicks = TourGuide.nextSpeakerSoundTicks(this.random);
            TourGuide.playSpeakerSound(level, this.position(), this.ownerId);
        }
        TourGuide.drainAround(level, this.position());
    }

    public InteractionResult hit(Player player) {
        if (!(this.level() instanceof ServerLevel level) || player.getUUID().equals(this.ownerId)) {
            return InteractionResult.FAIL;
        }
        int required = Math.max(1, Tunable.TOUR_GUIDE_SPEAKER_HITS.intValue());
        this.hits++;
        if (this.hits < required) {
            level.playSound(null, this.getX(), this.getY(), this.getZ(), SoundEvents.WOOD_HIT, SoundSource.PLAYERS, 1.0F, 1.2F);
            player.displayClientMessage(
                Component.translatable("message.brinswathe.tour_guide.speaker_hit", required - this.hits)
                    .withColor(ModRoles.TOUR_GUIDE.color()),
                true
            );
            return InteractionResult.SUCCESS;
        }
        level.playSound(null, this.getX(), this.getY(), this.getZ(), SoundEvents.WOOD_BREAK, SoundSource.PLAYERS, 1.0F, 1.0F);
        level.sendParticles(
            new BlockParticleOption(ParticleTypes.BLOCK, Blocks.NOTE_BLOCK.defaultBlockState()),
            this.getX(),
            this.getY() + 0.25D,
            this.getZ(),
            20,
            0.15D,
            0.15D,
            0.15D,
            0.1D
        );
        player.displayClientMessage(
            Component.translatable("message.brinswathe.tour_guide.speaker_broken").withColor(ModRoles.TOUR_GUIDE.color()),
            true
        );
        this.discard();
        return InteractionResult.SUCCESS;
    }

    @Override
    public boolean isPickable() {
        return true;
    }

    @Override
    public boolean canBeHitByProjectile() {
        return false;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
    }

    @Override
    protected void readAdditionalSaveData(@NotNull CompoundTag tag) {
        this.ownerId = tag.hasUUID("Owner") ? tag.getUUID("Owner") : null;
        this.hits = tag.getInt("Hits");
    }

    @Override
    protected void addAdditionalSaveData(@NotNull CompoundTag tag) {
        if (this.ownerId != null) tag.putUUID("Owner", this.ownerId);
        tag.putInt("Hits", this.hits);
    }
}
