package cn.erindax.brinswathe;


import cn.erindax.brinswathe.feature.AfkKickManager;
import cn.erindax.brinswathe.feature.BuySlots;
import cn.erindax.brinswathe.mode.Draft;
import cn.erindax.brinswathe.modifier.Funeral;
import cn.erindax.brinswathe.modifier.GuesserSuspension;
import cn.erindax.brinswathe.config.IcFlags;
import cn.erindax.brinswathe.modifier.IcModifiers;
import cn.erindax.brinswathe.mode.IcRoundStart;
import cn.erindax.brinswathe.feature.InstinctSnapshots;
import cn.erindax.brinswathe.skin.KnifeSkins;
import cn.erindax.brinswathe.registry.ModEntities;
import cn.erindax.brinswathe.combat.ModItemCooldowns;
import cn.erindax.brinswathe.registry.ModItems;
import cn.erindax.brinswathe.registry.ModRoles;
import cn.erindax.brinswathe.registry.ModSounds;
import cn.erindax.brinswathe.compat.NoelleAccess;
import cn.erindax.brinswathe.combat.PsychoArmour;
import cn.erindax.brinswathe.modifier.Punishment;
import cn.erindax.brinswathe.combat.Pushed;
import cn.erindax.brinswathe.mode.RoleRotation;
import cn.erindax.brinswathe.mode.RoleWeights;
import cn.erindax.brinswathe.feature.RpsManager;
import cn.erindax.brinswathe.mode.SecretMurder;
import cn.erindax.brinswathe.registry.ShopAccess;
import cn.erindax.brinswathe.skin.SkinPicks;
import cn.erindax.brinswathe.feature.VersionCheck;
import cn.erindax.brinswathe.admin.AdminPanel;
import cn.erindax.brinswathe.command.ConfigCommands;
import cn.erindax.brinswathe.component.BerserkerComponent;
import cn.erindax.brinswathe.component.BoneharvesterComponent;
import cn.erindax.brinswathe.component.ModCustomWinnerComponent;
import cn.erindax.brinswathe.component.RoundRecapComponent;
import cn.erindax.brinswathe.component.ConspiratorComponent;
import cn.erindax.brinswathe.component.IllusionistComponent;
import cn.erindax.brinswathe.component.MuzzlerAbilityComponent;
import cn.erindax.brinswathe.component.NightmareComponent;
import cn.erindax.brinswathe.component.PenitentComponent;
import cn.erindax.brinswathe.component.PuppeteerControlComponent;
import cn.erindax.brinswathe.component.StaminaComponent;
import cn.erindax.brinswathe.component.GhostAttendantComponent;
import cn.erindax.brinswathe.component.TrapperComponent;
import cn.erindax.brinswathe.component.ValentinaComponent;
import cn.erindax.brinswathe.component.ZhangshiComponent;
import cn.erindax.brinswathe.config.ModConfig;
import cn.erindax.brinswathe.config.Tunable;
import cn.erindax.brinswathe.mode.RoundWinners;
import cn.erindax.brinswathe.musicbox.MusicBox;
import cn.erindax.brinswathe.network.ArchivistWitnessS2CPacket;
import cn.erindax.brinswathe.network.ArmsDealerBuyC2SPacket;
import cn.erindax.brinswathe.network.ArmsDealerTradeS2CPacket;
import cn.erindax.brinswathe.network.BlindFlashS2CPacket;
import cn.erindax.brinswathe.network.AbilityC2SPacket;
import cn.erindax.brinswathe.network.AbilityDispatcher;
import cn.erindax.brinswathe.network.AdminActionC2SPacket;
import cn.erindax.brinswathe.network.AdminSaveC2SPacket;
import cn.erindax.brinswathe.network.AdminSnapshotS2CPacket;
import cn.erindax.brinswathe.network.StatsRequestC2SPacket;
import cn.erindax.brinswathe.network.StatsSnapshotS2CPacket;
import cn.erindax.brinswathe.stats.MatchStatsManager;
import cn.erindax.brinswathe.network.BuySlotC2SPacket;
import cn.erindax.brinswathe.network.ConfigS2CPacket;
import cn.erindax.brinswathe.network.DraftChoiceC2SPacket;
import cn.erindax.brinswathe.network.DraftCloseS2CPacket;
import cn.erindax.brinswathe.network.DraftStateS2CPacket;
import cn.erindax.brinswathe.network.SecretCohortS2CPacket;
import cn.erindax.brinswathe.network.WelcomeS2CPacket;
import cn.erindax.brinswathe.network.IcNightVisionS2CPacket;
import cn.erindax.brinswathe.network.InstinctC2SPacket;
import cn.erindax.brinswathe.network.InstinctSnapshotS2CPacket;
import cn.erindax.brinswathe.network.ItemSlotsC2SPacket;
import cn.erindax.brinswathe.network.KnifeSkinListS2CPacket;
import cn.erindax.brinswathe.network.MusicBoxRequestC2SPacket;
import cn.erindax.brinswathe.network.MusicBoxStatusS2CPacket;
import cn.erindax.brinswathe.network.MusicChunkS2CPacket;
import cn.erindax.brinswathe.network.MusicFetchC2SPacket;
import cn.erindax.brinswathe.network.MusicPlayS2CPacket;
import cn.erindax.brinswathe.network.MusicUploadAckS2CPacket;
import cn.erindax.brinswathe.network.MusicUploadChunkC2SPacket;
import cn.erindax.brinswathe.network.MusicUploadStartC2SPacket;
import cn.erindax.brinswathe.network.ResourceReloadS2CPacket;
import cn.erindax.brinswathe.network.SkinPickChoiceC2SPacket;
import cn.erindax.brinswathe.network.SkinPickOpenS2CPacket;
import cn.erindax.brinswathe.network.SkinPickResultS2CPacket;
import cn.erindax.brinswathe.network.SkinSoundS2CPacket;
import cn.erindax.brinswathe.network.SkinUploadC2SPacket;
import cn.erindax.brinswathe.network.SkinUploadPromptS2CPacket;
import cn.erindax.brinswathe.network.SpyGuessC2SPacket;
import cn.erindax.brinswathe.network.TourGuideSpinS2CPacket;
import cn.erindax.brinswathe.network.CowboyShowdownMusicS2CPacket;
import cn.erindax.brinswathe.network.CowboyDuelHideS2CPacket;
import cn.erindax.brinswathe.network.CowboyDuelIdentityS2CPacket;
import cn.erindax.brinswathe.network.CowboyDuelLookLockS2CPacket;
import cn.erindax.brinswathe.network.IllusionistControlC2SPacket;
import cn.erindax.brinswathe.network.RpsActionC2SPacket;
import cn.erindax.brinswathe.network.RpsStateS2CPacket;
import cn.erindax.brinswathe.role.Archivist;
import cn.erindax.brinswathe.role.ArchivistWitness;
import cn.erindax.brinswathe.role.ArmsDealer;
import cn.erindax.brinswathe.role.AvengerWitness;
import cn.erindax.brinswathe.role.BomberBombs;
import cn.erindax.brinswathe.role.BoneharvesterCorpseManager;
import cn.erindax.brinswathe.role.Conductor;
import cn.erindax.brinswathe.role.Conspirator;
import cn.erindax.brinswathe.role.Copycat;
import cn.erindax.brinswathe.role.Cowboy;
import cn.erindax.brinswathe.role.CowboyDuel;
import cn.erindax.brinswathe.role.Disarm;
import cn.erindax.brinswathe.role.Executioner;
import cn.erindax.brinswathe.role.Farmer;
import cn.erindax.brinswathe.role.Gambler;
import cn.erindax.brinswathe.role.GamblerSettlement;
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
import cn.erindax.brinswathe.role.Nightmare;
import cn.erindax.brinswathe.role.Noisemaker;
import cn.erindax.brinswathe.role.Priest;
import cn.erindax.brinswathe.role.Puppeteer;
import cn.erindax.brinswathe.role.Sniper;
import cn.erindax.brinswathe.role.Spy;
import cn.erindax.brinswathe.role.Stalker;
import cn.erindax.brinswathe.role.StuntDouble;
import cn.erindax.brinswathe.role.StuntDoubleDeathTransfer;
import cn.erindax.brinswathe.role.TerroristExplosion;
import cn.erindax.brinswathe.role.TourGuide;
import cn.erindax.brinswathe.role.TrapperTraps;
import cn.erindax.brinswathe.role.Watchman;
import cn.erindax.brinswathe.role.Zhuimu;
import cn.erindax.brinswathe.voice.ModVoiceChatPlugin;

import dev.doctor4t.wathe.cca.GameRoundEndComponent;
import dev.doctor4t.wathe.cca.GameWorldComponent;
import dev.doctor4t.wathe.cca.PlayerMoodComponent;
import dev.doctor4t.wathe.cca.PlayerPsychoComponent;
import dev.doctor4t.wathe.cca.PlayerShopComponent;
import dev.doctor4t.wathe.api.event.AllowPlayerDeath;
import dev.doctor4t.wathe.api.event.GameEvents;
import dev.doctor4t.wathe.api.event.ShouldDropOnDeath;
import dev.doctor4t.wathe.entity.PlayerBodyEntity;
import dev.doctor4t.wathe.game.GameFunctions;
import dev.doctor4t.wathe.game.GameConstants;
import dev.doctor4t.wathe.client.gui.RoleAnnouncementTexts;
import dev.doctor4t.wathe.index.WatheItems;

import dev.doctor4t.wathe.util.ShopEntry;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.entity.event.v1.ServerEntityWorldChangeEvents;
import net.fabricmc.fabric.api.event.player.UseEntityCallback;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

import org.BsXinQin.kinswathe.component.AbilityPlayerComponent;
import org.BsXinQin.kinswathe.component.GameSafeComponent;
import org.BsXinQin.kinswathe.component.PlayerEffectComponent;
import org.agmas.harpymodloader.events.ResetPlayerEvent;
import org.aussiebox.starexpress.StarryExpress;
import org.aussiebox.starexpress.StarryExpressRoles;
import org.aussiebox.starexpress.item.StarryExpressItems;

import org.jetbrains.annotations.Nullable;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.*;

public class BrinsWathe implements ModInitializer {
	public static final String MOD_ID = "brinswathe";
	public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);
	private static final Map<UUID, Integer> LOW_MOOD_DEATH_TIMERS = new HashMap<>();

	@Override
	public void onInitialize() {
		LOGGER.info("Brin's Wathe initializing");

		ModConfig.initialize();
		IcFlags.load();
		KnifeSkins.load();
		KnifeSkins.scanAndRegister();
		StaminaComponent.loadPersistedOverrides();
		ModItems.init();
		ModEntities.init();
		ModSounds.init();
		ModRoles.init();
		SecretMurder.init();
		IcModifiers.register();

		Muzzler.applyConfig();

		PayloadTypeRegistry.playC2S().register(AbilityC2SPacket.TYPE, AbilityC2SPacket.STREAM_CODEC);
		PayloadTypeRegistry.playC2S().register(
			IllusionistControlC2SPacket.TYPE,
			IllusionistControlC2SPacket.STREAM_CODEC
		);
		PayloadTypeRegistry.playS2C().register(BlindFlashS2CPacket.TYPE, BlindFlashS2CPacket.STREAM_CODEC);
		PayloadTypeRegistry.playS2C().register(ArchivistWitnessS2CPacket.TYPE, ArchivistWitnessS2CPacket.STREAM_CODEC);
		PayloadTypeRegistry.playS2C().register(CowboyShowdownMusicS2CPacket.TYPE, CowboyShowdownMusicS2CPacket.STREAM_CODEC);
		PayloadTypeRegistry.playS2C().register(CowboyDuelHideS2CPacket.TYPE, CowboyDuelHideS2CPacket.STREAM_CODEC);
		PayloadTypeRegistry.playS2C().register(CowboyDuelIdentityS2CPacket.TYPE, CowboyDuelIdentityS2CPacket.STREAM_CODEC);
		PayloadTypeRegistry.playS2C().register(CowboyDuelLookLockS2CPacket.TYPE, CowboyDuelLookLockS2CPacket.STREAM_CODEC);
		PayloadTypeRegistry.playS2C().register(ConfigS2CPacket.TYPE, ConfigS2CPacket.STREAM_CODEC);
		PayloadTypeRegistry.playS2C().register(ResourceReloadS2CPacket.TYPE, ResourceReloadS2CPacket.STREAM_CODEC);
		PayloadTypeRegistry.playC2S().register(RpsActionC2SPacket.TYPE, RpsActionC2SPacket.STREAM_CODEC);
		PayloadTypeRegistry.playS2C().register(RpsStateS2CPacket.TYPE, RpsStateS2CPacket.STREAM_CODEC);
		PayloadTypeRegistry.playC2S().register(InstinctC2SPacket.TYPE, InstinctC2SPacket.STREAM_CODEC);
		PayloadTypeRegistry.playS2C().register(InstinctSnapshotS2CPacket.TYPE, InstinctSnapshotS2CPacket.STREAM_CODEC);
		PayloadTypeRegistry.playS2C().register(KnifeSkinListS2CPacket.TYPE, KnifeSkinListS2CPacket.STREAM_CODEC);
		PayloadTypeRegistry.playC2S().register(SkinUploadC2SPacket.TYPE, SkinUploadC2SPacket.STREAM_CODEC);
		PayloadTypeRegistry.playS2C().register(SkinUploadPromptS2CPacket.TYPE, SkinUploadPromptS2CPacket.STREAM_CODEC);
		PayloadTypeRegistry.playS2C().register(SkinSoundS2CPacket.TYPE, SkinSoundS2CPacket.STREAM_CODEC);
		PayloadTypeRegistry.playS2C().register(IcNightVisionS2CPacket.TYPE, IcNightVisionS2CPacket.STREAM_CODEC);
		PayloadTypeRegistry.playC2S().register(MusicBoxRequestC2SPacket.TYPE, MusicBoxRequestC2SPacket.STREAM_CODEC);
		PayloadTypeRegistry.playC2S().register(MusicUploadStartC2SPacket.TYPE, MusicUploadStartC2SPacket.STREAM_CODEC);
		PayloadTypeRegistry.playC2S().register(MusicUploadChunkC2SPacket.TYPE, MusicUploadChunkC2SPacket.STREAM_CODEC);
		PayloadTypeRegistry.playC2S().register(MusicFetchC2SPacket.TYPE, MusicFetchC2SPacket.STREAM_CODEC);
		PayloadTypeRegistry.playS2C().register(MusicBoxStatusS2CPacket.TYPE, MusicBoxStatusS2CPacket.STREAM_CODEC);
		PayloadTypeRegistry.playS2C().register(MusicUploadAckS2CPacket.TYPE, MusicUploadAckS2CPacket.STREAM_CODEC);
		PayloadTypeRegistry.playS2C().register(MusicPlayS2CPacket.TYPE, MusicPlayS2CPacket.STREAM_CODEC);
		PayloadTypeRegistry.playS2C().register(MusicChunkS2CPacket.TYPE, MusicChunkS2CPacket.STREAM_CODEC);
		PayloadTypeRegistry.playS2C().register(SkinPickOpenS2CPacket.TYPE, SkinPickOpenS2CPacket.STREAM_CODEC);
		PayloadTypeRegistry.playC2S().register(SkinPickChoiceC2SPacket.TYPE, SkinPickChoiceC2SPacket.STREAM_CODEC);
		PayloadTypeRegistry.playS2C().register(SkinPickResultS2CPacket.TYPE, SkinPickResultS2CPacket.STREAM_CODEC);
		PayloadTypeRegistry.playS2C().register(DraftStateS2CPacket.TYPE, DraftStateS2CPacket.STREAM_CODEC);
		PayloadTypeRegistry.playS2C().register(SecretCohortS2CPacket.TYPE, SecretCohortS2CPacket.STREAM_CODEC);
		PayloadTypeRegistry.playS2C().register(WelcomeS2CPacket.TYPE, WelcomeS2CPacket.STREAM_CODEC);
		PayloadTypeRegistry.playC2S().register(DraftChoiceC2SPacket.TYPE, DraftChoiceC2SPacket.STREAM_CODEC);
		PayloadTypeRegistry.playS2C().register(DraftCloseS2CPacket.TYPE, DraftCloseS2CPacket.STREAM_CODEC);
		PayloadTypeRegistry.playC2S().register(BuySlotC2SPacket.TYPE, BuySlotC2SPacket.STREAM_CODEC);
		PayloadTypeRegistry.playC2S().register(ItemSlotsC2SPacket.TYPE, ItemSlotsC2SPacket.STREAM_CODEC);
		PayloadTypeRegistry.playS2C().register(AdminSnapshotS2CPacket.TYPE, AdminSnapshotS2CPacket.STREAM_CODEC);
		PayloadTypeRegistry.playC2S().register(AdminSaveC2SPacket.TYPE, AdminSaveC2SPacket.STREAM_CODEC);
		PayloadTypeRegistry.playC2S().register(AdminActionC2SPacket.TYPE, AdminActionC2SPacket.STREAM_CODEC);
		PayloadTypeRegistry.playC2S().register(SpyGuessC2SPacket.TYPE, SpyGuessC2SPacket.STREAM_CODEC);
		PayloadTypeRegistry.playC2S().register(StatsRequestC2SPacket.TYPE, StatsRequestC2SPacket.STREAM_CODEC);
		PayloadTypeRegistry.playS2C().register(ArmsDealerTradeS2CPacket.TYPE, ArmsDealerTradeS2CPacket.STREAM_CODEC);
		PayloadTypeRegistry.playC2S().register(ArmsDealerBuyC2SPacket.TYPE, ArmsDealerBuyC2SPacket.STREAM_CODEC);
		PayloadTypeRegistry.playS2C().register(TourGuideSpinS2CPacket.TYPE, TourGuideSpinS2CPacket.STREAM_CODEC);
		PayloadTypeRegistry.playS2C().register(StatsSnapshotS2CPacket.TYPE, StatsSnapshotS2CPacket.STREAM_CODEC);
		AbilityDispatcher.registerReceivers();
		VersionCheck.init();
		MatchStatsManager.init();
		MusicBox.init();
		SkinPicks.init();
		Draft.init();
		Punishment.init();
		BuySlots.init();
		AdminPanel.init();
		ArchivistWitness.init();
		Funeral.init();
		Disarm.init();
		ArmsDealer.init();
		TourGuide.init();
		Farmer.init();
		Zhuimu.init();
		registerConfigSync();
		registerCommands();
		ServerLifecycleEvents.SERVER_STARTING.register(server -> {
			CowboyDuel.clear();
			RpsManager.clear();
			RoleRotation.clear();
		});
		ServerLifecycleEvents.SERVER_STARTED.register(server ->
			RoleWeights.apply(server, IcFlags.roleWeights)
		);
		registerIllusionistCleanup();
		registerRoleDeathRules();
		registerBombPassing();
		ShouldDropOnDeath.EVENT.register((stack, player) ->
			stack.is(WatheItems.KEY)
				|| stack.is(BuiltInRegistries.ITEM.get(
					ResourceLocation.fromNamespaceAndPath("noellesroles", "master_key"))));

		GameEvents.ON_FINISH_INITIALIZE.register((world, gameWorld) -> {
			if (world.getServer() != null) {
				RpsManager.abortAll(world.getServer());
			}
			ArrayList<ServerPlayer> recapPlayers = new ArrayList<>();
			for (var player : world.players()) {
				if (!(player instanceof ServerPlayer serverPlayer)) continue;
				recapPlayers.add(serverPlayer);
				String roleId = ModRoles.getRoleId(gameWorld, serverPlayer);
				if (roleId != null) {
					Integer balance = ModConfig.initialBalance(roleId);
					if (balance != null) {
						PlayerShopComponent.KEY.get(serverPlayer).setBalance(balance);
					}
				}
				if (gameWorld.isRole(serverPlayer, StarryExpressRoles.MUZZLER)) {
					ShopEntry.insertStackInFreeSlot(serverPlayer, StarryExpressItems.TAPE.getDefaultInstance());
				}
				if (NoelleAccess.isRole(gameWorld, serverPlayer, NoelleAccess.JESTER_ID)) {
					ShopEntry.insertStackInFreeSlot(serverPlayer, WatheItems.CROWBAR.getDefaultInstance());
				}
				if (NoelleAccess.isRole(gameWorld, serverPlayer, NoelleAccess.CONDUCTOR_ID)
					|| gameWorld.isRole(serverPlayer, ModRoles.ARMS_DEALER)) {
					ShopEntry.insertStackInFreeSlot(serverPlayer, WatheItems.LOCKPICK.getDefaultInstance());
				}
				if (ShopAccess.isThief(gameWorld, serverPlayer) || ShopAccess.isArsonist(gameWorld, serverPlayer)) {
					ShopEntry.insertStackInFreeSlot(serverPlayer, WatheItems.LOCKPICK.getDefaultInstance());
				}
			}
			GamblerSettlement.apply(gameWorld, recapPlayers);
			IcRoundStart.apply(world, gameWorld);
			Conspirator.announce(world, gameWorld);
			RoundRecapComponent recap = RoundRecapComponent.KEY.get(world);
			if (recap != null) recap.snapshotIdentities(recapPlayers);
			GuesserSuspension.begin();
			Draft.roundInitialized();
		});
		GameEvents.ON_GAME_START.register(gameMode -> ModItemCooldowns.schedule());
		GameEvents.ON_GAME_START.register(gameMode -> GuesserSuspension.reset());
		ResetPlayerEvent.EVENT.register(player -> {
			MuzzlerAbilityComponent component = MuzzlerAbilityComponent.KEY.get(player.level());
			if (component != null) component.clearPlayer(player.getUUID());
			IcRoundStart.resetPlayer(player);
			ModVoiceChatPlugin.resetPlayer(player.getUUID());
		});

		ServerTickEvents.START_SERVER_TICK.register(BrinsWathe::onServerTick);
		ServerTickEvents.END_SERVER_TICK.register(RpsManager::holdSelecting);
	}

	private void registerConfigSync() {
		ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> {
			ServerPlayNetworking.send(handler.player, new ConfigS2CPacket(ModConfig.toJson()));
			IcNightVisionS2CPacket.sendTo(handler.player);
			StaminaComponent stamina = StaminaComponent.KEY.get(handler.player);
			if (stamina != null) stamina.applyGlobalOverridesForced();
			CowboyDuel.syncJoiningClient(handler.player);
			KnifeSkins.syncTo(handler.player);
			List<String> announcement = ModConfig.announcement();
			if (!announcement.isEmpty()) {
				handler.player.sendSystemMessage(Component.literal(String.join("\n", announcement)));
			}
		});
	}

	private void registerRoleDeathRules() {
	AllowPlayerDeath.EVENT.register((victim, attacker, deathReason) -> {
		refreshJesterPsychoArmour(victim, deathReason);
		if (CowboyDuel.isActive()) return true;
		if (!Executioner.allowDeath(victim, deathReason)) return false;
		if (StuntDoubleDeathTransfer.tryTransfer(victim, attacker, deathReason)) return false;
		GameWorldComponent gameWorld = GameWorldComponent.KEY.get(victim.level());
		boolean shieldPierced = PuppeteerControlComponent.isSelfDestructKill(attacker, deathReason);
			if (gameWorld.isRole(victim, ModRoles.NIGHTMARE) && attacker != null) {
				NightmareComponent nightmare = NightmareComponent.KEY.get(victim);
				if (nightmare != null && !nightmare.isNightmareHour() && nightmare.isMarked(attacker.getUUID())) return false;
			}
			if (gameWorld.isRole(victim, ModRoles.NIGHTMARE)
				&& !shieldPierced
				&& !GameConstants.DeathReasons.FELL_OUT_OF_TRAIN.equals(deathReason)) {
				NightmareComponent nightmare = NightmareComponent.KEY.get(victim);
				if (nightmare != null && nightmare.consumeShield()) {
					victim.level().playSound(null, victim.blockPosition(), SoundEvents.SHIELD_BLOCK,
						SoundSource.PLAYERS, 1.0F, 1.0F);
					RoundRecapComponent.onShieldBroken(victim, attacker, deathReason);
					return false;
				}
			}
			if (gameWorld.isRole(victim, ModRoles.PENITENT)
				&& !shieldPierced
				&& !GameConstants.DeathReasons.FELL_OUT_OF_TRAIN.equals(deathReason)) {
				PenitentComponent penitent = PenitentComponent.KEY.get(victim);
				if (penitent != null && penitent.consumeShield()) {
					victim.level().playSound(null, victim.blockPosition(), SoundEvents.SHIELD_BLOCK,
						SoundSource.PLAYERS, 1.0F, 1.0F);
					RoundRecapComponent.onShieldBroken(victim, attacker, deathReason);
					return false;
				}
			}
			if (gameWorld.isRole(victim, ModRoles.BONEHARVESTER)
				&& !shieldPierced
				&& !GameConstants.DeathReasons.FELL_OUT_OF_TRAIN.equals(deathReason)) {
				BoneharvesterComponent boneharvester = BoneharvesterComponent.KEY.get(victim);
				if (boneharvester != null && boneharvester.consumeShield()) {
					victim.level().playSound(null, victim.blockPosition(), SoundEvents.SHIELD_BLOCK,
						SoundSource.PLAYERS, 1.0F, 1.0F);
					RoundRecapComponent.onShieldBroken(victim, attacker, deathReason);
					return false;
				}
			}
            if (gameWorld.isRole(victim, ModRoles.ZHANGSHI)
                && !shieldPierced
                && !GameConstants.DeathReasons.FELL_OUT_OF_TRAIN.equals(deathReason)
                && !GameConstants.DeathReasons.POISON.equals(deathReason)) {
                ZhangshiComponent zhangshi = ZhangshiComponent.KEY.get(victim);
                if (zhangshi != null && zhangshi.consumeShield()) {
                    victim.level().playSound(null, victim.blockPosition(), SoundEvents.SHIELD_BLOCK,
                        SoundSource.PLAYERS, 1.0F, 1.0F);
					RoundRecapComponent.onShieldBroken(victim, attacker, deathReason);
                    return false;
                }
            }
            if (gameWorld.isRole(victim, ModRoles.VALENTINA)
                && !shieldPierced
                && (GameConstants.DeathReasons.GUN.equals(deathReason)
                    || GameConstants.DeathReasons.KNIFE.equals(deathReason))) {
                ValentinaComponent valentina = ValentinaComponent.KEY.get(victim);
                if (valentina != null && valentina.consumeEye()) {
                    victim.level().playSound(null, victim.blockPosition(), SoundEvents.SHIELD_BLOCK,
                        SoundSource.PLAYERS, 1.0F, 1.0F);
                    RoundRecapComponent.onShieldBroken(victim, attacker, deathReason);
                    return false;
                }
            }
			if (gameWorld.isRole(victim, ModRoles.BERSERKER)) {
				if (GameConstants.DeathReasons.FELL_OUT_OF_TRAIN.equals(deathReason)) return true;

				BerserkerComponent berserker = BerserkerComponent.KEY.get(victim);
				if (berserker != null && berserker.psychoActive) return false;
				if (attacker != null && gameWorld.isInnocent(attacker)) return false;
			}
			return TerroristExplosion.allowGunDeath(victim, attacker, deathReason);
		});
	}

	private static void refreshJesterPsychoArmour(Player victim, ResourceLocation deathReason) {
		if (GameConstants.DeathReasons.FELL_OUT_OF_TRAIN.equals(deathReason)) return;
		GameWorldComponent gameWorld = GameWorldComponent.KEY.get(victim.level());
		if (!NoelleAccess.isRole(gameWorld, victim, NoelleAccess.JESTER_ID)) return;
		PlayerPsychoComponent psycho = PlayerPsychoComponent.KEY.get(victim);
		if (psycho == null || psycho.getPsychoTicks() <= GameConstants.getInTicks(0, 44)) return;
		psycho.setArmour(Math.max(0, PsychoArmour.calculate(victim) - 1));
	}

	private void registerBombPassing() {
		UseEntityCallback.EVENT.register((player, level, hand, entity, hitResult) -> {
			if (level.isClientSide || hand != InteractionHand.MAIN_HAND || hitResult == null) {
				return InteractionResult.PASS;
			}
			return BomberBombs.tryPassBomb(player, entity);
		});
	}

	private void registerIllusionistCleanup() {
		ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> {
			LOW_MOOD_DEATH_TIMERS.remove(handler.player.getUUID());
			InstinctSnapshots.remove(handler.player.getUUID());
			RpsManager.onDisconnect(handler.player);
			IllusionistComponent component = IllusionistComponent.KEY.get(handler.player);
			if (component != null) component.reset();
			ConspiratorComponent conspirator = ConspiratorComponent.KEY.get(handler.player);
			if (conspirator != null) conspirator.reset();
		});
		ServerEntityWorldChangeEvents.AFTER_PLAYER_CHANGE_WORLD.register((player, origin, destination) -> {
			IllusionistComponent component = IllusionistComponent.KEY.get(player);
			if (component != null) component.reset();
		});
	}

	private static void onServerTick(MinecraftServer server) {
		Pushed.beginTick();
		AfkKickManager.tick(server);
		ModVoiceChatPlugin.tick(server);
		KnifeSkins.tick(server);
		ModItemCooldowns.tick(server);
		InstinctSnapshots.tick(server);
        AvengerWitness.tick(server);
        CowboyDuel.tick(server);
        RpsManager.tick(server);
        BoneharvesterCorpseManager.processDelayedCorpses(server);
        boolean duelActive = CowboyDuel.isActive();
        if (!duelActive) TourGuide.tick(server);
        boolean guideAlive = TourGuide.isAlive(server);
        Set<GameWorldComponent> runningGames = Collections.newSetFromMap(new IdentityHashMap<>());
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            GameWorldComponent gameWorld = GameWorldComponent.KEY.get(player.level());
            if (gameWorld.getGameStatus() != GameWorldComponent.GameStatus.ACTIVE) {
				LOW_MOOD_DEATH_TIMERS.remove(player.getUUID());
				continue;
			}
            runningGames.add(gameWorld);
			if (!duelActive) tickLowMoodDeathTimer(player, guideAlive);

            NightmareComponent nightmareComp = NightmareComponent.KEY.get(player);
            if (nightmareComp != null && gameWorld.isRole(player, ModRoles.NIGHTMARE)) {
                nightmareComp.tickForcedSleepTaskCooldown();
            }

            TrapperComponent trapperComp = TrapperComponent.KEY.get(player);
            if (trapperComp != null
                && (gameWorld.isRole(player, ModRoles.TRAPPER) || !trapperComp.activeTrapEntityIds().isEmpty())) {
                TrapperTraps.checkTrap(player, trapperComp);
            }

            if (gameWorld.isRole(player, ModRoles.WATCHMAN) && server.getTickCount() % 20 == 0) {
                Watchman.stripLeftoverKits(player);
            }
        }

        if (duelActive) return;

        for (GameWorldComponent gameWorld : runningGames) {
            RoundWinners.tickRunningGame(server, gameWorld);
        }

    }

	private static void tickLowMoodDeathTimer(ServerPlayer player, boolean guideAlive) {
		UUID playerId = player.getUUID();
		if (!GameFunctions.isPlayerAliveAndSurvival(player)) {
			LOW_MOOD_DEATH_TIMERS.remove(playerId);
			return;
		}
		PlayerMoodComponent mood = PlayerMoodComponent.KEY.get(player);
		if (mood == null || mood.getMood() > 0.0F) {
			LOW_MOOD_DEATH_TIMERS.remove(playerId);
			return;
		}
		int limitTicks = TourGuide.lowMoodDeathTicks(player, guideAlive);
		int remainingTicks = Math.min(LOW_MOOD_DEATH_TIMERS.getOrDefault(playerId, limitTicks), limitTicks);
		if (remainingTicks <= 1) {
			LOW_MOOD_DEATH_TIMERS.remove(playerId);
			GameFunctions.killPlayer(player, true, null, TourGuide.BREAKDOWN_DEATH_REASON);
			if (!GameFunctions.isPlayerAliveAndSurvival(player)) TourGuide.onBreakdownDeath(player);
			return;
		}
		LOW_MOOD_DEATH_TIMERS.put(playerId, remainingTicks - 1);
	}

    private void registerCommands() {
		CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) -> {
			ConfigCommands.register(dispatcher);
		});
	}

	public static ResourceLocation id(String path) {
		return ResourceLocation.fromNamespaceAndPath(MOD_ID, path);
	}
}
