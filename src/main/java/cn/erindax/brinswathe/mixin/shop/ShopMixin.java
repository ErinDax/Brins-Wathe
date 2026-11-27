package cn.erindax.brinswathe.mixin.shop;

import cn.erindax.brinswathe.feature.BuySlots;
import cn.erindax.brinswathe.skin.KnifeSkins;
import cn.erindax.brinswathe.registry.ModRoles;
import cn.erindax.brinswathe.registry.ShopAccess;
import cn.erindax.brinswathe.role.CowboyDuel;
import cn.erindax.brinswathe.component.BerserkerComponent;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import dev.doctor4t.wathe.cca.GameWorldComponent;
import dev.doctor4t.wathe.cca.PlayerShopComponent;
import dev.doctor4t.wathe.index.WatheItems;
import dev.doctor4t.wathe.index.WatheSounds;
import dev.doctor4t.wathe.util.ShopEntry;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Player;
import org.BsXinQin.kinswathe.KinsWatheItems;
import org.BsXinQin.kinswathe.KinsWatheRoles;
import org.BsXinQin.kinswathe.KinsWatheShops;
import org.BsXinQin.kinswathe.component.GameSafeComponent;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;

@Mixin(value = PlayerShopComponent.class, priority = 1100)
public abstract class ShopMixin {
    @Shadow
    public int balance;

    @Shadow
    @Final
    private Player player;

    @Shadow
    public abstract void sync();

    @WrapMethod(method = "tryBuy")
    private void brinTryBuy(int index, Operation<Void> original) {
        if (CowboyDuel.isActive()) return;
        BuySlots.beginPurchase(this.player);
        try {
            this.brinBuy(index, original);
        } finally {
            BuySlots.endPurchase();
        }
    }

    private void brinBuy(int index, Operation<Void> original) {
        GameWorldComponent game = GameWorldComponent.KEY.get(this.player.level());
        if (game.isRole(this.player, KinsWatheRoles.HUNTER)
            && GameSafeComponent.KEY.get(this.player.level()).isGameSafe) {
            List<ShopEntry> hunterShop = KinsWatheShops.getHunterShop(this.player.level());
            if (index >= 0 && index < hunterShop.size()
                && hunterShop.get(index).stack().is(KinsWatheItems.HUNTING_KNIFE)) {
                return;
            }
        }

        List<ShopEntry> entries = ShopAccess.getShopEntries(game, this.player);
        if (entries == null) {
            original.call(index);
            return;
        }

        if (index >= 0 && index < entries.size()) {
            ShopEntry entry = entries.get(index);
            if (ShopAccess.isCreditPurchase(entry)) {
                entry.onBuy(this.player);
                this.sync();
                return;
            }

            boolean purchased;
            if (game.isRole(this.player, ModRoles.BERSERKER)
                && entry.stack().is(WatheItems.PSYCHO_MODE)) {
                BerserkerComponent component = BerserkerComponent.KEY.get(this.player);
                purchased = this.balance >= entry.price()
                    && !this.player.getCooldowns().isOnCooldown(entry.stack().getItem())
                    && component != null
                    && !component.psychoActive
                    && component.activatePsycho();
            } else {
                boolean skipOwnedCheck = ShopAccess.ignoresOwnedCheck(entry);
                purchased = this.balance >= entry.price()
                    && !this.player.getCooldowns().isOnCooldown(entry.stack().getItem())
                    && (skipOwnedCheck || !KnifeSkins.ownsIgnoringGunSkin(this.player, entry.stack()))
                    && entry.onBuy(this.player);
            }

            if (purchased) {
                this.balance -= entry.price();
                this.brinPlayShopSound(WatheSounds.UI_SHOP_BUY);
            } else {
                this.player.displayClientMessage(
                    Component.literal("购买失败").withStyle(ChatFormatting.RED),
                    true
                );
                this.brinPlayShopSound(WatheSounds.UI_SHOP_BUY_FAIL);
            }
            this.sync();
        }
    }

    private void brinPlayShopSound(net.minecraft.sounds.SoundEvent sound) {
        if (this.player instanceof ServerPlayer serverPlayer) {
            serverPlayer.playNotifySound(sound, SoundSource.PLAYERS, 1.0F, 1.0F);
        }
    }
}
