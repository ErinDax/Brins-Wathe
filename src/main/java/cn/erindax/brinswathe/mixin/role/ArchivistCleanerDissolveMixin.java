package cn.erindax.brinswathe.mixin.role;

import cn.erindax.brinswathe.component.MorticianComponent;
import cn.erindax.brinswathe.entity.ArchivistSealedCorpse;
import cn.erindax.brinswathe.entity.BoneharvestedCorpse;
import dev.doctor4t.wathe.entity.PlayerBodyEntity;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.BsXinQin.kinswathe.items.SulfuricAcidBarrelItem;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(SulfuricAcidBarrelItem.class)
public abstract class ArchivistCleanerDissolveMixin {
    @Inject(method = "interactLivingEntity", at = @At("HEAD"), cancellable = true)
    private void brinPreventOrRedirectCleanerDissolve(
        ItemStack stack,
        Player player,
        LivingEntity target,
        InteractionHand hand,
        CallbackInfoReturnable<InteractionResult> cir
    ) {
        if (!(target instanceof PlayerBodyEntity)) {
            PlayerBodyEntity body = MorticianComponent.resolveTargetBody(target);
            if (body != null) {
                cir.setReturnValue(((SulfuricAcidBarrelItem) (Object) this).interactLivingEntity(stack, player, body, hand));
            }
            return;
        }
        PlayerBodyEntity body = (PlayerBodyEntity) target;
        if (((ArchivistSealedCorpse) body).brin$isArchivistSealed()
            || ((BoneharvestedCorpse) body).brin$isBoneharvested()) {
            cir.setReturnValue(InteractionResult.FAIL);
        }
    }

    @Inject(method = "interactLivingEntity", at = @At("RETURN"))
    private void brinNotifyMorticianCleanerDissolve(
        ItemStack stack,
        Player player,
        LivingEntity target,
        InteractionHand hand,
        CallbackInfoReturnable<InteractionResult> cir
    ) {
        if (player.level().isClientSide || !cir.getReturnValue().consumesAction()) return;
        if (target instanceof PlayerBodyEntity body && MorticianComponent.isDisguiseBody(body)) {
            MorticianComponent.onTeammateOperated(body, true);
        }
    }
}
