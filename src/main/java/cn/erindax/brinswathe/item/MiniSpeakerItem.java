package cn.erindax.brinswathe.item;

import cn.erindax.brinswathe.role.TourGuide;
import dev.doctor4t.wathe.game.GameFunctions;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.phys.Vec3;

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
    public InteractionResult useOn(UseOnContext context) {
        Player player = context.getPlayer();
        if (player == null) return InteractionResult.PASS;
        if (!(player instanceof ServerPlayer owner)) return InteractionResult.SUCCESS;
        if (!TourGuide.canUseSpeaker(owner)) return InteractionResult.FAIL;
        if (context.getClickedFace() != Direction.UP) {
            owner.displayClientMessage(Component.translatable("message.brinswathe.tour_guide.speaker_top_only"), true);
            return InteractionResult.FAIL;
        }
        Vec3 position = Vec3.atBottomCenterOf(context.getClickedPos().above());
        if (!TourGuide.placeSpeaker(owner, position)) return InteractionResult.FAIL;
        consume(owner, context.getItemInHand());
        return InteractionResult.SUCCESS;
    }

    private static void consume(ServerPlayer owner, ItemStack stack) {
        if (!owner.getAbilities().instabuild) stack.shrink(1);
    }
}
