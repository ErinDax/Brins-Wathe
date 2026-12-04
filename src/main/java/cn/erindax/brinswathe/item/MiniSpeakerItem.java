package cn.erindax.brinswathe.item;

import cn.erindax.brinswathe.role.TourGuide;
import dev.doctor4t.wathe.game.GameFunctions;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

public class MiniSpeakerItem extends Item {
    public MiniSpeakerItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult interactLivingEntity(ItemStack stack, Player player, LivingEntity target, InteractionHand hand) {
        if (!(target instanceof Player victim) || victim == player) return InteractionResult.PASS;
        if (!(player instanceof ServerPlayer owner) || !(victim instanceof ServerPlayer receiver)) {
            return InteractionResult.SUCCESS;
        }
        if (!TourGuide.canUseSpeaker(owner) || !GameFunctions.isPlayerAliveAndSurvival(receiver)) {
            return InteractionResult.FAIL;
        }
        TourGuide.giveSpeaker(owner, receiver);
        consume(owner, stack);
        return InteractionResult.SUCCESS;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!(player instanceof ServerPlayer owner)) return InteractionResultHolder.success(stack);
        if (!TourGuide.canUseSpeaker(owner)) return InteractionResultHolder.fail(stack);
        Vec3 position = placement(owner);
        if (position == null) {
            owner.displayClientMessage(Component.translatable("message.brinswathe.tour_guide.speaker_need_ground"), true);
            return InteractionResultHolder.fail(stack);
        }
        if (!TourGuide.placeSpeaker(owner, position)) return InteractionResultHolder.fail(stack);
        consume(owner, stack);
        return InteractionResultHolder.success(stack);
    }

    @Nullable
    private static Vec3 placement(ServerPlayer owner) {
        HitResult hit = owner.pick(owner.blockInteractionRange(), 1.0F, false);
        if (hit instanceof BlockHitResult blockHit
            && hit.getType() == HitResult.Type.BLOCK
            && blockHit.getDirection() == Direction.UP) {
            BlockPos above = blockHit.getBlockPos().above();
            if (owner.level().getBlockState(above).getCollisionShape(owner.level(), above).isEmpty()) {
                return Vec3.atBottomCenterOf(above);
            }
        }
        return owner.onGround() ? owner.position() : null;
    }

    private static void consume(ServerPlayer owner, ItemStack stack) {
        if (!owner.getAbilities().instabuild) stack.shrink(1);
    }
}
