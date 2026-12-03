package cn.erindax.brinswathe.network;

import java.util.UUID;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

public record AbilityC2SPacket(
    int abilityType,
    @Nullable UUID targetId
) implements CustomPacketPayload {
    public static final ResourceLocation ID = ResourceLocation.fromNamespaceAndPath("brinswathe", "ability");
    public static final Type<AbilityC2SPacket> TYPE = new Type<>(ID);
    public static final StreamCodec<RegistryFriendlyByteBuf, AbilityC2SPacket> STREAM_CODEC = StreamCodec.of(
        AbilityC2SPacket::write,
        AbilityC2SPacket::read
    );

    public static final int ABILITY_PUPPETEER_CRAFT = 0;
    public static final int ABILITY_PUPPETEER_SUMMON = 1;
    public static final int ABILITY_PUPPETEER_RETURN = 7;
    public static final int ABILITY_STUNT_DOUBLE_MIMIC = 2;
    public static final int ABILITY_MEDIUM_JOIN_VOICE = 3;
    public static final int ABILITY_TRAPPER_PLACE_TRAP = 4;
    public static final int ABILITY_NIGHTMARE_PLANT = 5;
    public static final int ABILITY_ILLUSIONIST_CLONES = 6;
    public static final int ABILITY_ARCHIVIST_SEAL = 8;
    public static final int ABILITY_CONSPIRATOR_CHANNEL = 14;
    public static final int ABILITY_NIGHTMARE_FORCE_SLEEP = 15;
    public static final int ABILITY_ILLUSIONIST_SWITCH_CONTROL = 11;
    public static final int ABILITY_SNIPER_TOGGLE_OR_FIRE = 12;
    public static final int ABILITY_SNIPER_CANCEL = 13;
    public static final int ABILITY_WATCHMAN_RESCUE = 16;
    public static final int ABILITY_ZHANGSHI_SPEED = 17;
    public static final int ABILITY_MORTICIAN_DISGUISE = 18;
    public static final int ABILITY_COWBOY_DUEL = 19;
    public static final int ABILITY_STALKER_TRACK = 20;
    public static final int ABILITY_MUZZLER_SILENCE = 21;
    public static final int ABILITY_CONDUCTOR_ARMOR = 22;
    public static final int ABILITY_NOISEMAKER_MARK = 23;
    public static final int ABILITY_INSANE_REVIVE = 24;
    public static final int ABILITY_MORPHLING_MORPH = 25;
    public static final int ABILITY_VIGILANTE_DETECT = 26;
    public static final int ABILITY_CORPSE_TOUCH = 27;
    public static final int ABILITY_VALENTINA_FORESIGHT = 28;
    public static final int ABILITY_FUNERAL_PICK_UP = 29;
    public static final int ABILITY_FUNERAL_PUT_DOWN = 30;
    public static final int ABILITY_SUBVERT_KILLER = 31;
    public static final int ABILITY_SUBVERT_CIVILIAN = 32;
    public static final int ABILITY_GAMBLER_BET = 33;
    public static final int ABILITY_INSPECTOR_DISARM = 35;
    public static final int ABILITY_ZHUIMU_BOAT = 36;
    public static final int ABILITY_ZHUIMU_STRUGGLE_LEFT = 37;
    public static final int ABILITY_ZHUIMU_STRUGGLE_RIGHT = 38;
    public static final int ABILITY_GRAPPLER_HOOK = 39;
    public static final int ABILITY_HALF_SPIRIT_PHASE = 40;
    public static final int ABILITY_PRIEST_REVIVE = 41;
    public static final int ABILITY_COPYCAT_LEARN = 42;
    public static final int ABILITY_COPYCAT_USE = 43;
    public static final int ABILITY_GHOST_ATTENDANT_XRAY = 44;
    public static final int ABILITY_GHOST_ATTENDANT_POSSESS = 45;
    public static final int ABILITY_ICE_MAGE_CHILL = 46;
    public static final int ABILITY_LAODA_ELBOW = 47;
    public static final int ABILITY_ARMS_DEALER_TRADE = 48;
    public static final int ABILITY_TOUR_GUIDE_STONE = 49;

    private static void write(RegistryFriendlyByteBuf buf, AbilityC2SPacket packet) {
        buf.writeVarInt(packet.abilityType);
        buf.writeBoolean(packet.targetId != null);
        if (packet.targetId != null) {
            buf.writeUUID(packet.targetId);
        }
    }

    private static AbilityC2SPacket read(RegistryFriendlyByteBuf buf) {
        int abilityType = buf.readVarInt();
        boolean hasTarget = buf.readBoolean();
        UUID targetId = hasTarget ? buf.readUUID() : null;
        return new AbilityC2SPacket(abilityType, targetId);
    }

    @Override
    @NotNull
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
