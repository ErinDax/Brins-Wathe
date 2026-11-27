package cn.erindax.brinswathe.registry;

import cn.erindax.brinswathe.component.ArchivistComponent;
import cn.erindax.brinswathe.component.ArmsDealerComponent;
import cn.erindax.brinswathe.component.AvengerComponent;
import cn.erindax.brinswathe.component.BerserkerComponent;
import cn.erindax.brinswathe.component.BombComponent;
import cn.erindax.brinswathe.component.BoneharvesterComponent;
import cn.erindax.brinswathe.component.ModCustomWinnerComponent;
import cn.erindax.brinswathe.component.RoundRecapComponent;
import cn.erindax.brinswathe.component.CoWinnerComponent;
import cn.erindax.brinswathe.component.CompensatorComponent;
import cn.erindax.brinswathe.component.CopycatComponent;
import cn.erindax.brinswathe.component.CowboyComponent;
import cn.erindax.brinswathe.component.ConspiratorComponent;
import cn.erindax.brinswathe.component.DisarmComponent;
import cn.erindax.brinswathe.component.FuneralComponent;
import cn.erindax.brinswathe.component.GamblerComponent;
import cn.erindax.brinswathe.component.GhostAttendantComponent;
import cn.erindax.brinswathe.component.IllusionistComponent;
import cn.erindax.brinswathe.component.InspectorComponent;
import cn.erindax.brinswathe.component.LaodaComponent;
import cn.erindax.brinswathe.component.LiangziComponent;
import cn.erindax.brinswathe.component.MediumComponent;
import cn.erindax.brinswathe.component.MorticianComponent;
import cn.erindax.brinswathe.component.MuzzlerAbilityComponent;
import cn.erindax.brinswathe.component.ResurrectedComponent;
import cn.erindax.brinswathe.component.NightmareComponent;
import cn.erindax.brinswathe.component.PenitentComponent;
import cn.erindax.brinswathe.component.PuppeteerControlComponent;
import cn.erindax.brinswathe.component.SniperComponent;
import cn.erindax.brinswathe.component.SpyComponent;
import cn.erindax.brinswathe.component.StalkerComponent;
import cn.erindax.brinswathe.component.StaminaComponent;
import cn.erindax.brinswathe.component.StuntDoubleComponent;
import cn.erindax.brinswathe.component.SubverterComponent;
import cn.erindax.brinswathe.component.SurvivalMomentComponent;
import cn.erindax.brinswathe.component.TrapperComponent;
import cn.erindax.brinswathe.component.ValentinaComponent;
import cn.erindax.brinswathe.component.WatchmanComponent;
import cn.erindax.brinswathe.component.ZhangshiComponent;
import cn.erindax.brinswathe.component.ZhuimuComponent;
import net.minecraft.world.entity.player.Player;
import org.ladysnake.cca.api.v3.entity.EntityComponentFactoryRegistry;
import org.ladysnake.cca.api.v3.entity.EntityComponentInitializer;
import org.ladysnake.cca.api.v3.entity.RespawnCopyStrategy;
import org.ladysnake.cca.api.v3.world.WorldComponentFactoryRegistry;
import org.ladysnake.cca.api.v3.world.WorldComponentInitializer;

public class ModComponents implements EntityComponentInitializer, WorldComponentInitializer {
    @Override
    public void registerEntityComponentFactories(EntityComponentFactoryRegistry registry) {
        registry.beginRegistration(Player.class, StaminaComponent.KEY)
            .respawnStrategy(RespawnCopyStrategy.NEVER_COPY)
            .end(StaminaComponent::new);
        registry.beginRegistration(Player.class, PuppeteerControlComponent.KEY)
            .respawnStrategy(RespawnCopyStrategy.NEVER_COPY)
            .end(PuppeteerControlComponent::new);
        registry.beginRegistration(Player.class, StuntDoubleComponent.KEY)
            .respawnStrategy(RespawnCopyStrategy.NEVER_COPY)
            .end(StuntDoubleComponent::new);
        registry.beginRegistration(Player.class, MediumComponent.KEY)
            .respawnStrategy(RespawnCopyStrategy.NEVER_COPY)
            .end(MediumComponent::new);
        registry.beginRegistration(Player.class, ConspiratorComponent.KEY)
            .respawnStrategy(RespawnCopyStrategy.NEVER_COPY)
            .end(ConspiratorComponent::new);
        registry.beginRegistration(Player.class, WatchmanComponent.KEY)
            .respawnStrategy(RespawnCopyStrategy.NEVER_COPY)
            .end(WatchmanComponent::new);
        registry.beginRegistration(Player.class, TrapperComponent.KEY)
            .respawnStrategy(RespawnCopyStrategy.NEVER_COPY)
            .end(TrapperComponent::new);
        registry.beginRegistration(Player.class, NightmareComponent.KEY)
            .respawnStrategy(RespawnCopyStrategy.NEVER_COPY)
            .end(NightmareComponent::new);
        registry.beginRegistration(Player.class, IllusionistComponent.KEY)
            .respawnStrategy(RespawnCopyStrategy.NEVER_COPY)
            .end(IllusionistComponent::new);
        registry.beginRegistration(Player.class, BerserkerComponent.KEY)
            .respawnStrategy(RespawnCopyStrategy.NEVER_COPY)
            .end(BerserkerComponent::new);
        registry.beginRegistration(Player.class, ArchivistComponent.KEY)
            .respawnStrategy(RespawnCopyStrategy.NEVER_COPY)
            .end(ArchivistComponent::new);
        registry.beginRegistration(Player.class, BoneharvesterComponent.KEY)
            .respawnStrategy(RespawnCopyStrategy.NEVER_COPY)
            .end(BoneharvesterComponent::new);
        registry.beginRegistration(Player.class, CompensatorComponent.KEY)
            .respawnStrategy(RespawnCopyStrategy.NEVER_COPY)
            .end(CompensatorComponent::new);
        registry.beginRegistration(Player.class, GamblerComponent.KEY)
            .respawnStrategy(RespawnCopyStrategy.NEVER_COPY)
            .end(GamblerComponent::new);
        registry.beginRegistration(Player.class, PenitentComponent.KEY)
            .respawnStrategy(RespawnCopyStrategy.NEVER_COPY)
            .end(PenitentComponent::new);
        registry.beginRegistration(Player.class, SniperComponent.KEY)
            .respawnStrategy(RespawnCopyStrategy.NEVER_COPY)
            .end(SniperComponent::new);
        registry.beginRegistration(Player.class, ZhangshiComponent.KEY)
            .respawnStrategy(RespawnCopyStrategy.NEVER_COPY)
            .end(ZhangshiComponent::new);
        registry.beginRegistration(Player.class, BombComponent.KEY)
            .respawnStrategy(RespawnCopyStrategy.NEVER_COPY)
            .end(BombComponent::new);
        registry.beginRegistration(Player.class, MorticianComponent.KEY)
            .respawnStrategy(RespawnCopyStrategy.NEVER_COPY)
            .end(MorticianComponent::new);
        registry.beginRegistration(Player.class, AvengerComponent.KEY)
            .respawnStrategy(RespawnCopyStrategy.NEVER_COPY)
            .end(AvengerComponent::new);
        registry.beginRegistration(Player.class, StalkerComponent.KEY)
            .respawnStrategy(RespawnCopyStrategy.NEVER_COPY)
            .end(StalkerComponent::new);
        registry.beginRegistration(Player.class, CowboyComponent.KEY)
            .respawnStrategy(RespawnCopyStrategy.NEVER_COPY)
            .end(CowboyComponent::new);
        registry.beginRegistration(Player.class, ValentinaComponent.KEY)
            .respawnStrategy(RespawnCopyStrategy.NEVER_COPY)
            .end(ValentinaComponent::new);
        registry.beginRegistration(Player.class, FuneralComponent.KEY)
            .respawnStrategy(RespawnCopyStrategy.NEVER_COPY)
            .end(FuneralComponent::new);
        registry.beginRegistration(Player.class, SubverterComponent.KEY)
            .respawnStrategy(RespawnCopyStrategy.NEVER_COPY)
            .end(SubverterComponent::new);
        registry.beginRegistration(Player.class, InspectorComponent.KEY)
            .respawnStrategy(RespawnCopyStrategy.NEVER_COPY)
            .end(InspectorComponent::new);
        registry.beginRegistration(Player.class, ZhuimuComponent.KEY)
            .respawnStrategy(RespawnCopyStrategy.NEVER_COPY)
            .end(ZhuimuComponent::new);
        registry.beginRegistration(Player.class, SpyComponent.KEY)
            .respawnStrategy(RespawnCopyStrategy.NEVER_COPY)
            .end(SpyComponent::new);
        registry.beginRegistration(Player.class, ResurrectedComponent.KEY)
            .respawnStrategy(RespawnCopyStrategy.NEVER_COPY)
            .end(ResurrectedComponent::new);
        registry.beginRegistration(Player.class, LiangziComponent.KEY)
            .respawnStrategy(RespawnCopyStrategy.NEVER_COPY)
            .end(LiangziComponent::new);
        registry.beginRegistration(Player.class, ArmsDealerComponent.KEY)
            .respawnStrategy(RespawnCopyStrategy.NEVER_COPY)
            .end(ArmsDealerComponent::new);
        registry.beginRegistration(Player.class, CopycatComponent.KEY)
            .respawnStrategy(RespawnCopyStrategy.NEVER_COPY)
            .end(CopycatComponent::new);
        registry.beginRegistration(Player.class, GhostAttendantComponent.KEY)
            .respawnStrategy(RespawnCopyStrategy.NEVER_COPY)
            .end(GhostAttendantComponent::new);
        registry.beginRegistration(Player.class, LaodaComponent.KEY)
            .respawnStrategy(RespawnCopyStrategy.NEVER_COPY)
            .end(LaodaComponent::new);
    }

    @Override
    public void registerWorldComponentFactories(WorldComponentFactoryRegistry registry) {
        registry.register(ModCustomWinnerComponent.KEY, ModCustomWinnerComponent::new);
        registry.register(RoundRecapComponent.KEY, RoundRecapComponent::new);
        registry.register(CoWinnerComponent.KEY, CoWinnerComponent::new);
        registry.register(DisarmComponent.KEY, DisarmComponent::new);
        registry.register(SurvivalMomentComponent.KEY, SurvivalMomentComponent::new);
        registry.register(MuzzlerAbilityComponent.KEY, MuzzlerAbilityComponent::new);
    }
}
