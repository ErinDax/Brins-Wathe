package cn.erindax.brinswathe.modifier;


import cn.erindax.brinswathe.registry.ModModifiers;
import cn.erindax.brinswathe.compat.NoelleAccess;
import dev.doctor4t.wathe.api.Role;
import dev.doctor4t.wathe.api.WatheRoles;
import java.util.ArrayList;
import java.util.List;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.minecraft.resources.ResourceLocation;
import org.agmas.harpymodloader.modifiers.HMLModifiers;
import org.agmas.harpymodloader.modifiers.Modifier;

public final class IcModifiers {
    public static Modifier PLAN_B;
    public static Modifier GUESSER2;
    public static Modifier MICEYES;
    public static Modifier EAGLE_EYE;
    public static Modifier UNETHICAL;
    public static Modifier MARKSMAN;
    public static Modifier GLUTTON;
    public static Modifier BOTTOMLESS;
    public static Modifier SPEED;
    public static Modifier PUNISHMENT;
    public static Modifier FUNERAL;
    public static Modifier VAGRANT;

    private IcModifiers() {
    }

    public static void register() {
        ArrayList<Role> vigilanteOnly = new ArrayList<>(List.of(WatheRoles.VIGILANTE));
        PLAN_B = HMLModifiers.registerModifier(new Modifier(
            ModModifiers.PLAN_B,
            0xFFCD54,
            null,
            vigilanteOnly,
            false,
            false
        ));

        GUESSER2 = HMLModifiers.registerModifier(new Modifier(
            ModModifiers.GUESSER2,
            0x9E2B19,
            null,
            new ArrayList<>(),
            false,
            false
        ));

        ArrayList<Role> mimicOnly = new ArrayList<>();
        Role mimic = NoelleAccess.findRole(NoelleAccess.MIMIC_ID);
        if (mimic != null) mimicOnly.add(mimic);
        MICEYES = HMLModifiers.registerModifier(new Modifier(
            ModModifiers.MICEYES,
            0xFF899B,
            null,
            mimicOnly.isEmpty() ? null : mimicOnly,
            false,
            false
        ));

        ArrayList<Role> eagleRoles = new ArrayList<>(List.of(WatheRoles.VIGILANTE));
        Role reporter = NoelleAccess.findRole(NoelleAccess.REPORTER_ID);
        if (reporter != null) eagleRoles.add(reporter);
        EAGLE_EYE = registerIfAbsent(new Modifier(
            ModModifiers.EAGLE_EYE,
            0x4AF102,
            null,
            eagleRoles,
            false,
            false
        ));
        UNETHICAL = registerIfAbsent(new Modifier(
            ModModifiers.UNETHICAL,
            0x1C1C1C,
            null,
            null,
            false,
            true
        ));
        MARKSMAN = registerIfAbsent(new Modifier(
            ModModifiers.MARKSMAN,
            0x87B17B,
            null,
            null,
            false,
            true
        ));
        GLUTTON = registerIfAbsent(new Modifier(
            ModModifiers.GLUTTON,
            0xFFD700,
            null,
            null,
            false,
            true
        ));
        BOTTOMLESS = registerIfAbsent(new Modifier(
            ModModifiers.BOTTOMLESS,
            0x5C2F17,
            null,
            null,
            false,
            true
        ));
        SPEED = registerIfAbsent(new Modifier(
            ModModifiers.SPEED,
            0xFFFFFF,
            null,
            null,
            false,
            false
        ));
        PUNISHMENT = HMLModifiers.registerModifier(new Modifier(
            ModModifiers.PUNISHMENT,
            0xAA0000,
            null,
            new ArrayList<>(),
            false,
            false
        ));
        FUNERAL = HMLModifiers.registerModifier(new Modifier(
            ModModifiers.FUNERAL,
            Funeral.COLOR,
            null,
            null,
            false,
            false
        ));
        VAGRANT = HMLModifiers.registerModifier(new Modifier(
            ModModifiers.VAGRANT,
            Vagrant.COLOR,
            null,
            null,
            false,
            false
        ));
        ServerLifecycleEvents.SERVER_STARTED.register(server -> restrictTaskmasterToKillers());
    }

    private static void restrictTaskmasterToKillers() {
        Modifier taskmaster = findRegistered(ModModifiers.TASKMASTER);
        if (taskmaster == null) return;
        ArrayList<Role> killers = new ArrayList<>();
        for (Role role : WatheRoles.ROLES) {
            if (role.canUseKiller()) killers.add(role);
        }
        taskmaster.setCanOnlyBeAppliedTo(killers);
    }

    private static Modifier registerIfAbsent(Modifier modifier) {
        Modifier existing = findRegistered(modifier.identifier());
        return existing != null ? existing : HMLModifiers.registerModifier(modifier);
    }

    public static Modifier findRegistered(ResourceLocation id) {
        for (Modifier modifier : HMLModifiers.MODIFIERS) {
            if (modifier != null && id.equals(modifier.identifier())) return modifier;
        }
        return null;
    }
}
