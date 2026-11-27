package cn.erindax.brinswathe.item;

import cn.erindax.brinswathe.component.LaodaComponent;
import cn.erindax.brinswathe.config.Tunable;
import cn.erindax.brinswathe.role.CowboyDuel;
import cn.erindax.brinswathe.role.Disarm;
import dev.doctor4t.wathe.game.GameFunctions;
import net.minecraft.advancements.CriteriaTriggers;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.stats.Stats;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUtils;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.level.Level;
import org.BsXinQin.kinswathe.component.GameSafeComponent;
import org.jetbrains.annotations.NotNull;

public class IcedTeaItem extends Item {
    public IcedTeaItem(Properties properties) {
        super(properties);
    }

    @Override
    @NotNull
    public UseAnim getUseAnimation(ItemStack stack) {
        return UseAnim.DRINK;
    }

    @Override
    public int getUseDuration(ItemStack stack, LivingEntity entity) {
        return 24;
    }

    @Override
    @NotNull
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (CowboyDuel.isActive() || Disarm.isDisarmed(player)) {
            return InteractionResultHolder.fail(stack);
        }
        if (GameSafeComponent.KEY.get(level).isGameSafe) {
            return InteractionResultHolder.fail(stack);
        }
        if (!GameFunctions.isPlayerAliveAndSurvival(player) || player.getCooldowns().isOnCooldown(this)) {
            return InteractionResultHolder.fail(stack);
        }
        return ItemUtils.startUsingInstantly(level, player, hand);
    }

    @Override
    @NotNull
    public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity livingEntity) {
        if (livingEntity instanceof ServerPlayer serverPlayer) {
            CriteriaTriggers.CONSUME_ITEM.trigger(serverPlayer, stack);
            serverPlayer.awardStat(Stats.ITEM_USED.get(this));
            LaodaComponent comp = LaodaComponent.KEY.get(serverPlayer);
            if (comp != null) {
                comp.startFlight(serverPlayer, Math.max(1, Tunable.LAODA_FLY_SECONDS.ticks()));
            }
            int cdTicks = Tunable.LAODA_ICED_TEA_COOLDOWN_SECONDS.ticks();
            if (cdTicks > 0) {
                serverPlayer.getCooldowns().addCooldown(this, cdTicks);
            }
            stack.consume(1, serverPlayer);
        }
        return stack;
    }
}
