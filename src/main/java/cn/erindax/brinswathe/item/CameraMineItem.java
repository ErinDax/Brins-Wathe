package cn.erindax.brinswathe.item;

import cn.erindax.brinswathe.ModRoles;
import cn.erindax.brinswathe.entity.StalkerCameraMine;
import cn.erindax.brinswathe.entity.TrapperFangs;
import dev.doctor4t.wathe.cca.GameWorldComponent;
import dev.doctor4t.wathe.game.GameFunctions;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.EvokerFangs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.BsXinQin.kinswathe.component.GameSafeComponent;

public class CameraMineItem extends Item {
    public CameraMineItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Player player = context.getPlayer();
        if (player == null) return InteractionResult.PASS;
        if (!(player instanceof ServerPlayer serverPlayer)) return InteractionResult.SUCCESS;
        Vec3 position = context.getClickedFace() == Direction.UP
            ? Vec3.atBottomCenterOf(context.getClickedPos().above())
            : serverPlayer.position();
        if (!plant(serverPlayer, context.getItemInHand(), position)) return InteractionResult.FAIL;
        return InteractionResult.SUCCESS;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!(player instanceof ServerPlayer serverPlayer)) return InteractionResultHolder.success(stack);
        if (!plant(serverPlayer, stack, serverPlayer.position())) return InteractionResultHolder.fail(stack);
        return InteractionResultHolder.success(stack);
    }

    private static boolean plant(ServerPlayer player, ItemStack stack, Vec3 position) {
        if (!GameFunctions.isPlayerAliveAndSurvival(player)) return false;
        if (GameSafeComponent.KEY.get(player.level()).isGameSafe) return false;
        GameWorldComponent game = GameWorldComponent.KEY.get(player.level());
        if (game == null || (!game.isRole(player, ModRoles.STALKER) && !game.isRole(player, ModRoles.COPYCAT))) {
            return false;
        }
        EvokerFangs mine = new EvokerFangs(
            player.level(),
            position.x,
            position.y,
            position.z,
            player.getYRot() * Mth.DEG_TO_RAD,
            Integer.MAX_VALUE,
            player
        );
        mine.setSilent(true);
        ((TrapperFangs) mine).brin$setTrapperTrap(true);
        ((StalkerCameraMine) mine).brin$setStalkerMine(true);
        mine.addTag("brin_stalker_mine");
        if (!player.level().addFreshEntity(mine)) return false;
        player.playNotifySound(SoundEvents.STONE_BUTTON_CLICK_ON, SoundSource.PLAYERS, 0.8F, 1.3F);
        if (!player.getAbilities().instabuild) stack.shrink(1);
        return true;
    }
}
