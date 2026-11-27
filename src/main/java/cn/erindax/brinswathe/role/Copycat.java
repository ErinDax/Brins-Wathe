package cn.erindax.brinswathe.role;

import cn.erindax.brinswathe.BrinsWathe;
import cn.erindax.brinswathe.BuySlots;
import cn.erindax.brinswathe.ModItems;
import cn.erindax.brinswathe.ModRoles;
import cn.erindax.brinswathe.NoelleAccess;
import cn.erindax.brinswathe.Punishment;
import cn.erindax.brinswathe.component.ArchivistComponent;
import cn.erindax.brinswathe.component.BombComponent;
import cn.erindax.brinswathe.component.ConspiratorComponent;
import cn.erindax.brinswathe.component.CopycatComponent;
import cn.erindax.brinswathe.component.FuneralComponent;
import cn.erindax.brinswathe.component.IllusionistComponent;
import cn.erindax.brinswathe.component.MediumComponent;
import cn.erindax.brinswathe.component.MorticianComponent;
import cn.erindax.brinswathe.component.MuzzlerAbilityComponent;
import cn.erindax.brinswathe.component.PuppeteerControlComponent;
import cn.erindax.brinswathe.component.ResurrectedComponent;
import cn.erindax.brinswathe.component.SniperComponent;
import cn.erindax.brinswathe.component.StalkerComponent;
import cn.erindax.brinswathe.component.StuntDoubleComponent;
import cn.erindax.brinswathe.component.TrapperComponent;
import cn.erindax.brinswathe.component.ValentinaComponent;
import cn.erindax.brinswathe.component.ZhangshiComponent;
import cn.erindax.brinswathe.component.ZhuimuComponent;
import cn.erindax.brinswathe.config.ModConfig;
import cn.erindax.brinswathe.config.Tunable;
import cn.erindax.brinswathe.entity.ArchivistSealedCorpse;
import cn.erindax.brinswathe.network.AbilityC2SPacket;
import cn.erindax.brinswathe.voice.ModVoiceChatPlugin;
import dev.doctor4t.wathe.api.Role;
import dev.doctor4t.wathe.api.WatheRoles;
import dev.doctor4t.wathe.cca.GameTimeComponent;
import dev.doctor4t.wathe.cca.GameWorldComponent;
import dev.doctor4t.wathe.cca.PlayerPoisonComponent;
import dev.doctor4t.wathe.cca.PlayerPsychoComponent;
import dev.doctor4t.wathe.entity.PlayerBodyEntity;
import dev.doctor4t.wathe.game.GameFunctions;
import dev.doctor4t.wathe.index.WatheEntities;
import dev.doctor4t.wathe.index.WatheItems;
import dev.doctor4t.wathe.util.ShopEntry;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.BsXinQin.kinswathe.KinsWatheConfig;
import org.BsXinQin.kinswathe.KinsWatheItems;
import org.BsXinQin.kinswathe.KinsWatheRoles;
import org.BsXinQin.kinswathe.component.PlayerEffectComponent;
import org.aussiebox.starexpress.StarryExpressRoles;
import org.jetbrains.annotations.Nullable;

public final class Copycat {
    public static final ResourceLocation RECALLER_ID =
        ResourceLocation.fromNamespaceAndPath("noellesroles", "recaller");
    public static final ResourceLocation DETECTIVE_ID =
        ResourceLocation.fromNamespaceAndPath("kinswathe", "detective");
    public static final ResourceLocation ROBOT_ID =
        ResourceLocation.fromNamespaceAndPath("kinswathe", "robot");
    public static final ResourceLocation BELLRINGER_ID =
        ResourceLocation.fromNamespaceAndPath("kinswathe", "bellringer");
    public static final ResourceLocation CLEANER_ID =
        ResourceLocation.fromNamespaceAndPath("kinswathe", "cleaner");
    public static final ResourceLocation HUNTER_ID =
        ResourceLocation.fromNamespaceAndPath("kinswathe", "hunter");
    public static final ResourceLocation JUDGE_ID =
        ResourceLocation.fromNamespaceAndPath("kinswathe", "judge");
    public static final ResourceLocation BODYMAKER_ID =
        ResourceLocation.fromNamespaceAndPath("kinswathe", "bodymaker");

    private static final Set<ResourceLocation> COPYABLE_ROLES = Set.of(
        WatheRoles.VIGILANTE.identifier(),
        ModRoles.ARCHIVIST.identifier(),
        ModRoles.WATCHMAN.identifier(),
        ModRoles.MEDIUM.identifier(),
        ModRoles.STALKER.identifier(),
        ModRoles.INSPECTOR.identifier(),
        ModRoles.ZHUIMU.identifier(),
        ModRoles.VALENTINA.identifier(),
        ModRoles.PRIEST.identifier(),
        ModRoles.STUNT_DOUBLE.identifier(),
        ModRoles.COWBOY.identifier(),
        ModRoles.CONSPIRATOR.identifier(),
        ModRoles.GRAPPLER.identifier(),
        ModRoles.HALF_SPIRIT.identifier(),
        ModRoles.ZHANGSHI.identifier(),
        ModRoles.TRAPPER.identifier(),
        ModRoles.SNIPER.identifier(),
        ModRoles.ILLUSIONIST.identifier(),
        ModRoles.MORTICIAN.identifier(),
        ModRoles.PUPPETEER.identifier(),
        ModRoles.ICE_MAGE.identifier(),
        ModRoles.LAODA.identifier(),
        NoelleAccess.CONDUCTOR_ID,
        NoelleAccess.NOISEMAKER_ID,
        RECALLER_ID,
        StarryExpressRoles.MUZZLER.identifier(),
        DETECTIVE_ID,
        ROBOT_ID,
        BELLRINGER_ID,
        CLEANER_ID,
        HUNTER_ID,
        JUDGE_ID,
        BODYMAKER_ID
    );

    private static UUID sacrificing;

    private Copycat() {
    }

    public static boolean isSacrificing(Player player) {
        return sacrificing != null && sacrificing.equals(player.getUUID());
    }

    public static boolean isCopyable(@Nullable Role role) {
        return role != null && COPYABLE_ROLES.contains(role.identifier());
    }

    public static boolean usesInventorySelection(@Nullable ResourceLocation roleId, Player player) {
        if (roleId == null) return false;
        if (ModRoles.PUPPETEER.identifier().equals(roleId)) {
            PuppeteerControlComponent puppeteer = PuppeteerControlComponent.KEY.get(player);
            return puppeteer != null && !puppeteer.isControlling() && !puppeteer.storedPuppets.isEmpty();
        }
        return ModRoles.STUNT_DOUBLE.identifier().equals(roleId)
            || ModRoles.CONSPIRATOR.identifier().equals(roleId)
            || ModRoles.MORTICIAN.identifier().equals(roleId)
            || ModRoles.COWBOY.identifier().equals(roleId)
            || JUDGE_ID.equals(roleId)
            || BODYMAKER_ID.equals(roleId);
    }

    public static Component roleName(Role role) {
        ResourceLocation id = role.identifier();
        return Component.translatableWithFallback(
            "announcement.role." + id.getNamespace() + "." + id.getPath(),
            id.getPath()
        );
    }

    public static void handleLearn(ServerPlayer player, GameWorldComponent gameWorld, AbilityC2SPacket payload) {
        if (!gameWorld.isRole(player, ModRoles.COPYCAT) || !GameFunctions.isPlayerAliveAndSurvival(player)) return;
        if (gameWorld.getGameStatus() != GameWorldComponent.GameStatus.ACTIVE) return;
        CopycatComponent comp = CopycatComponent.KEY.get(player);
        if (comp == null || comp.cooldownTicks() > 0 || comp.hasCopiedSkill()) return;
        if (payload.targetId() == null) return;

        ServerPlayer target = player.server.getPlayerList().getPlayer(payload.targetId());
        if (target == null || target == player || target.level() != player.level()) return;
        if (!GameFunctions.isPlayerAliveAndSurvival(target) || MorticianComponent.isDisguisedPlayer(target)) return;
        if (!canSeeTarget(player, target, Tunable.COPYCAT_LEARN_RANGE.doubleValue())) return;

        Role targetRole = gameWorld.getRole(target);
        if (!isCopyable(targetRole)) {
            player.displayClientMessage(Component.translatable("message.brinswathe.copycat.no_skill"), true);
            return;
        }

        comp.learn(targetRole.identifier());
        player.playNotifySound(SoundEvents.ENCHANTMENT_TABLE_USE, SoundSource.PLAYERS, 0.9F, 1.25F);
        player.displayClientMessage(
            Component.translatable("message.brinswathe.copycat.learned", roleName(targetRole))
                .withColor(ModRoles.COPYCAT.color()),
            true
        );
    }

    public static void handleUse(ServerPlayer player, GameWorldComponent gameWorld, AbilityC2SPacket payload) {
        if (!gameWorld.isRole(player, ModRoles.COPYCAT) || !GameFunctions.isPlayerAliveAndSurvival(player)) return;
        if (gameWorld.getGameStatus() != GameWorldComponent.GameStatus.ACTIVE) return;
        CopycatComponent comp = CopycatComponent.KEY.get(player);
        if (comp == null || !comp.hasCopiedSkill()) return;
        ResourceLocation roleId = comp.copiedRoleLocation();
        if (roleId == null) return;

        if (ModRoles.ILLUSIONIST.identifier().equals(roleId)) {
            IllusionistComponent illusionist = IllusionistComponent.KEY.get(player);
            if (illusionist == null) return;
            if (!illusionist.cloneEntityIds.isEmpty()) {
                illusionist.setControlledClone(payload.targetId());
                return;
            }
            illusionist.spawnClones();
            player.level().playSound(
                null,
                player.blockPosition(),
                SoundEvents.ILLUSIONER_MIRROR_MOVE,
                SoundSource.PLAYERS,
                1.0F,
                1.0F
            );
            comp.markAwaitingFinish();
            return;
        }

        if (ModRoles.PUPPETEER.identifier().equals(roleId)) {
            PuppeteerControlComponent puppeteer = PuppeteerControlComponent.KEY.get(player);
            if (puppeteer == null) return;
            if (puppeteer.isControlling()) {
                puppeteer.returnToBody(player);
                puppeteer.reset();
                comp.finishCopiedSkill();
                return;
            }
            if (!puppeteer.storedPuppets.isEmpty()) {
                if (payload.targetId() == null) return;
                if (!puppeteer.summonPuppet(player, payload.targetId())) return;
                player.playNotifySound(SoundEvents.EVOKER_CAST_SPELL, SoundSource.PLAYERS, 1.0F, 0.5F);
                comp.markAwaitingFinish();
                return;
            }
            if (payload.targetId() == null) return;
            Entity targetEntity = player.serverLevel().getEntity(payload.targetId());
            if (!(targetEntity instanceof PlayerBodyEntity body)) return;
            if (PuppeteerControlComponent.isPuppetModel(body) || IllusionistComponent.isIllusionModel(body)) return;
            if (((ArchivistSealedCorpse) body).brin$isArchivistSealed()) return;
            if (player.distanceToSqr(body) > 64.0D) return;
            boolean disguise = MorticianComponent.isDisguiseBody(body);
            if (!puppeteer.craftPuppet(body)) return;
            puppeteer.craftCooldownTicks = 0;
            puppeteer.sync();
            if (disguise) MorticianComponent.onTeammateOperated(body, true);
            player.playNotifySound(SoundEvents.EVOKER_PREPARE_ATTACK, SoundSource.PLAYERS, 1.0F, 0.8F);
            return;
        }

        if (ModRoles.SNIPER.identifier().equals(roleId)) {
            SniperComponent sniper = SniperComponent.KEY.get(player);
            if (sniper == null) return;
            if (sniper.isAiming()) {
                sniper.fire(player.getEyePosition(), player.getLookAngle());
                player.level().playSound(
                    null,
                    player.blockPosition(),
                    SoundEvents.CROSSBOW_SHOOT,
                    SoundSource.PLAYERS,
                    2.0F,
                    0.55F
                );
                comp.finishCopiedSkill();
                return;
            }
            sniper.startAiming();
            player.playNotifySound(SoundEvents.SPYGLASS_USE, SoundSource.PLAYERS, 1.0F, 1.0F);
            return;
        }

        if (RECALLER_ID.equals(roleId)) {
            if (!comp.isRecallMarked()) {
                comp.markRecallPosition(player.getX(), player.getY(), player.getZ());
                player.playNotifySound(SoundEvents.ENDERMAN_TELEPORT, SoundSource.PLAYERS, 0.6F, 1.4F);
                player.displayClientMessage(Component.translatable("message.brinswathe.copycat.recall_marked"), true);
                return;
            }
            player.connection.teleport(
                comp.recallX(),
                comp.recallY(),
                comp.recallZ(),
                player.getYRot(),
                player.getXRot()
            );
            player.setDeltaMovement(Vec3.ZERO);
            player.level().playSound(
                null,
                player.blockPosition(),
                SoundEvents.ENDERMAN_TELEPORT,
                SoundSource.PLAYERS,
                1.0F,
                1.0F
            );
            comp.finishCopiedSkill();
            return;
        }

        if (ModRoles.STALKER.identifier().equals(roleId)) {
            StalkerComponent stalker = StalkerComponent.KEY.get(player);
            if (stalker == null) return;
            if (!stalker.copiedMineGranted()) {
                BuySlots.beginPurchase(player);
                try {
                    if (!ShopEntry.insertStackInFreeSlot(player, ModItems.CAMERA_MINE.getDefaultInstance())) return;
                } finally {
                    BuySlots.endPurchase();
                }
                stalker.markCopiedMineGranted();
                player.playNotifySound(SoundEvents.EXPERIENCE_ORB_PICKUP, SoundSource.PLAYERS, 1.0F, 1.1F);
                return;
            }
            if (stalker.hasActiveCamera()) {
                if (StalkerComponent.toggleMonitoring(player)) {
                    comp.markAwaitingFinish();
                }
            } else {
                StalkerComponent.toggleMonitoring(player);
            }
            return;
        }

        if (comp.isAwaitingFinish()) return;

        if (ModRoles.MORTICIAN.identifier().equals(roleId)) {
            if (payload.targetId() == null || !player.onGround()) return;
            MorticianComponent mortician = MorticianComponent.KEY.get(player);
            if (mortician == null || mortician.isDisguised()) return;
            ServerPlayer target = player.server.getPlayerList().getPlayer(payload.targetId());
            if (target == null || !mortician.startDisguise(player, target.getUUID())) return;
            comp.markAwaitingFinish();
            return;
        }

        if (ModRoles.MEDIUM.identifier().equals(roleId)) {
            MediumComponent medium = MediumComponent.KEY.get(player);
            ConspiratorComponent conspirator = ConspiratorComponent.KEY.get(player);
            if (medium == null || (conspirator != null && conspirator.isInTemporaryChannel())) return;
            if (!medium.startChannelling(ModConfig.skillDurationSeconds("medium"))) return;
            player.playNotifySound(SoundEvents.SOUL_ESCAPE.value(), SoundSource.PLAYERS, 1.0F, 0.8F);
            comp.markAwaitingFinish();
            return;
        }

        if (StarryExpressRoles.MUZZLER.identifier().equals(roleId)) {
            MuzzlerAbilityComponent muzzler = MuzzlerAbilityComponent.KEY.get(player.level());
            if (muzzler == null || muzzler.ticksOf(player) > 0) return;
            muzzler.activate(player.getUUID(), Tunable.MUZZLER_SILENCE_DURATION_SECONDS.ticks());
            comp.markAwaitingFinish();
            return;
        }

        if (executeInstantCopiedSkill(player, gameWorld, roleId, payload.targetId())) {
            comp.finishCopiedSkill();
        }
    }

    private static boolean executeInstantCopiedSkill(
        ServerPlayer player,
        GameWorldComponent gameWorld,
        ResourceLocation roleId,
        @Nullable UUID targetId
    ) {
        if (WatheRoles.VIGILANTE.identifier().equals(roleId) || DETECTIVE_ID.equals(roleId)) {
            if (targetId == null) return false;
            ServerPlayer target = player.server.getPlayerList().getPlayer(targetId);
            if (target == null || target == player || !GameFunctions.isPlayerAliveAndSurvival(target)) return false;
            double maxRange = WatheRoles.VIGILANTE.identifier().equals(roleId)
                ? Tunable.VIGILANTE_DETECT_RANGE.doubleValue()
                : 3.0D;
            if (target.distanceTo(player) > maxRange) return false;
            Role targetRole = gameWorld.getRole(target);
            if (targetRole == null) return false;
            if (targetRole.isInnocent() || ModRoles.SPY.equals(targetRole)) {
                player.displayClientMessage(
                    Component.translatable("tip.kinswathe.detective.innocent", target.getName().getString())
                        .withColor(WatheRoles.CIVILIAN.color()),
                    true
                );
                player.playNotifySound(SoundEvents.VILLAGER_YES, SoundSource.PLAYERS, 1.0F, 1.0F);
            } else {
                player.displayClientMessage(
                    Component.translatable("tip.kinswathe.detective.notinnocent", target.getName().getString())
                        .withColor(WatheRoles.KILLER.color()),
                    true
                );
                player.playNotifySound(SoundEvents.VILLAGER_NO, SoundSource.PLAYERS, 1.0F, 1.0F);
            }
            return true;
        }

        if (ModRoles.ARCHIVIST.identifier().equals(roleId)) {
            if (targetId == null) return false;
            Entity entity = player.serverLevel().getEntity(targetId);
            if (!(entity instanceof PlayerBodyEntity body) || player.distanceToSqr(body) > 64.0D) return false;
            if (((ArchivistSealedCorpse) body).brin$isArchivistSealed()) return false;
            ((ArchivistSealedCorpse) body).brin$setArchivistSealed(true);
            ArchivistComponent archivist = ArchivistComponent.KEY.get(player);
            if (archivist != null) {
                archivist.sealedCorpses.add(body.getUUID());
                archivist.sync();
            }
            player.level().playSound(
                null,
                player.blockPosition(),
                SoundEvents.ENCHANTMENT_TABLE_USE,
                SoundSource.PLAYERS,
                1.0F,
                1.5F
            );
            return true;
        }

        if (ModRoles.WATCHMAN.identifier().equals(roleId)) {
            ServerPlayer target = null;
            if (targetId != null) {
                ServerPlayer aimed = player.server.getPlayerList().getPlayer(targetId);
                if (aimed != null && aimed.level() == player.level() && WatchmanRescue.canRescue(aimed)) {
                    target = aimed;
                }
            }
            if (target == null && WatchmanRescue.canRescue(player)) target = player;
            if (target == null) return false;
            TrapperComponent trappedBy = WatchmanRescue.trapperOf(target);
            BombComponent bomb = BombComponent.KEY.get(target);
            boolean hasBomb = WatchmanRescue.hasBombToDefuse(target);
            boolean leftoverStun = trappedBy == null && WatchmanRescue.hasLeftoverStun(target);
            if (trappedBy == null && !hasBomb && !leftoverStun) return false;
            boolean rescued = trappedBy != null && trappedBy.rescuePlayer(target.getUUID());
            if (hasBomb) bomb.reset();
            if (leftoverStun) BomberBombs.releaseStun(target);
            if (!rescued && !hasBomb && !leftoverStun) return false;
            player.playSound(SoundEvents.EXPERIENCE_ORB_PICKUP, 1.0F, 1.25F);
            return true;
        }

        if (ModRoles.INSPECTOR.identifier().equals(roleId)) {
            Disarm.start(player.serverLevel(), ModConfig.skillDurationSeconds("inspector"));
            return true;
        }

        if (ModRoles.ZHUIMU.identifier().equals(roleId)) {
            ZhuimuComponent zhuimu = ZhuimuComponent.KEY.get(player);
            if (zhuimu == null) return false;
            boolean freeHotbar = false;
            for (int slot = 0; slot < Inventory.getSelectionSize(); slot++) {
                if (player.getInventory().getItem(slot).isEmpty()) {
                    freeHotbar = true;
                    break;
                }
            }
            if (!freeHotbar) {
                player.displayClientMessage(Component.translatable("message.brinswathe.zhuimu.hotbar_full"), true);
                return false;
            }
            BuySlots.beginPurchase(player);
            try {
                if (!ShopEntry.insertStackInFreeSlot(player, ModItems.ZHUIMU_BOAT.getDefaultInstance())) return false;
            } finally {
                BuySlots.endPurchase();
            }
            player.playNotifySound(SoundEvents.EXPERIENCE_ORB_PICKUP, SoundSource.PLAYERS, 1.0F, 1.0F);
            return true;
        }

        if (ModRoles.VALENTINA.identifier().equals(roleId)) {
            ValentinaComponent valentina = ValentinaComponent.KEY.get(player);
            if (valentina == null) return false;
            valentina.activateCopiedInstinct(Math.max(1, ModConfig.skillDurationSeconds("valentina")) * 20);
            player.playNotifySound(SoundEvents.ENDER_EYE_LAUNCH, SoundSource.PLAYERS, 1.0F, 1.0F);
            return true;
        }

        if (ModRoles.PRIEST.identifier().equals(roleId)) {
            return executeCopiedPriestRevive(player, gameWorld, targetId);
        }

        if (ModRoles.STUNT_DOUBLE.identifier().equals(roleId)) {
            if (targetId == null) return false;
            ServerPlayer target = player.server.getPlayerList().getPlayer(targetId);
            if (target == null || target == player || !GameFunctions.isPlayerAliveAndSurvival(target)) return false;
            StuntDoubleComponent sd = StuntDoubleComponent.KEY.get(player);
            if (sd == null) return false;
            sd.startMimic(target.getUUID());
            player.level().playSound(
                null,
                player.blockPosition(),
                SoundEvents.ILLUSIONER_MIRROR_MOVE,
                SoundSource.PLAYERS,
                1.0F,
                1.0F
            );
            return true;
        }

        if (ModRoles.COWBOY.identifier().equals(roleId)) {
            if (targetId == null || CowboyDuel.isActive()) return false;
            ServerPlayer target = player.server.getPlayerList().getPlayer(targetId);
            if (target == null || target == player || target.level() != player.level()) return false;
            if (!GameFunctions.isPlayerAliveAndSurvival(target)) return false;
            BlockPos posA = ModConfig.cowboyArenaA();
            BlockPos posB = ModConfig.cowboyArenaB();
            BlockPos posSpec = ModConfig.cowboyArenaSpectator();
            if (posA == null || posB == null || posSpec == null) {
                player.displayClientMessage(Component.translatable("message.brinswathe.cowboy.arena_unset"), false);
                return false;
            }
            CowboyDuel.start(player, target, posA, posB, posSpec);
            return true;
        }

        if (ModRoles.CONSPIRATOR.identifier().equals(roleId)) {
            if (targetId == null) return false;
            ServerPlayer target = player.server.getPlayerList().getPlayer(targetId);
            if (target == null || target == player || !GameFunctions.isPlayerAliveAndSurvival(target)) return false;
            int ticks = Math.max(1, ModConfig.skillDurationSeconds("conspirator")) * 20;
            if (!ModVoiceChatPlugin.startTemporaryChannel(player, target, ticks)) return false;
            player.playNotifySound(SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 1.0F, 1.0F);
            target.playNotifySound(SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 1.0F, 1.0F);
            return true;
        }

        if (ModRoles.GRAPPLER.identifier().equals(roleId)) {
            if (targetId == null) return false;
            ServerPlayer target = player.server.getPlayerList().getPlayer(targetId);
            if (!Grappler.canHook(player, target)) return false;
            Grappler.hook(player, target);
            return true;
        }

        if (ModRoles.HALF_SPIRIT.identifier().equals(roleId)) {
            Vec3 landing = HalfSpirit.findLanding(player);
            if (landing == null) return false;
            HalfSpirit.phase(player, landing);
            return true;
        }

        if (ModRoles.ZHANGSHI.identifier().equals(roleId)) {
            ZhangshiComponent zhangshi = ZhangshiComponent.KEY.get(player);
            if (zhangshi == null || !zhangshi.activateNormal()) return false;
            player.playNotifySound(SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 1.0F, 1.0F);
            return true;
        }

        if (ModRoles.TRAPPER.identifier().equals(roleId)) {
            return TrapperTraps.place(player, true);
        }

        if (ModRoles.ICE_MAGE.identifier().equals(roleId)) {
            return IceMage.castGlobalSleepTask(player, gameWorld);
        }

        if (ModRoles.LAODA.identifier().equals(roleId)) {
            if (targetId == null) return false;
            ServerPlayer target = player.server.getPlayerList().getPlayer(targetId);
            return target != null && Laoda.executeCopiedElbow(player, target);
        }

        if (NoelleAccess.CONDUCTOR_ID.equals(roleId)) {
            if (!NoelleAccess.addBartenderArmor(player)) return false;
            player.playNotifySound(SoundEvents.ARMOR_EQUIP_IRON.value(), SoundSource.PLAYERS, 1.0F, 1.0F);
            return true;
        }

        if (NoelleAccess.NOISEMAKER_ID.equals(roleId)) {
            if (targetId == null) return false;
            ServerPlayer target = player.server.getPlayerList().getPlayer(targetId);
            if (target == null || target == player || !GameFunctions.isPlayerAliveAndSurvival(target)) return false;
            int glowTicks = Tunable.NOISEMAKER_SHOUT_GLOW_SECONDS.ticks();
            if (glowTicks > 0) {
                player.addEffect(new MobEffectInstance(MobEffects.GLOWING, glowTicks, 0, false, false));
                target.addEffect(new MobEffectInstance(MobEffects.GLOWING, glowTicks, 0, false, false));
            }
            player.playNotifySound(SoundEvents.BELL_BLOCK, SoundSource.PLAYERS, 1.0F, 1.2F);
            return true;
        }

        if (ROBOT_ID.equals(roleId)) {
            int seconds = Math.max(1, KinsWatheConfig.HANDLER.instance().RobotAbilityDuration);
            player.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, seconds * 20, 0, false, false, true));
            player.playNotifySound(SoundEvents.IRON_GOLEM_HURT, SoundSource.PLAYERS, 1.0F, 1.0F);
            return true;
        }

        if (BELLRINGER_ID.equals(roleId)) {
            GameTimeComponent time = GameTimeComponent.KEY.get(player.level());
            time.setTime(Math.max(0, time.getTime() - 1200));
            player.playNotifySound(SoundEvents.BELL_BLOCK, SoundSource.PLAYERS, 1.0F, 1.0F);
            return true;
        }

        if (CLEANER_ID.equals(roleId)) {
            player.server.getCommands().performPrefixedCommand(
                player.server.createCommandSourceStack().withSuppressedOutput(),
                "kill @e[type=item]"
            );
            player.playNotifySound(SoundEvents.ENDER_DRAGON_FLAP, SoundSource.PLAYERS, 1.0F, 1.0F);
            return true;
        }

        if (HUNTER_ID.equals(roleId)) {
            player.getCooldowns().removeCooldown(WatheItems.KNIFE);
            player.getCooldowns().removeCooldown(KinsWatheItems.HUNTING_KNIFE);
            player.playNotifySound(SoundEvents.GRINDSTONE_USE, SoundSource.PLAYERS, 1.0F, 1.0F);
            return true;
        }

        if (JUDGE_ID.equals(roleId)) {
            if (targetId == null) return false;
            ServerPlayer target = player.server.getPlayerList().getPlayer(targetId);
            if (target == null || target == player || !GameFunctions.isPlayerAliveAndSurvival(target)) return false;
            int glowSeconds = Math.max(1, KinsWatheConfig.HANDLER.instance().JudgeAbilityGlowing);
            target.addEffect(new MobEffectInstance(MobEffects.GLOWING, glowSeconds * 20, 0, false, true, true));
            target.displayClientMessage(
                Component.translatable("tip.kinswathe.judge.notification").withColor(KinsWatheRoles.JUDGE.color()),
                true
            );
            LightningBolt bolt = new LightningBolt(EntityType.LIGHTNING_BOLT, target.level());
            bolt.moveTo(target.position());
            bolt.setVisualOnly(true);
            target.level().addFreshEntity(bolt);
            player.playNotifySound(SoundEvents.LIGHTNING_BOLT_IMPACT, SoundSource.PLAYERS, 1.0F, 1.0F);
            return true;
        }

        if (BODYMAKER_ID.equals(roleId)) {
            UUID skinUuid = targetId != null ? targetId : player.getUUID();
            PlayerBodyEntity body = WatheEntities.PLAYER_BODY.create(player.level());
            if (body == null) return false;
            ((ArchivistSealedCorpse) body).brin$setBodymakerForged(true);
            body.setPlayerUuid(skinUuid);
            Vec3 ahead = player.position().add(player.getLookAngle().normalize());
            body.moveTo(ahead.x, player.getY(), ahead.z, player.getYRot(), 0.0F);
            body.setYRot(player.getYRot());
            body.setYHeadRot(player.getYRot());
            if (!player.level().addFreshEntity(body)) return false;
            player.playNotifySound(SoundEvents.SLIME_SQUISH, SoundSource.PLAYERS, 1.0F, 0.8F);
            return true;
        }

        return false;
    }

    private static boolean executeCopiedPriestRevive(
        ServerPlayer player,
        GameWorldComponent gameWorld,
        @Nullable UUID targetId
    ) {
        if (targetId == null) return false;
        Entity entity = player.serverLevel().getEntity(targetId);
        PlayerBodyEntity body = MorticianComponent.resolveTargetBody(entity);
        if (body == null) return false;
        double limit = Tunable.PRIEST_REVIVE_RANGE.doubleValue() + 0.75D;
        if (player.getEyePosition().distanceToSqr(body.getBoundingBox().getCenter()) > limit * limit) return false;
        if (!Priest.isIntactRealCorpse(body)) {
            player.displayClientMessage(Component.translatable("message.brinswathe.priest.invalid_corpse"), true);
            return false;
        }
        ServerPlayer target = player.server.getPlayerList().getPlayer(body.getPlayerUuid());
        if (target == null || target == player || target.level() != player.level()
            || !target.isSpectator() || gameWorld.getRole(target) == null) {
            player.displayClientMessage(Component.translatable("message.brinswathe.priest.invalid_corpse"), true);
            return false;
        }
        long deathGameTime = ((ArchivistSealedCorpse) body).brin$getDeathGameTime();
        long ageTicks = Math.max(body.tickCount, body.level().getGameTime() - deathGameTime);
        if (ageTicks > Tunable.PRIEST_MAX_DEATH_SECONDS.ticks()) {
            player.displayClientMessage(
                Component.translatable(
                    "message.brinswathe.priest.expired",
                    Tunable.PRIEST_MAX_DEATH_SECONDS.text()
                ),
                true
            );
            return false;
        }
        if (body.getVehicle() instanceof Player carrier) {
            FuneralComponent carrierFuneral = FuneralComponent.KEY.get(carrier);
            if (carrierFuneral != null) carrierFuneral.putDown();
        }
        FuneralComponent casterFuneral = FuneralComponent.KEY.get(player);
        if (casterFuneral != null) casterFuneral.putDown();
        Vec3 revivePos = body.position();
        float reviveYaw = body.getYRot();
        body.discard();
        BoneharvesterCorpseManager.delayedCorpseAppearances.remove(target.getUUID());

        if (target.isPassenger()) target.stopRiding();
        target.setCamera(target);
        target.setGameMode(GameType.ADVENTURE);
        target.connection.teleport(revivePos.x, revivePos.y, revivePos.z, reviveYaw, 0.0F);
        target.setDeltaMovement(Vec3.ZERO);
        PlayerPoisonComponent poison = PlayerPoisonComponent.KEY.get(target);
        if (poison != null) poison.reset();
        PlayerEffectComponent effect = PlayerEffectComponent.KEY.get(target);
        if (effect != null && effect.stunTicks > 0) effect.reset();
        ResurrectedComponent resurrected = ResurrectedComponent.KEY.get(target);
        if (resurrected != null && resurrected.isResurrected) resurrected.reset();
        Punishment.cancel(target.getUUID());
        MediumComponent medium = MediumComponent.KEY.get(target);
        if (medium != null) medium.reset();
        MediumComponent.resetTrainPlayer(target.getUUID());

        if (player.isPassenger()) player.stopRiding();
        if (player.isSleeping()) player.stopSleeping();
        PlayerPsychoComponent psycho = PlayerPsychoComponent.KEY.get(player);
        if (psycho != null && psycho.getPsychoTicks() > 0) psycho.stopPsycho();
        sacrificing = player.getUUID();
        try {
            GameFunctions.killPlayer(player, true, null, Priest.SACRIFICE_DEATH_REASON);
        } finally {
            sacrificing = null;
        }
        player.playNotifySound(SoundEvents.TOTEM_USE, SoundSource.PLAYERS, 0.7F, 1.2F);
        target.playNotifySound(SoundEvents.TOTEM_USE, SoundSource.PLAYERS, 0.7F, 1.2F);
        target.displayClientMessage(
            Component.translatable("message.brinswathe.priest.revived").withColor(ModRoles.PRIEST.color()),
            true
        );
        return true;
    }

    public static boolean canSeeTarget(Player viewer, Player target, double range) {
        if (viewer.level() != target.level()) return false;
        Vec3 eye = viewer.getEyePosition();
        AABB box = target.getBoundingBox().inflate(0.25D);
        if (box.contains(eye)) return true;
        Vec3 end = eye.add(viewer.getLookAngle().scale(range + 0.75D));
        Vec3 point = box.clip(eye, end).orElseGet(() -> box.getCenter());
        if (eye.distanceToSqr(point) > (range + 0.75D) * (range + 0.75D)) return false;
        HitResult blockHit = viewer.level().clip(new ClipContext(
            eye,
            point,
            ClipContext.Block.COLLIDER,
            ClipContext.Fluid.NONE,
            viewer
        ));
        return blockHit.getType() == HitResult.Type.MISS
            || eye.distanceToSqr(blockHit.getLocation()) + 1.0E-4D >= eye.distanceToSqr(point);
    }
}
