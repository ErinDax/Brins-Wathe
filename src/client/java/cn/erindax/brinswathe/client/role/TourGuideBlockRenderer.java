package cn.erindax.brinswathe.client.role;

import cn.erindax.brinswathe.component.GhostAttendantComponent;
import cn.erindax.brinswathe.entity.TourStoneEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import dev.doctor4t.wathe.cca.GameWorldComponent;
import dev.doctor4t.wathe.game.GameFunctions;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.NotNull;

@Environment(EnvType.CLIENT)
public final class TourGuideBlockRenderer<T extends Entity> extends EntityRenderer<T> {
    private final BlockState state;
    private final float width;
    private final float height;

    private TourGuideBlockRenderer(EntityRendererProvider.Context context, BlockState state, float width, float height) {
        super(context);
        this.state = state;
        this.width = width;
        this.height = height;
    }

    public static <T extends Entity> TourGuideBlockRenderer<T> stone(EntityRendererProvider.Context context) {
        return new TourGuideBlockRenderer<>(context, Blocks.CHISELED_STONE_BRICKS.defaultBlockState(), 0.5F, 0.25F);
    }

    public static <T extends Entity> TourGuideBlockRenderer<T> speaker(EntityRendererProvider.Context context) {
        return new TourGuideBlockRenderer<>(context, Blocks.NOTE_BLOCK.defaultBlockState(), 0.5F, 0.5F);
    }

    @Override
    public boolean shouldRender(T entity, Frustum frustum, double x, double y, double z) {
        if (entity instanceof TourStoneEntity && !canSeeStones()) return false;
        return super.shouldRender(entity, frustum, x, y, z);
    }

    @Override
    public void render(T entity, float yaw, float partialTick, PoseStack poseStack, MultiBufferSource buffers, int light) {
        poseStack.pushPose();
        poseStack.translate(-this.width / 2.0F, 0.0F, -this.width / 2.0F);
        poseStack.scale(this.width, this.height, this.width);
        Minecraft.getInstance().getBlockRenderer().renderSingleBlock(
            this.state,
            poseStack,
            buffers,
            light,
            OverlayTexture.NO_OVERLAY
        );
        poseStack.popPose();
        super.render(entity, yaw, partialTick, poseStack, buffers, light);
    }

    @Override
    @NotNull
    public ResourceLocation getTextureLocation(T entity) {
        return TextureAtlas.LOCATION_BLOCKS;
    }

    private static boolean canSeeStones() {
        LocalPlayer player = Minecraft.getInstance().player;
        if (player == null) return false;
        if (GameFunctions.isPlayerSpectatingOrCreative(player)) return !GhostAttendantComponent.isWraith(player);
        return GameWorldComponent.KEY.get(player.level()).canUseKillerFeatures(player);
    }
}
