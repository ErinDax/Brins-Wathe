package cn.erindax.brinswathe.component;

import cn.erindax.brinswathe.modifier.IcModifiers;
import cn.erindax.brinswathe.registry.ModModifiers;
import cn.erindax.brinswathe.registry.ModRoles;
import cn.erindax.brinswathe.config.Tunable;
import cn.erindax.brinswathe.role.CowboyDuel;
import dev.doctor4t.wathe.cca.GameWorldComponent;
import dev.doctor4t.wathe.game.GameConstants;
import dev.doctor4t.wathe.game.GameFunctions;
import java.util.List;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import org.agmas.harpymodloader.component.WorldModifierComponent;
import org.agmas.harpymodloader.events.ModifierAssigned;
import org.agmas.harpymodloader.modifiers.Modifier;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.ladysnake.cca.api.v3.component.ComponentKey;
import org.ladysnake.cca.api.v3.component.ComponentRegistry;
import org.ladysnake.cca.api.v3.component.sync.AutoSyncedComponent;
import org.ladysnake.cca.api.v3.component.tick.ClientTickingComponent;
import org.ladysnake.cca.api.v3.component.tick.ServerTickingComponent;

public class LiangziComponent implements AutoSyncedComponent, ServerTickingComponent, ClientTickingComponent {
    public static final ComponentKey<LiangziComponent> KEY = ComponentRegistry.getOrCreate(
        ResourceLocation.fromNamespaceAndPath("brinswathe", "liangzi"),
        LiangziComponent.class
    );

    private static final float BASE_WIDTH_PX = 9.6F;
    private static final int MAX_WIDTH_STEPS = 250;
    private static final ResourceLocation VOODOO_DEATH =
        ResourceLocation.fromNamespaceAndPath("noellesroles", "voodoo");

    private final Player player;
    private int widthSteps;
    private boolean immunityUsed;
    private int appliedClientSteps;

    public LiangziComponent(Player player) {
        this.player = player;
    }

    public int widthSteps() {
        return this.widthSteps;
    }

    public int effectiveWidthSteps() {
        GameWorldComponent game = GameWorldComponent.KEY.get(this.player.level());
        if (game == null
            || !game.isRunning()
            || !game.isRole(this.player, ModRoles.LIANGZI)
            || !GameFunctions.isPlayerAliveAndSurvival(this.player)) {
            return 0;
        }
        return this.widthSteps;
    }

    public double extraWidthPx() {
        return this.effectiveWidthSteps() * Tunable.LIANGZI_WIDTH_STEP_PX.doubleValue();
    }

    public boolean isImmunityUsed() {
        return this.immunityUsed;
    }

    public double immunityChance() {
        if (this.immunityUsed) return 0.0D;
        double base = Tunable.LIANGZI_BASE_IMMUNITY_CHANCE.doubleValue();
        double bonus = this.effectiveWidthSteps() * Tunable.LIANGZI_IMMUNITY_PER_STEP.doubleValue();
        double max = Tunable.LIANGZI_MAX_IMMUNITY_CHANCE.doubleValue();
        return Mth.clamp(base + bonus, 0.0D, Math.max(base, max));
    }

    public int immunityPercent() {
        return (int) Math.round(this.immunityChance() * 100.0D);
    }

    public static float widthScale(Player player) {
        LiangziComponent comp = KEY.get(player);
        if (comp == null) return 1.0F;
        double extraPx = comp.extraWidthPx();
        if (extraPx <= 0.0D) return 1.0F;
        return (float) ((BASE_WIDTH_PX + extraPx) / BASE_WIDTH_PX);
    }

    public static void onEatFood(Player player) {
        if (player.level().isClientSide || !GameFunctions.isPlayerAliveAndSurvival(player)) return;
        if (player.isShiftKeyDown()) return;
        GameWorldComponent game = GameWorldComponent.KEY.get(player.level());
        if (game == null || !game.isRunning() || !game.isRole(player, ModRoles.LIANGZI)) return;
        LiangziComponent comp = KEY.get(player);
        if (comp == null || comp.widthSteps >= MAX_WIDTH_STEPS) return;
        comp.widthSteps++;
        player.refreshDimensions();
        comp.sync();
    }

    public static void grantForcedModifiers(Player player) {
        WorldModifierComponent modifiers = WorldModifierComponent.KEY.get(player.level());
        if (modifiers == null) return;
        grantModifier(modifiers, player, IcModifiers.findRegistered(ModModifiers.BOTTOMLESS));
        grantModifier(modifiers, player, IcModifiers.findRegistered(ModModifiers.GLUTTON));
    }

    private static void grantModifier(WorldModifierComponent modifiers, Player player, @Nullable Modifier modifier) {
        if (modifier == null) return;
        List<Modifier> held = modifiers.getModifiers(player);
        if (held != null && held.contains(modifier)) return;
        modifiers.addModifier(player.getUUID(), modifier);
        ModifierAssigned.EVENT.invoker().assignModifier(player, modifier);
    }

    public static boolean tryImmuneFatalDamage(
        GameWorldComponent game,
        Player victim,
        @Nullable Player killer,
        ResourceLocation deathReason
    ) {
        if (!game.isRole(victim, ModRoles.LIANGZI)) return false;
        if (GameConstants.DeathReasons.FELL_OUT_OF_TRAIN.equals(deathReason)) return false;
        LiangziComponent comp = KEY.get(victim);
        if (comp == null) return false;
        double chance = comp.immunityChance();
        if (chance <= 0.0D || victim.getRandom().nextDouble() >= chance) return false;
        comp.immunityUsed = true;
        if (comp.widthSteps > 0) {
            comp.widthSteps = 0;
            victim.refreshDimensions();
        }
        comp.sync();
        victim.level().playSound(
            null,
            victim.blockPosition(),
            SoundEvents.SHIELD_BLOCK,
            SoundSource.PLAYERS,
            1.0F,
            0.85F
        );
        boolean guesserAttack = killer != null
            && VOODOO_DEATH.equals(deathReason)
            && ModModifiers.hasModifier(killer, ModModifiers.GUESSER);
        victim.displayClientMessage(
            Component.translatable(
                guesserAttack
                    ? "message.brinswathe.liangzi.immune_guess"
                    : "message.brinswathe.liangzi.immune"
            ).withColor(ModRoles.LIANGZI.color()),
            true
        );
        if (guesserAttack) {
            killer.displayClientMessage(
                Component.translatable("message.brinswathe.liangzi.guess_blocked", victim.getDisplayName())
                    .withColor(ModRoles.LIANGZI.color()),
                true
            );
        }
        return true;
    }

    @Override
    public void serverTick() {
        if (CowboyDuel.isActive()) return;
        if (!(this.player instanceof ServerPlayer serverPlayer)) return;
        GameWorldComponent game = GameWorldComponent.KEY.get(serverPlayer.level());
        if (game == null
            || !game.isRunning()
            || !game.isRole(serverPlayer, ModRoles.LIANGZI)
            || !GameFunctions.isPlayerAliveAndSurvival(serverPlayer)) {
            if (this.widthSteps > 0 || this.immunityUsed) {
                this.widthSteps = 0;
                this.immunityUsed = false;
                serverPlayer.refreshDimensions();
                this.sync();
            }
            return;
        }
        if (this.widthSteps > 0 && serverPlayer.isShiftKeyDown()) {
            this.widthSteps = 0;
            serverPlayer.refreshDimensions();
            this.sync();
            serverPlayer.level().playSound(
                null,
                serverPlayer.blockPosition(),
                SoundEvents.PUFFER_FISH_BLOW_OUT,
                SoundSource.PLAYERS,
                0.6F,
                1.2F
            );
            serverPlayer.displayClientMessage(Component.translatable("tip.brinswathe.liangzi.deflated"), true);
        }
    }

    @Override
    public void clientTick() {
        int effective = this.effectiveWidthSteps();
        if (this.appliedClientSteps != effective) {
            this.appliedClientSteps = effective;
            this.player.refreshDimensions();
        }
    }

    public void reset() {
        boolean changed = this.widthSteps > 0;
        this.widthSteps = 0;
        this.immunityUsed = false;
        if (changed) this.player.refreshDimensions();
        this.sync();
    }

    public void sync() {
        KEY.sync(this.player);
    }

    @Override
    public void readFromNbt(@NotNull CompoundTag tag, HolderLookup.Provider registryAccess) {
        this.widthSteps = Math.max(0, tag.getInt("widthSteps"));
        this.immunityUsed = tag.getBoolean("immunityUsed");
    }

    @Override
    public void writeToNbt(@NotNull CompoundTag tag, HolderLookup.Provider registryAccess) {
        tag.putInt("widthSteps", this.widthSteps);
        tag.putBoolean("immunityUsed", this.immunityUsed);
    }
}
