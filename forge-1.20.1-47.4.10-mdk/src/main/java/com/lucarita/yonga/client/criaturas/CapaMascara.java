package com.lucarita.yonga.client.criaturas;

import com.lucarita.yonga.YongaMain;
import com.lucarita.yonga.modulos.criaturas.ModuloCriaturas;
import com.lucarita.yonga.modulos.roles.cara.CaraCliente;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;

/**
 * La máscara rastreadora en la cabeza del jugador (si la lleva en el hueco de cara). Es un modelo de Blockbench
 * (geo/mascara_rastreadora.geo.json) hecho sobre una cabeza de jugador: su hueso "head" gira en el cuello (y = 24).
 */
public class CapaMascara extends RenderLayer<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> {

    private static final ResourceLocation TEXTURA =
            new ResourceLocation(YongaMain.MOD_ID, "textures/entity/criaturas/mascara_rastreadora.png");

    public CapaMascara(RenderLayerParent<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> padre) {
        super(padre);
    }

    @Override
    public void render(PoseStack pose, MultiBufferSource buffers, int luz, AbstractClientPlayer jugador,
                       float limbSwing, float limbSwingAmount, float parcial, float edad, float giroCabeza, float inclinacionCabeza) {
        if (!CaraCliente.obtener(jugador.getId()).is(ModuloCriaturas.MASCARA_RASTREADORA.get())) return;
        pose.pushPose();
        getParentModel().head.translateAndRotate(pose);
        // del espacio del modelo de Minecraft (y hacia abajo, origen en el cuello) al de Bedrock (y hacia arriba,
        // origen en los pies: el cuello está a 24 píxeles)
        pose.scale(-1, -1, 1);
        pose.translate(0, -1.5, 0);
        ModeloBedrock.modelo("mascara_rastreadora").dibujar(pose, buffers.getBuffer(RenderType.entityCutoutNoCull(TEXTURA)),
                new ModeloBedrock.Pose(), luz, OverlayTexture.NO_OVERLAY, 1, 1, 1, 1);
        pose.popPose();
    }
}
