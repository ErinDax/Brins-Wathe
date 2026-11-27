package cn.erindax.brinswathe.item;

import cn.erindax.brinswathe.config.Tunable;
import cn.erindax.brinswathe.entity.IceBallEntity;
import cn.erindax.brinswathe.role.CowboyDuel;
import cn.erindax.brinswathe.role.Disarm;
import dev.doctor4t.wathe.game.GameFunctions;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.stats.Stats;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.BsXinQin.kinswathe.component.GameSafeComponent;
import org.jetbrains.annotations.NotNull;

public class IceBallItem extends Item {
    public IceBallItem(Properties properties) {
        super(properties);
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

        level.playSound(
            null,
            player.getX(),
            player.getY(),
            player.getZ(),
            SoundEvents.SNOWBALL_THROW,
            SoundSource.PLAYERS,
            0.7F,
            0.8F / (level.getRandom().nextFloat() * 0.4F + 0.8F)
        );
        if (!level.isClientSide) {
            IceBallEntity projectile = new IceBallEntity(level, player);
            projectile.setItem(stack);
            projectile.shootFromRotation(player, player.getXRot(), player.getYRot(), 0.0F, 1.35F, 0.5F);
            level.addFreshEntity(projectile);
            int cdTicks = Tunable.ICE_MAGE_BALL_COOLDOWN_SECONDS.ticks();
            if (cdTicks > 0) {
                player.getCooldowns().addCooldown(this, cdTicks);
            }
        }
        player.awardStat(Stats.ITEM_USED.get(this));
        stack.consume(1, player);
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide());
    }
}
