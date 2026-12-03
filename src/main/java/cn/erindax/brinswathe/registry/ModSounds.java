package cn.erindax.brinswathe.registry;


import cn.erindax.brinswathe.BrinsWathe;
import cn.erindax.brinswathe.skin.KnifeSkins;
import dev.doctor4t.wathe.index.WatheCosmetics;
import dev.doctor4t.wathe.index.WatheItems;
import dev.doctor4t.wathe.index.WatheSounds;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

public final class ModSounds {
    public static final SoundEvent COWBOY_SHOWDOWN = register("cowboy_showdown");
    public static final SoundEvent KNIFE_PREPARE_PURUISAISSI = register("item.knife.prepare.puruisaissi");
    public static final SoundEvent KNIFE_PREPARE_MAOMOCHUI = register("item.knife.prepare.maomochui");
    public static final SoundEvent ICE_BALL_EXPLODE = register("ice_ball_explode");
    public static final SoundEvent LAODA_MAN = register("laoda_man");
    public static final SoundEvent LAODA_OUT = register("laoda_out");
    public static final SoundEvent TOUR_GUIDE_SONG = register("tour_guide_song");

    private ModSounds() {
    }

    public static void init() {
    }

    public static void playKnifePrepareAt(ServerLevel level, Vec3 pos, @Nullable ServerPlayer owner) {
        ItemStack knife = WatheItems.KNIFE.getDefaultInstance();
        if (owner != null) KnifeSkins.stampOwnerAndSkin(owner, knife);
        String skin = KnifeSkins.resolveKnifeSkinName(WatheCosmetics.getSkin(knife));
        if (KnifeSkins.hasSound("knife", skin)) {
            KnifeSkins.broadcastSoundAt(level, pos.x, pos.y, pos.z, "knife", skin, 1.0F, 1.0F);
            return;
        }
        level.playSound(
            null,
            pos.x,
            pos.y,
            pos.z,
            knifePrepare(knife),
            SoundSource.PLAYERS,
            knifePrepareVolume(knife),
            1.0F
        );
    }

    public static boolean playDynamicKnifePrepare(Player user, ItemStack stack, float volume, float pitch) {
        String skin = KnifeSkins.resolveKnifeSkinName(WatheCosmetics.getSkin(stack));
        if (!KnifeSkins.hasSound("knife", skin)) return false;
        if (user instanceof ServerPlayer serverPlayer) {
            KnifeSkins.broadcastSound(serverPlayer, "knife", skin, volume, pitch);
        }
        return true;
    }

    public static SoundEvent knifePrepare(ItemStack stack) {
        String skin = KnifeSkins.resolveKnifeSkinName(WatheCosmetics.getSkin(stack));
        if (isPuruisaissi(skin)) return KNIFE_PREPARE_PURUISAISSI;
        if (isMaomochui(skin)) return KNIFE_PREPARE_MAOMOCHUI;
        return WatheSounds.ITEM_KNIFE_PREPARE;
    }

    public static float knifePrepareVolume(ItemStack stack) {
        String skin = KnifeSkins.resolveKnifeSkinName(WatheCosmetics.getSkin(stack));
        if (isPuruisaissi(skin) || isMaomochui(skin)) return 0.2F;
        return 1.0F;
    }

    private static boolean isPuruisaissi(String skin) {
        return "puruisaissi".equalsIgnoreCase(skin) || "普瑞赛斯".equals(skin);
    }

    private static boolean isMaomochui(String skin) {
        return "maomochui".equalsIgnoreCase(skin) || "猫陌锤".equals(skin);
    }

    private static SoundEvent register(String id) {
        ResourceLocation location = ResourceLocation.fromNamespaceAndPath(BrinsWathe.MOD_ID, id);
        return Registry.register(
            BuiltInRegistries.SOUND_EVENT,
            location,
            SoundEvent.createVariableRangeEvent(location)
        );
    }
}
