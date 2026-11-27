package cn.erindax.brinswathe.client.role;

import cn.erindax.brinswathe.client.BrinsWatheClient;
import cn.erindax.brinswathe.component.LaodaComponent;
import cn.erindax.brinswathe.component.MorticianComponent;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import org.joml.Matrix4f;

@Environment(EnvType.CLIENT)
public final class LaodaPropellerLayer extends RenderLayer<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> {
    private static final ResourceLocation TEXTURE =
        ResourceLocation.fromNamespaceAndPath("brinswathe", "textures/entity/laoda_propeller.png");
    private static final float UNIT = 1.0F / 16.0F;

    private static final Cube[] BASE_CUBES = {
        new Cube(
            -1.0F, 0.0F, -1.0F, 1.0F, 2.0F, 1.0F,
            new float[]{8, 4, 10, 6},
            new float[]{8, 6, 10, 8},
            new float[]{8, 8, 10, 10},
            new float[]{10, 0, 12, 2},
            new float[]{4, 10, 6, 12},
            new float[]{10, 4, 12, 6}
        ),
        new Cube(
            -0.4F, 2.0F, -0.4F, 0.4F, 8.0F, 0.4F,
            new float[]{4, 4, 5, 10},
            new float[]{5, 4, 6, 10},
            new float[]{6, 4, 7, 10},
            new float[]{7, 4, 8, 10},
            new float[]{6, 10, 7, 11},
            new float[]{10, 6, 11, 7}
        )
    };

    private static final Cube[] ROTOR_CUBES = {
        new Cube(
            -0.6F, 8.0F, 0.6F, 0.6F, 8.5F, 10.6F,
            new float[]{7, 10, 8, 11},
            new float[]{0, 0, 10, 1},
            new float[]{10, 7, 11, 8},
            new float[]{0, 1, 10, 2},
            new float[]{0, 2, 1, 12},
            new float[]{1, 2, 2, 12}
        ),
        new Cube(
            -0.6F, 8.0F, -10.3F, 0.6F, 8.5F, -0.6F,
            new float[]{8, 10, 9, 11},
            new float[]{2, 2, 12, 3},
            new float[]{10, 8, 11, 9},
            new float[]{2, 3, 12, 4},
            new float[]{2, 4, 3, 14},
            new float[]{3, 4, 4, 14}
        ),
        new Cube(
            -0.6F, 8.0F, -0.6F, 0.6F, 9.1F, 0.6F,
            new float[]{9, 10, 10, 11},
            new float[]{10, 9, 11, 10},
            new float[]{10, 10, 11, 11},
            new float[]{6, 11, 7, 12},
            new float[]{11, 6, 12, 7},
            new float[]{7, 11, 8, 12}
        )
    };

    public LaodaPropellerLayer(RenderLayerParent<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> renderer) {
        super(renderer);
    }

    @Override
    public void render(
        PoseStack poseStack,
        MultiBufferSource buffer,
        int packedLight,
        AbstractClientPlayer player,
        float limbSwing,
        float limbSwingAmount,
        float partialTick,
        float ageInTicks,
        float netHeadYaw,
        float headPitch
    ) {
        if (BrinsWatheClient.isCowboyDuelHidingIdentities()) return;
        if (player.isInvisible() || MorticianComponent.isDisguisedPlayer(player)) return;
        if (!LaodaComponent.hasPropeller(player)) return;

        poseStack.pushPose();
        this.getParentModel().head.translateAndRotate(poseStack);
        poseStack.translate(0.0F, -0.5F, 0.0F);
        poseStack.scale(1.0F, -1.0F, -1.0F);

        VertexConsumer vc = buffer.getBuffer(RenderType.entityCutoutNoCull(TEXTURE));
        for (Cube cube : BASE_CUBES) {
            renderCube(poseStack, vc, packedLight, cube);
        }

        poseStack.pushPose();
        poseStack.mulPose(Axis.YP.rotationDegrees(ageInTicks * 36.0F));
        for (Cube cube : ROTOR_CUBES) {
            renderCube(poseStack, vc, packedLight, cube);
        }
        poseStack.popPose();
        poseStack.popPose();
    }

    private static void renderCube(PoseStack poseStack, VertexConsumer vc, int light, Cube c) {
        float x0 = c.x0 * UNIT;
        float y0 = c.y0 * UNIT;
        float z0 = c.z0 * UNIT;
        float x1 = c.x1 * UNIT;
        float y1 = c.y1 * UNIT;
        float z1 = c.z1 * UNIT;
        PoseStack.Pose pose = poseStack.last();
        Matrix4f mat = pose.pose();

        quad(pose, mat, vc, light, x1, y1, z0, x0, y1, z0, x0, y0, z0, x1, y0, z0, c.north, 0, 0, -1);
        quad(pose, mat, vc, light, x0, y1, z1, x1, y1, z1, x1, y0, z1, x0, y0, z1, c.south, 0, 0, 1);
        quad(pose, mat, vc, light, x1, y1, z1, x1, y1, z0, x1, y0, z0, x1, y0, z1, c.east, 1, 0, 0);
        quad(pose, mat, vc, light, x0, y1, z0, x0, y1, z1, x0, y0, z1, x0, y0, z0, c.west, -1, 0, 0);
        quad(pose, mat, vc, light, x0, y1, z0, x1, y1, z0, x1, y1, z1, x0, y1, z1, c.up, 0, 1, 0);
        quad(pose, mat, vc, light, x0, y0, z1, x1, y0, z1, x1, y0, z0, x0, y0, z0, c.down, 0, -1, 0);
    }

    private static void quad(
        PoseStack.Pose pose,
        Matrix4f mat,
        VertexConsumer vc,
        int light,
        float ax, float ay, float az,
        float bx, float by, float bz,
        float cx, float cy, float cz,
        float dx, float dy, float dz,
        float[] uv,
        float nx, float ny, float nz
    ) {
        float u0 = uv[0] / 16.0F;
        float v0 = uv[1] / 16.0F;
        float u1 = uv[2] / 16.0F;
        float v1 = uv[3] / 16.0F;
        vertex(pose, mat, vc, ax, ay, az, u0, v0, light, nx, ny, nz);
        vertex(pose, mat, vc, bx, by, bz, u1, v0, light, nx, ny, nz);
        vertex(pose, mat, vc, cx, cy, cz, u1, v1, light, nx, ny, nz);
        vertex(pose, mat, vc, dx, dy, dz, u0, v1, light, nx, ny, nz);
    }

    private static void vertex(
        PoseStack.Pose pose,
        Matrix4f mat,
        VertexConsumer vc,
        float x, float y, float z,
        float u, float v,
        int light,
        float nx, float ny, float nz
    ) {
        vc.addVertex(mat, x, y, z)
            .setColor(255, 255, 255, 255)
            .setUv(u, v)
            .setOverlay(OverlayTexture.NO_OVERLAY)
            .setLight(light)
            .setNormal(pose, nx, ny, nz);
    }

    private record Cube(
        float x0, float y0, float z0,
        float x1, float y1, float z1,
        float[] north,
        float[] east,
        float[] south,
        float[] west,
        float[] up,
        float[] down
    ) {
    }
}
