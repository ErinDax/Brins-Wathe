package cn.erindax.brinswathe.item;

import cn.erindax.brinswathe.role.Farmer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

public class WhipItem extends Item {
    public WhipItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult interactLivingEntity(
        ItemStack stack,
        Player player,
        LivingEntity interactionTarget,
        InteractionHand usedHand
    ) {
        if (player.getCooldowns().isOnCooldown(this)) return InteractionResult.FAIL;
        if (!(interactionTarget instanceof Player target)) return InteractionResult.PASS;
        if (player.level().isClientSide) return InteractionResult.SUCCESS;
        if (!(player instanceof ServerPlayer farmer) || !(target instanceof ServerPlayer serverTarget)) {
            return InteractionResult.PASS;
        }
        return Farmer.dispatchRandomTask(farmer, serverTarget)
            ? InteractionResult.SUCCESS
            : InteractionResult.FAIL;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand usedHand) {
        ItemStack stack = player.getItemInHand(usedHand);
        if (player.getCooldowns().isOnCooldown(this)) return InteractionResultHolder.fail(stack);
        ServerPlayer aimed = player instanceof ServerPlayer serverFarmer
            ? Farmer.findAimedTarget(serverFarmer)
            : null;
        if (level.isClientSide) {
            return Farmer.hasClientAimedTarget(player)
                ? InteractionResultHolder.success(stack)
                : InteractionResultHolder.pass(stack);
        }
        if (!(player instanceof ServerPlayer farmer) || aimed == null) {
            return InteractionResultHolder.pass(stack);
        }
        return Farmer.dispatchRandomTask(farmer, aimed)
            ? InteractionResultHolder.success(stack)
            : InteractionResultHolder.fail(stack);
    }
}
