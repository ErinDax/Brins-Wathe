package cn.erindax.brinswathe.mixin.role;

import cn.erindax.brinswathe.entity.BomberMine;
import cn.erindax.brinswathe.entity.StalkerCameraMine;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.entity.projectile.EvokerFangs;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(EvokerFangs.class)
public abstract class BomberMineEntityMixin implements BomberMine, StalkerCameraMine {
    @Unique
    private static final EntityDataAccessor<Boolean> BRIN_BOMBER_MINE =
        SynchedEntityData.defineId(EvokerFangs.class, EntityDataSerializers.BOOLEAN);
    @Unique
    private static final EntityDataAccessor<Boolean> BRIN_STALKER_MINE =
        SynchedEntityData.defineId(EvokerFangs.class, EntityDataSerializers.BOOLEAN);
    @Inject(method = "defineSynchedData", at = @At("TAIL"))
    private void brinDefineMineData(SynchedEntityData.Builder builder, CallbackInfo ci) {
        builder.define(BRIN_BOMBER_MINE, false);
        builder.define(BRIN_STALKER_MINE, false);
    }
    @Inject(method = "addAdditionalSaveData", at = @At("TAIL"))
    private void brinWriteMineData(CompoundTag tag, CallbackInfo ci) {
        tag.putBoolean("BrinBomberMine", this.brin$isBomberMine());
        tag.putBoolean("BrinStalkerMine", this.brin$isStalkerMine());
    }
    @Inject(method = "readAdditionalSaveData", at = @At("TAIL"))
    private void brinReadMineData(CompoundTag tag, CallbackInfo ci) {
        this.brin$setBomberMine(tag.getBoolean("BrinBomberMine"));
        this.brin$setStalkerMine(tag.getBoolean("BrinStalkerMine"));
    }
    @Override
    public boolean brin$isBomberMine() {
        return ((EvokerFangs) (Object) this).getEntityData().get(BRIN_BOMBER_MINE);
    }
    @Override
    public void brin$setBomberMine(boolean mine) {
        ((EvokerFangs) (Object) this).getEntityData().set(BRIN_BOMBER_MINE, mine);
    }
    @Override
    public boolean brin$isStalkerMine() {
        return ((EvokerFangs) (Object) this).getEntityData().get(BRIN_STALKER_MINE);
    }
    @Override
    public void brin$setStalkerMine(boolean mine) {
        ((EvokerFangs) (Object) this).getEntityData().set(BRIN_STALKER_MINE, mine);
    }
}
