package cn.erindax.brinswathe.role;

import cn.erindax.brinswathe.BrinsWathe;
import cn.erindax.brinswathe.component.MuzzlerAbilityComponent;
import cn.erindax.brinswathe.config.Tunable;
import dev.doctor4t.wathe.cca.GameWorldComponent;
import dev.doctor4t.wathe.cca.PlayerShopComponent;
import dev.doctor4t.wathe.util.ShopEntry;
import net.minecraft.server.level.ServerPlayer;
import org.aussiebox.starexpress.StarryExpress;
import org.aussiebox.starexpress.StarryExpressConstants;
import org.aussiebox.starexpress.StarryExpressRoles;
import org.aussiebox.starexpress.cca.AbilityComponent;

public final class Muzzler {
    private Muzzler() {
    }

    public static void applyConfig() {
        try {
            StarryExpress.CONFIG.muzzlerConfig.tapeCooldown(60);
            BrinsWathe.LOGGER.info("Applied Muzzler skill config: tape cooldown = 60 seconds");
            ShopEntry entry = StarryExpressConstants.MUZZLER_SHOP.get(1);
            if (entry != null && entry.price() == 75) {
                ShopEntry newEntry = new ShopEntry(entry.stack(), 50, entry.type());
                StarryExpressConstants.MUZZLER_SHOP.set(1, newEntry);
                BrinsWathe.LOGGER.info("Applied Muzzler skill config: TAPE price = 50");
            }
        } catch (Exception e) {
            BrinsWathe.LOGGER.warn("Failed to apply Muzzler config: {}", e.getMessage());
        }
    }

    public static void handleSilence(ServerPlayer player) {
        GameWorldComponent gameWorld = GameWorldComponent.KEY.get(player.level());
        if (!gameWorld.isRole(player, StarryExpressRoles.MUZZLER)) return;
        AbilityComponent ability = AbilityComponent.KEY.get(player);
        if (ability == null || ability.cooldown > 0) return;
        MuzzlerAbilityComponent muzzler = MuzzlerAbilityComponent.KEY.get(player.level());
        if (muzzler == null || muzzler.ticksOf(player) > 0) return;
        PlayerShopComponent shop = PlayerShopComponent.KEY.get(player);
        int cost = Tunable.MUZZLER_SILENCE_COST.intValue();
        if (shop == null || shop.balance < cost) return;
        shop.balance -= cost;
        shop.sync();
        ability.setCooldown(Tunable.MUZZLER_SILENCE_COOLDOWN_SECONDS.ticks());
        muzzler.activate(player.getUUID(), Tunable.MUZZLER_SILENCE_DURATION_SECONDS.ticks());
    }
}
