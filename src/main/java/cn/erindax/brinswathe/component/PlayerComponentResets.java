package cn.erindax.brinswathe.component;

import cn.erindax.brinswathe.registry.ModRoles;
import cn.erindax.brinswathe.compat.NoelleAccess;
import dev.doctor4t.wathe.api.Role;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;

public final class PlayerComponentResets {
    private static final List<Consumer<Player>> RESETTERS = List.of(
        player -> reset(PuppeteerControlComponent.KEY.get(player), PuppeteerControlComponent::reset),
        player -> reset(StuntDoubleComponent.KEY.get(player), StuntDoubleComponent::reset),
        player -> reset(StaminaComponent.KEY.get(player), StaminaComponent::reset),
        player -> reset(MediumComponent.KEY.get(player), MediumComponent::reset),
        player -> reset(ConspiratorComponent.KEY.get(player), ConspiratorComponent::reset),
        player -> reset(WatchmanComponent.KEY.get(player), WatchmanComponent::reset),
        player -> reset(TrapperComponent.KEY.get(player), TrapperComponent::reset),
        player -> reset(NightmareComponent.KEY.get(player), NightmareComponent::reset),
        player -> reset(IllusionistComponent.KEY.get(player), IllusionistComponent::reset),
        player -> reset(BerserkerComponent.KEY.get(player), BerserkerComponent::reset),
        player -> reset(ArchivistComponent.KEY.get(player), ArchivistComponent::reset),
        player -> reset(BoneharvesterComponent.KEY.get(player), BoneharvesterComponent::reset),
        player -> reset(CompensatorComponent.KEY.get(player), CompensatorComponent::reset),
        player -> reset(GamblerComponent.KEY.get(player), GamblerComponent::reset),
        player -> reset(PenitentComponent.KEY.get(player), PenitentComponent::reset),
        player -> reset(SniperComponent.KEY.get(player), SniperComponent::reset),
        player -> reset(ZhangshiComponent.KEY.get(player), ZhangshiComponent::reset),
        player -> reset(BombComponent.KEY.get(player), BombComponent::reset),
        player -> reset(MorticianComponent.KEY.get(player), MorticianComponent::reset),
        player -> reset(AvengerComponent.KEY.get(player), AvengerComponent::reset),
        player -> reset(StalkerComponent.KEY.get(player), StalkerComponent::reset),
        player -> reset(CowboyComponent.KEY.get(player), CowboyComponent::reset),
        player -> reset(ValentinaComponent.KEY.get(player), ValentinaComponent::reset),
        player -> reset(FuneralComponent.KEY.get(player), FuneralComponent::putDown),
        player -> reset(SubverterComponent.KEY.get(player), SubverterComponent::reset),
        player -> reset(InspectorComponent.KEY.get(player), InspectorComponent::reset),
        player -> reset(ZhuimuComponent.KEY.get(player), ZhuimuComponent::reset),
        player -> reset(SpyComponent.KEY.get(player), SpyComponent::reset),
        player -> reset(LiangziComponent.KEY.get(player), LiangziComponent::reset),
        player -> reset(ArmsDealerComponent.KEY.get(player), ArmsDealerComponent::reset),
        player -> reset(CopycatComponent.KEY.get(player), CopycatComponent::reset),
        player -> reset(GhostAttendantComponent.KEY.get(player), GhostAttendantComponent::reset),
        player -> reset(LaodaComponent.KEY.get(player), LaodaComponent::reset)
    );

    private static Map<Role, Consumer<Player>> roleAssignHooks;

    private PlayerComponentResets() {
    }

    public static void resetAll(Player player) {
        NoelleAccess.resetExecutionerWon(player);
        for (Consumer<Player> resetter : RESETTERS) {
            resetter.accept(player);
        }
    }

    public static void onRoleAssigned(Player player, Role role) {
        Consumer<Player> hook = assignHooks().get(role);
        if (hook != null) hook.accept(player);
    }

    private static Map<Role, Consumer<Player>> assignHooks() {
        if (roleAssignHooks == null) {
            roleAssignHooks = Map.ofEntries(
                Map.entry(ModRoles.PENITENT, player -> {
                    PenitentComponent comp = PenitentComponent.KEY.get(player);
                    if (comp != null) {
                        comp.reset();
                        comp.initializeShield();
                    }
                }),
                Map.entry(ModRoles.SNIPER, ModRoles::initializeSniper),
                Map.entry(ModRoles.ZHANGSHI, player -> reset(ZhangshiComponent.KEY.get(player), ZhangshiComponent::reset)),
                Map.entry(ModRoles.AVENGER, player -> reset(AvengerComponent.KEY.get(player), AvengerComponent::reset)),
                Map.entry(ModRoles.STALKER, player -> reset(StalkerComponent.KEY.get(player), StalkerComponent::reset)),
                Map.entry(ModRoles.COWBOY, player -> reset(CowboyComponent.KEY.get(player), CowboyComponent::reset)),
                Map.entry(ModRoles.VALENTINA, player -> reset(ValentinaComponent.KEY.get(player), ValentinaComponent::reset)),
                Map.entry(ModRoles.SUBVERTER, player -> reset(SubverterComponent.KEY.get(player), SubverterComponent::start)),
                Map.entry(ModRoles.INSPECTOR, player -> reset(InspectorComponent.KEY.get(player), InspectorComponent::reset)),
                Map.entry(ModRoles.ZHUIMU, player -> reset(ZhuimuComponent.KEY.get(player), ZhuimuComponent::reset)),
                Map.entry(ModRoles.SPY, player -> reset(SpyComponent.KEY.get(player), SpyComponent::reset)),
                Map.entry(ModRoles.LIANGZI, player -> {
                    reset(LiangziComponent.KEY.get(player), LiangziComponent::reset);
                    LiangziComponent.grantForcedModifiers(player);
                }),
                Map.entry(ModRoles.ARMS_DEALER, player -> reset(ArmsDealerComponent.KEY.get(player), ArmsDealerComponent::reset)),
                Map.entry(ModRoles.COPYCAT, player -> reset(CopycatComponent.KEY.get(player), CopycatComponent::reset)),
                Map.entry(ModRoles.GHOST_ATTENDANT, player -> reset(GhostAttendantComponent.KEY.get(player), GhostAttendantComponent::reset)),
                Map.entry(ModRoles.LAODA, player -> reset(LaodaComponent.KEY.get(player), LaodaComponent::reset)),
                Map.entry(ModRoles.WATCHMAN, player -> {
                    if (player instanceof ServerPlayer sp) ModRoles.ensureWatchmanRoomKey(sp);
                })
            );
        }
        return roleAssignHooks;
    }

    private static <T> void reset(T component, Consumer<T> action) {
        if (component != null) action.accept(component);
    }
}
