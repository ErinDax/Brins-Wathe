package cn.erindax.brinswathe.network;

import cn.erindax.brinswathe.combat.Faction;
import cn.erindax.brinswathe.modifier.Funeral;
import cn.erindax.brinswathe.feature.InstinctSnapshots;
import cn.erindax.brinswathe.skin.KnifeSkins;
import cn.erindax.brinswathe.registry.ModRoles;
import cn.erindax.brinswathe.feature.RpsManager;
import cn.erindax.brinswathe.skin.SkinEditors;
import cn.erindax.brinswathe.component.GhostAttendantComponent;
import cn.erindax.brinswathe.component.IllusionistComponent;
import cn.erindax.brinswathe.mode.RoundWinners;
import cn.erindax.brinswathe.role.Archivist;
import cn.erindax.brinswathe.role.ArchivistWitness;
import cn.erindax.brinswathe.role.ArmsDealer;
import cn.erindax.brinswathe.role.Conductor;
import cn.erindax.brinswathe.role.Conspirator;
import cn.erindax.brinswathe.role.Copycat;
import cn.erindax.brinswathe.role.Cowboy;
import cn.erindax.brinswathe.role.CowboyDuel;
import cn.erindax.brinswathe.role.Gambler;
import cn.erindax.brinswathe.role.Grappler;
import cn.erindax.brinswathe.role.HalfSpirit;
import cn.erindax.brinswathe.role.IceMage;
import cn.erindax.brinswathe.role.Illusionist;
import cn.erindax.brinswathe.role.InsaneKiller;
import cn.erindax.brinswathe.role.Inspector;
import cn.erindax.brinswathe.role.Laoda;
import cn.erindax.brinswathe.role.Medium;
import cn.erindax.brinswathe.role.Morphling;
import cn.erindax.brinswathe.role.Mortician;
import cn.erindax.brinswathe.role.Muzzler;
import cn.erindax.brinswathe.role.TourGuide;
import cn.erindax.brinswathe.role.Nightmare;
import cn.erindax.brinswathe.role.Noisemaker;
import cn.erindax.brinswathe.role.Priest;
import cn.erindax.brinswathe.role.Puppeteer;
import cn.erindax.brinswathe.role.Sniper;
import cn.erindax.brinswathe.role.Spy;
import cn.erindax.brinswathe.role.Stalker;
import cn.erindax.brinswathe.role.StuntDouble;
import cn.erindax.brinswathe.role.Subversion;
import cn.erindax.brinswathe.role.Trapper;
import cn.erindax.brinswathe.role.Valentina;
import cn.erindax.brinswathe.role.Vigilante;
import cn.erindax.brinswathe.role.Watchman;
import cn.erindax.brinswathe.role.Zhangshi;
import cn.erindax.brinswathe.role.Zhuimu;
import cn.erindax.brinswathe.stats.MatchStatsManager;
import dev.doctor4t.wathe.cca.GameWorldComponent;
import dev.doctor4t.wathe.game.GameFunctions;
import java.util.Map;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import org.BsXinQin.kinswathe.component.AbilityPlayerComponent;
import org.BsXinQin.kinswathe.component.GameSafeComponent;

public final class AbilityDispatcher {
    @FunctionalInterface
    public interface Handler {
        void handle(
            ServerPlayer player,
            GameWorldComponent gameWorld,
            AbilityPlayerComponent ability,
            AbilityC2SPacket payload
        );
    }

    private static final Map<Integer, Handler> HANDLERS = Map.ofEntries(
        Map.entry(AbilityC2SPacket.ABILITY_PUPPETEER_CRAFT, (p, g, a, m) -> Puppeteer.handleCraft(p, g, m)),
        Map.entry(AbilityC2SPacket.ABILITY_PUPPETEER_SUMMON, Puppeteer::handleSummon),
        Map.entry(AbilityC2SPacket.ABILITY_PUPPETEER_RETURN, (p, g, a, m) -> Puppeteer.handleReturn(p, g)),
        Map.entry(AbilityC2SPacket.ABILITY_STUNT_DOUBLE_MIMIC, StuntDouble::handleMimic),
        Map.entry(AbilityC2SPacket.ABILITY_MEDIUM_JOIN_VOICE, (p, g, a, m) -> Medium.handleJoinVoice(p, g, a)),
        Map.entry(AbilityC2SPacket.ABILITY_TRAPPER_PLACE_TRAP, (p, g, a, m) -> Trapper.handlePlaceTrap(p, g, a)),
        Map.entry(AbilityC2SPacket.ABILITY_NIGHTMARE_PLANT, Nightmare::handlePlant),
        Map.entry(AbilityC2SPacket.ABILITY_NIGHTMARE_FORCE_SLEEP, (p, g, a, m) -> Nightmare.handleForceSleep(p, g, m)),
        Map.entry(AbilityC2SPacket.ABILITY_ILLUSIONIST_CLONES, (p, g, a, m) -> Illusionist.handleClones(p, g, a)),
        Map.entry(AbilityC2SPacket.ABILITY_ILLUSIONIST_SWITCH_CONTROL, (p, g, a, m) -> Illusionist.handleSwitchControl(p, g, m)),
        Map.entry(AbilityC2SPacket.ABILITY_ARCHIVIST_SEAL, Archivist::handleSeal),
        Map.entry(AbilityC2SPacket.ABILITY_CONSPIRATOR_CHANNEL, Conspirator::handleChannel),
        Map.entry(AbilityC2SPacket.ABILITY_SNIPER_TOGGLE_OR_FIRE, (p, g, a, m) -> Sniper.handleAbility(p, g)),
        Map.entry(AbilityC2SPacket.ABILITY_SNIPER_CANCEL, (p, g, a, m) -> Sniper.handleCancel(p, g)),
        Map.entry(AbilityC2SPacket.ABILITY_WATCHMAN_RESCUE, Watchman::handleRescue),
        Map.entry(AbilityC2SPacket.ABILITY_ZHANGSHI_SPEED, (p, g, a, m) -> Zhangshi.handleSpeed(p, g, a)),
        Map.entry(AbilityC2SPacket.ABILITY_MORTICIAN_DISGUISE, Mortician::handleDisguise),
        Map.entry(AbilityC2SPacket.ABILITY_COWBOY_DUEL, (p, g, a, m) -> Cowboy.handleDuel(p, g, m)),
        Map.entry(AbilityC2SPacket.ABILITY_STALKER_TRACK, (p, g, a, m) -> Stalker.handleTrack(p, g, m)),
        Map.entry(AbilityC2SPacket.ABILITY_CONDUCTOR_ARMOR, (p, g, a, m) -> Conductor.handleArmor(p, g)),
        Map.entry(AbilityC2SPacket.ABILITY_NOISEMAKER_MARK, (p, g, a, m) -> Noisemaker.handleMark(p, g, m)),
        Map.entry(AbilityC2SPacket.ABILITY_INSANE_REVIVE, (p, g, a, m) -> InsaneKiller.handleRevive(p, g, m)),
        Map.entry(AbilityC2SPacket.ABILITY_MORPHLING_MORPH, (p, g, a, m) -> Morphling.handleMorph(p, g, m)),
        Map.entry(AbilityC2SPacket.ABILITY_VIGILANTE_DETECT, Vigilante::handleDetect),
        Map.entry(AbilityC2SPacket.ABILITY_CORPSE_TOUCH, (p, g, a, m) -> ArchivistWitness.handleCorpseTouch(p, m)),
        Map.entry(AbilityC2SPacket.ABILITY_VALENTINA_FORESIGHT, (p, g, a, m) -> Valentina.handleForesight(p, g)),
        Map.entry(AbilityC2SPacket.ABILITY_FUNERAL_PICK_UP, (p, g, a, m) -> Funeral.pickUp(p, m.targetId())),
        Map.entry(AbilityC2SPacket.ABILITY_FUNERAL_PUT_DOWN, (p, g, a, m) -> Funeral.putDown(p)),
        Map.entry(AbilityC2SPacket.ABILITY_SUBVERT_KILLER, (p, g, a, m) -> Subversion.subvert(p, g, m.targetId(), Faction.KILLER)),
        Map.entry(AbilityC2SPacket.ABILITY_SUBVERT_CIVILIAN, (p, g, a, m) -> Subversion.subvert(p, g, m.targetId(), Faction.CIVILIAN)),
        Map.entry(AbilityC2SPacket.ABILITY_GAMBLER_BET, (p, g, a, m) -> Gambler.handleBet(p, g, m)),
        Map.entry(AbilityC2SPacket.ABILITY_INSPECTOR_DISARM, (p, g, a, m) -> Inspector.handleDisarm(p, g)),
        Map.entry(AbilityC2SPacket.ABILITY_ZHUIMU_BOAT, (p, g, a, m) -> Zhuimu.handleBoat(p, g)),
        Map.entry(AbilityC2SPacket.ABILITY_ZHUIMU_STRUGGLE_LEFT, (p, g, a, m) -> Zhuimu.struggle(p, false)),
        Map.entry(AbilityC2SPacket.ABILITY_ZHUIMU_STRUGGLE_RIGHT, (p, g, a, m) -> Zhuimu.struggle(p, true)),
        Map.entry(AbilityC2SPacket.ABILITY_GRAPPLER_HOOK, Grappler::handleHook),
        Map.entry(AbilityC2SPacket.ABILITY_HALF_SPIRIT_PHASE, (p, g, a, m) -> HalfSpirit.handlePhase(p, g, a)),
        Map.entry(AbilityC2SPacket.ABILITY_PRIEST_REVIVE, Priest::handleRevive),
        Map.entry(AbilityC2SPacket.ABILITY_COPYCAT_LEARN, (p, g, a, m) -> Copycat.handleLearn(p, g, m)),
        Map.entry(AbilityC2SPacket.ABILITY_COPYCAT_USE, (p, g, a, m) -> Copycat.handleUse(p, g, m)),
        Map.entry(AbilityC2SPacket.ABILITY_ICE_MAGE_CHILL, (p, g, a, m) -> IceMage.handleChill(p, g, a)),
        Map.entry(AbilityC2SPacket.ABILITY_LAODA_ELBOW, Laoda::handleElbow),
        Map.entry(AbilityC2SPacket.ABILITY_ARMS_DEALER_TRADE, (p, g, a, m) -> ArmsDealer.handleTrade(p, g, a)),
        Map.entry(AbilityC2SPacket.ABILITY_TOUR_GUIDE_STONE, (p, g, a, m) -> TourGuide.handleStone(p, g, a))
    );

    private AbilityDispatcher() {
    }

    public static void registerReceivers() {
        ServerPlayNetworking.registerGlobalReceiver(
            StatsRequestC2SPacket.TYPE,
            (payload, context) -> MatchStatsManager.sendSnapshot(context.player())
        );
        ServerPlayNetworking.registerGlobalReceiver(
            AbilityC2SPacket.TYPE,
            (payload, context) -> handleAbilityPacket(context.player(), payload)
        );
        ServerPlayNetworking.registerGlobalReceiver(
            SpyGuessC2SPacket.TYPE,
            (payload, context) -> {
                ServerPlayer player = context.player();
                if (Spy.guess(player, payload.targetId(), payload.roleId())) {
                    RoundWinners.endWithCustomWinner(player, "spy", ModRoles.SPY.color());
                }
            }
        );
        ServerPlayNetworking.registerGlobalReceiver(
            RpsActionC2SPacket.TYPE,
            (payload, context) -> {
                ServerPlayer player = context.player();
                player.resetLastActionTime();
                RpsManager.handle(player, payload);
            }
        );
        ServerPlayNetworking.registerGlobalReceiver(
            IllusionistControlC2SPacket.TYPE,
            (payload, context) -> {
                ServerPlayer player = context.player();
                if (!GameFunctions.isPlayerAliveAndSurvival(player)) return;
                GameWorldComponent gameWorld = GameWorldComponent.KEY.get(player.level());
                if (!gameWorld.isRole(player, ModRoles.ILLUSIONIST)
                    && !gameWorld.isRole(player, ModRoles.COPYCAT)) return;
                IllusionistComponent component = IllusionistComponent.KEY.get(player);
                if (component != null) {
                    component.applyControlInput(
                        payload.cloneId(),
                        payload.forward(),
                        payload.strafe(),
                        payload.yaw(),
                        payload.pitch()
                    );
                }
            }
        );
        ServerPlayNetworking.registerGlobalReceiver(
            ArmsDealerBuyC2SPacket.TYPE,
            (payload, context) -> ArmsDealer.buy(
                context.player(),
                payload.dealerId(),
                payload.slot(),
                payload.itemId(),
                payload.price()
            )
        );
        ServerPlayNetworking.registerGlobalReceiver(
            InstinctC2SPacket.TYPE,
            (payload, context) -> InstinctSnapshots.setEnabled(context.player().getUUID(), payload.enabled())
        );
        ServerPlayNetworking.registerGlobalReceiver(
            SkinUploadC2SPacket.TYPE,
            (payload, context) -> handleSkinUpload(context.player(), payload)
        );
    }

    private static void handleAbilityPacket(ServerPlayer player, AbilityC2SPacket payload) {
        int type = payload.abilityType();
        if (type == AbilityC2SPacket.ABILITY_GHOST_ATTENDANT_XRAY) {
            if (!CowboyDuel.isActive()) GhostAttendantComponent.handleXray(player);
            return;
        }
        if (type == AbilityC2SPacket.ABILITY_GHOST_ATTENDANT_POSSESS) {
            if (!CowboyDuel.isActive()) GhostAttendantComponent.handlePossessPacket(player, payload.targetId());
            return;
        }
        if (!GameFunctions.isPlayerAliveAndSurvival(player)) return;
        if (GameSafeComponent.KEY.get(player.level()).isGameSafe
            && type != AbilityC2SPacket.ABILITY_SNIPER_CANCEL
            && type != AbilityC2SPacket.ABILITY_SUBVERT_KILLER
            && type != AbilityC2SPacket.ABILITY_SUBVERT_CIVILIAN
            && type != AbilityC2SPacket.ABILITY_MUZZLER_SILENCE) {
            return;
        }
        if (CowboyDuel.isActive() && type != AbilityC2SPacket.ABILITY_SNIPER_CANCEL) return;
        player.resetLastActionTime();
        if (type == AbilityC2SPacket.ABILITY_MUZZLER_SILENCE) {
            Muzzler.handleSilence(player);
            return;
        }
        Handler handler = HANDLERS.get(type);
        if (handler == null) return;
        GameWorldComponent gameWorld = GameWorldComponent.KEY.get(player.level());
        AbilityPlayerComponent ability = AbilityPlayerComponent.KEY.get(player);
        handler.handle(player, gameWorld, ability, payload);
    }

    private static void handleSkinUpload(ServerPlayer player, SkinUploadC2SPacket payload) {
        if (!SkinEditors.canEdit(player)) {
            player.sendSystemMessage(Component.translatable("message.brinswathe.skin.denied"));
            return;
        }
        byte[] sound = payload.sound() == null ? new byte[0] : payload.sound();
        if (payload.texture() == null || payload.texture().length + sound.length > 900_000) {
            player.sendSystemMessage(Component.translatable("message.brinswathe.skin.upload_failed"));
            return;
        }
        String accepted = KnifeSkins.acceptUpload(
            payload.kind(),
            payload.name(),
            payload.tooltipName(),
            payload.texture(),
            sound
        );
        if (accepted == null) {
            player.sendSystemMessage(Component.translatable("message.brinswathe.skin.upload_failed"));
            return;
        }
        KnifeSkins.syncToAll(player.server);
        player.sendSystemMessage(Component.translatable(
            "message.brinswathe.skin.uploaded",
            SkinEditors.normalizeType(payload.kind()),
            accepted
        ));
    }
}
