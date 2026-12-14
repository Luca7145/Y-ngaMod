package com.lucarita.yonga.client.roles;

import com.lucarita.yonga.YongaMain;
import com.lucarita.yonga.modulos.roles.oficios.TorretaBlock;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

/**
 * El cabezal de la torreta: un modelo aparte (block/torreta_cabeza, registrado en ClientSetup) que gira hacia donde
 * apunta. El pedestal es el modelo normal del bloque.
 */
public class TorretaRenderer implements BlockEntityRenderer<TorretaBlock.Entidad> {

    public static final ResourceLocation CABEZA = new ResourceLocation(YongaMain.MOD_ID, "block/torreta_cabeza");
    private static final float EJE_Y = 12.5F / 16F;   // a qué altura gira el cabezal

    public TorretaRenderer(BlockEntityRendererProvider.Context contexto) {
    }

    @Override
    public void render(TorretaBlock.Entidad torreta, float parcial, PoseStack pose, MultiBufferSource buffers, int luz, int superpuesto) {
        BakedModel modelo = Minecraft.getInstance().getModelManager().getModel(CABEZA);
        float giro = Mth.rotLerp(parcial, torreta.giroVistoAntes, torreta.giroVisto);
        float inclinacion = Mth.lerp(parcial, torreta.inclinacionVistaAntes, torreta.inclinacionVista);
        pose.pushPose();
        pose.translate(0.5, EJE_Y, 0.5);
        pose.mulPose(Axis.YP.rotationDegrees(180F - giro));   // el cañón del modelo mira al norte
        pose.mulPose(Axis.XP.rotationDegrees(-inclinacion));
        pose.translate(-0.5, -EJE_Y, -0.5);
        Minecraft.getInstance().getBlockRenderer().getModelRenderer().renderModel(pose.last(),
                buffers.getBuffer(RenderType.cutout()), null, modelo, 1F, 1F, 1F, luz, superpuesto);
        pose.popPose();
    }
}
