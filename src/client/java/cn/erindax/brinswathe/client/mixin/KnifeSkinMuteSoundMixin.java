package cn.erindax.brinswathe.client.mixin;

import cn.erindax.brinswathe.BrinsWathe;
import cn.erindax.brinswathe.client.PersonalSettingsClient;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import dev.doctor4t.wathe.index.WatheSounds;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import org.spongepowered.asm.mixin.Mixin;

@Environment(EnvType.CLIENT)
@Mixin(ClientLevel.class)
public abstract class KnifeSkinMuteSoundMixin {
    @WrapMethod(method = "playSound(DDDLnet/minecraft/sounds/SoundEvent;Lnet/minecraft/sounds/SoundSource;FFZJ)V")
    private void brinMuteKnifeSkinSound(
        double x,
        double y,
        double z,
        SoundEvent sound,
        SoundSource source,
        float volume,
        float pitch,
        boolean distanceDelay,
        long seed,
        Operation<Void> original
    ) {
        if (sound != null && PersonalSettingsClient.muteKnifeSkinSound()) {
            ResourceLocation id = sound.getLocation();
            if (BrinsWathe.MOD_ID.equals(id.getNamespace()) && id.getPath().startsWith("item.knife.prepare.")) {
                original.call(x, y, z, WatheSounds.ITEM_KNIFE_PREPARE, source, 1.0F, pitch, distanceDelay, seed);
                return;
            }
        }
        original.call(x, y, z, sound, source, volume, pitch, distanceDelay, seed);
    }
}
