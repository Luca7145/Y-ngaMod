package com.lucarita.yonga.client.fe;

import com.lucarita.yonga.YongaMain;
import com.lucarita.yonga.modulos.fe.mobs.Muerdeolas;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

/** El muerdeolas: se contonea al nadar y, fuera del agua, se tumba de lado y da coletazos. Los ojos brillan. */
public class MuerdeolasRenderer extends MobRenderer<Muerdeolas, ModeloMuerdeolas> {

    private static final ResourceLocation TEXTURA = new ResourceLocation(YongaMain.MOD_ID, "textures/entity/muerdeolas.png");
    private static final RenderType OJOS = RenderType.eyes(new ResourceLocation(YongaMain.MOD_ID, "textures/entity/muerdeolas_ojos.png"));

    public MuerdeolasRenderer(EntityRendererProvider.Context contexto) {
        super(contexto, new ModeloMuerdeolas(contexto.bakeLayer(ModeloMuerdeolas.CAPA)), 0.25f);
        this.addLayer(new RenderLayer<>(this) {
            @Override
            public void render(PoseStack pose, MultiBufferSource buffers, int luz, Muerdeolas pez, float paso, float cantidadPaso,
                               float parcial, float edad, float giroCabeza, float inclinacion) {
                this.getParentModel().renderToBuffer(pose, buffers.getBuffer(OJOS), 15728640, OverlayTexture.NO_OVERLAY, 1f, 1f, 1f, 1f);
            }
        });
    }

    @Override
    public ResourceLocation getTextureLocation(Muerdeolas pez) {
        return TEXTURA;
    }

    @Override
    protected void setupRotations(Muerdeolas pez, PoseStack pose, float edad, float giro, float parcial) {
        super.setupRotations(pez, pose, edad, giro, parcial);
        pose.mulPose(Axis.YP.rotationDegrees(4.3f * Mth.sin(0.6f * edad)));
        if (!pez.isInWater()) {
            pose.translate(0.1f, 0.1f, -0.1f);
            pose.mulPose(Axis.ZP.rotationDegrees(90.0f));
        }
    }
}
