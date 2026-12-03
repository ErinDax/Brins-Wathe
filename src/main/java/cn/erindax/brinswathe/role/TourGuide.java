package cn.erindax.brinswathe.role;

import cn.erindax.brinswathe.BrinsWathe;
import cn.erindax.brinswathe.config.ModConfig;
import cn.erindax.brinswathe.config.Tunable;
import cn.erindax.brinswathe.entity.MiniSpeakerEntity;
import cn.erindax.brinswathe.entity.TourStoneEntity;
import cn.erindax.brinswathe.network.TourGuideSpinS2CPacket;
import cn.erindax.brinswathe.registry.ModRoles;
import cn.erindax.brinswathe.registry.ModSounds;
import dev.doctor4t.wathe.api.event.GameEvents;
import dev.doctor4t.wathe.cca.GameWorldComponent;
import dev.doctor4t.wathe.cca.PlayerMoodComponent;
import dev.doctor4t.wathe.cca.PlayerShopComponent;
import dev.doctor4t.wathe.game.GameFunctions;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.BsXinQin.kinswathe.component.AbilityPlayerComponent;
import org.BsXinQin.kinswathe.component.GameSafeComponent;
import org.jetbrains.annotations.Nullable;

public final class TourGuide {
    public static final ResourceLocation BREAKDOWN_DEATH_REASON = BrinsWathe.id("mental_breakdown");
    private static final float SONG_VOLUME = 2.0F;
    private static final Map<UUID, Tour> TOURS = new HashMap<>();
    private static final List<CarriedSpeaker> CARRIED = new ArrayList<>();

    private TourGuide() {
    }

    public static void init() {
        AttackEntityCallback.EVENT.register((player, level, hand, entity, hitResult) -> {
            if (level.isClientSide || !(entity instanceof MiniSpeakerEntity speaker)) return InteractionResult.PASS;
            return speaker.hit(player);
        });
        GameEvents.ON_GAME_START.register(gameMode -> clear());
        GameEvents.ON_GAME_STOP.register(gameMode -> clear());
    }

    public static void clear() {
        TOURS.clear();
        CARRIED.clear();
    }

    public static boolean isAlive(MinecraftServer server) {
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            if (!GameFunctions.isPlayerAliveAndSurvival(player)) continue;
            GameWorldComponent game = GameWorldComponent.KEY.get(player.level());
            if (game.isRunning() && game.isRole(player, ModRoles.TOUR_GUIDE)) return true;
        }
        return false;
    }

    public static void handleStone(ServerPlayer player, GameWorldComponent game, AbilityPlayerComponent ability) {
        if (!game.isRole(player, ModRoles.TOUR_GUIDE) || !GameFunctions.isPlayerAliveAndSurvival(player)) return;
        if (ability == null || ability.cooldown > 0) return;
        if (!player.onGround()) {
            notify(player, Component.translatable("message.brinswathe.tour_guide.stone_need_ground"));
            return;
        }
        if (!player.serverLevel().addFreshEntity(new TourStoneEntity(player))) return;
        ability.setAbilityCooldown(ModConfig.skillCooldownSeconds("tour_guide"));
        player.playNotifySound(SoundEvents.STONE_PLACE, SoundSource.PLAYERS, 1.0F, 0.9F);
        notify(player, Component.translatable("message.brinswathe.tour_guide.stone_placed"));
    }

    public static void startTour(ServerLevel level, Vec3 center, @Nullable UUID ownerId, ServerPlayer trigger) {
        GameWorldComponent game = GameWorldComponent.KEY.get(level);
        level.playSound(null, center.x, center.y, center.z, ModSounds.TOUR_GUIDE_SONG, SoundSource.PLAYERS, SONG_VOLUME, 1.0F);
        int ticks = Math.max(1, Tunable.TOUR_GUIDE_TOUR_SECONDS.ticks());
        double radius = Tunable.TOUR_GUIDE_STONE_RADIUS.doubleValue();
        double radiusSqr = radius * radius;
        int caught = 0;
        for (ServerPlayer player : level.players()) {
            if (player.getUUID().equals(ownerId) || !GameFunctions.isPlayerAliveAndSurvival(player)) continue;
            if (game.canUseKillerFeatures(player)) continue;
            if (player != trigger && player.distanceToSqr(center) > radiusSqr) continue;
            float mood = PlayerMoodComponent.KEY.get(player).getMood();
            TOURS.put(player.getUUID(), new Tour(ticks, mood / ticks));
            ServerPlayNetworking.send(player, new TourGuideSpinS2CPacket(ticks));
            notify(player, Component.translatable("message.brinswathe.tour_guide.tour_started"));
            caught++;
        }
        ServerPlayer owner = ownerId == null ? null : level.getServer().getPlayerList().getPlayer(ownerId);
        if (owner != null) {
            notify(owner, Component.translatable("message.brinswathe.tour_guide.stone_triggered", trigger.getDisplayName(), caught));
        }
    }

    public static boolean canUseSpeaker(ServerPlayer player) {
        if (!GameFunctions.isPlayerAliveAndSurvival(player) || CowboyDuel.isActive() || Disarm.isDisarmed(player)) return false;
        if (GameSafeComponent.KEY.get(player.level()).isGameSafe) return false;
        GameWorldComponent game = GameWorldComponent.KEY.get(player.level());
        return game.getGameStatus() == GameWorldComponent.GameStatus.ACTIVE && game.isRole(player, ModRoles.TOUR_GUIDE);
    }

    public static void giveSpeaker(ServerPlayer owner, ServerPlayer target) {
        CARRIED.add(new CarriedSpeaker(
            owner.getUUID(),
            target.getUUID(),
            Math.max(1, Tunable.TOUR_GUIDE_SPEAKER_SECONDS.ticks()),
            nextSpeakerSoundTicks(owner.getRandom())
        ));
        owner.playNotifySound(SoundEvents.NOTE_BLOCK_HAT.value(), SoundSource.PLAYERS, 0.8F, 1.0F);
        notify(owner, Component.translatable(
            "message.brinswathe.tour_guide.speaker_given",
            target.getDisplayName(),
            Tunable.TOUR_GUIDE_SPEAKER_SECONDS.intValue()
        ));
    }

    public static boolean placeSpeaker(ServerPlayer owner, Vec3 position) {
        ServerLevel level = owner.serverLevel();
        if (isOutdoors(level, BlockPos.containing(position))) {
            notify(owner, Component.translatable("message.brinswathe.tour_guide.speaker_outdoors"));
            return false;
        }
        if (!level.addFreshEntity(new MiniSpeakerEntity(owner, position))) return false;
        level.playSound(null, position.x, position.y, position.z, SoundEvents.WOOD_PLACE, SoundSource.PLAYERS, 0.8F, 1.0F);
        notify(owner, Component.translatable("message.brinswathe.tour_guide.speaker_placed"));
        return true;
    }

    public static boolean isOutdoors(Level level, BlockPos floor) {
        if (level.canSeeSky(floor)) return true;
        BlockPos eye = floor.above();
        for (int x = -1; x <= 1; x += 2) {
            for (int z = -1; z <= 1; z += 2) {
                if (level.canSeeSky(eye.offset(x, 0, z))) return true;
            }
        }
        return false;
    }

    public static int nextSpeakerSoundTicks(RandomSource random) {
        return 30 + random.nextInt(21);
    }

    public static void playSpeakerSound(ServerLevel level, Vec3 pos, @Nullable UUID ownerId) {
        ServerPlayer owner = ownerId == null ? null : level.getServer().getPlayerList().getPlayer(ownerId);
        ModSounds.playKnifePrepareAt(level, pos, owner);
    }

    public static void drainAround(ServerLevel level, Vec3 center) {
        GameWorldComponent game = GameWorldComponent.KEY.get(level);
        double half = Tunable.TOUR_GUIDE_SPEAKER_RANGE.doubleValue() / 2.0D;
        float drain = 1.0F / Math.max(1, Tunable.TOUR_GUIDE_SPEAKER_DRAIN_SECONDS.ticks());
        for (ServerPlayer player : level.players()) {
            if (!GameFunctions.isPlayerAliveAndSurvival(player) || !game.isInnocent(player)) continue;
            if (Math.abs(player.getX() - center.x) > half
                || Math.abs(player.getY() - center.y) > half
                || Math.abs(player.getZ() - center.z) > half) {
                continue;
            }
            PlayerMoodComponent mood = PlayerMoodComponent.KEY.get(player);
            mood.setMood(mood.getMood() - drain);
        }
    }

    public static void tick(MinecraftServer server) {
        if (TOURS.isEmpty() && CARRIED.isEmpty()) return;
        Iterator<Map.Entry<UUID, Tour>> tours = TOURS.entrySet().iterator();
        while (tours.hasNext()) {
            Map.Entry<UUID, Tour> entry = tours.next();
            ServerPlayer player = server.getPlayerList().getPlayer(entry.getKey());
            if (player == null || !GameFunctions.isPlayerAliveAndSurvival(player)) {
                tours.remove();
                continue;
            }
            Tour tour = entry.getValue();
            PlayerMoodComponent mood = PlayerMoodComponent.KEY.get(player);
            if (--tour.ticks <= 0) {
                mood.setMood(0.0F);
                tours.remove();
            } else {
                mood.setMood(mood.getMood() - tour.drainPerTick);
            }
        }
        Iterator<CarriedSpeaker> carried = CARRIED.iterator();
        while (carried.hasNext()) {
            CarriedSpeaker speaker = carried.next();
            ServerPlayer target = server.getPlayerList().getPlayer(speaker.targetId);
            if (target == null || !GameFunctions.isPlayerAliveAndSurvival(target) || --speaker.ticks <= 0) {
                carried.remove();
                continue;
            }
            ServerLevel level = target.serverLevel();
            if (--speaker.nextSoundTicks <= 0) {
                speaker.nextSoundTicks = nextSpeakerSoundTicks(target.getRandom());
                playSpeakerSound(level, target.position(), speaker.ownerId);
            }
            drainAround(level, target.position());
        }
    }

    public static int lowMoodDeathTicks(ServerPlayer player, boolean guideAlive) {
        if (guideAlive && GameWorldComponent.KEY.get(player.level()).isInnocent(player)) {
            return Tunable.TOUR_GUIDE_LOW_MOOD_DEATH_SECONDS.ticks();
        }
        return Tunable.LOW_MOOD_DEATH_SECONDS.ticks();
    }

    public static void onBreakdownDeath(ServerPlayer victim) {
        int reward = Tunable.TOUR_GUIDE_BREAKDOWN_REWARD.intValue();
        if (reward <= 0) return;
        GameWorldComponent game = GameWorldComponent.KEY.get(victim.level());
        for (ServerPlayer player : victim.server.getPlayerList().getPlayers()) {
            if (player == victim || !GameFunctions.isPlayerAliveAndSurvival(player)) continue;
            if (!game.isRole(player, ModRoles.TOUR_GUIDE)) continue;
            PlayerShopComponent.KEY.get(player).addToBalance(reward);
            notify(player, Component.translatable("message.brinswathe.tour_guide.breakdown_reward", victim.getDisplayName(), reward));
        }
    }

    private static void notify(ServerPlayer player, Component message) {
        player.displayClientMessage(message.copy().withColor(ModRoles.TOUR_GUIDE.color()), true);
    }

    private static final class Tour {
        private int ticks;
        private final float drainPerTick;

        private Tour(int ticks, float drainPerTick) {
            this.ticks = ticks;
            this.drainPerTick = drainPerTick;
        }
    }

    private static final class CarriedSpeaker {
        private final UUID ownerId;
        private final UUID targetId;
        private int ticks;
        private int nextSoundTicks;

        private CarriedSpeaker(UUID ownerId, UUID targetId, int ticks, int nextSoundTicks) {
            this.ownerId = ownerId;
            this.targetId = targetId;
            this.ticks = ticks;
            this.nextSoundTicks = nextSoundTicks;
        }
    }
}
