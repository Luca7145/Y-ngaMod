package com.lucarita.yonga.client.fe;

import com.lucarita.yonga.modulos.fe.anverso.EsquirlaCielo;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Blocks;

/** La esquirla de cielo: un bloque de obsidiana llorosa que cae girando, encendido. */
public class EsquirlaCieloRenderer extends EntityRenderer<EsquirlaCielo> {

    public EsquirlaCieloRenderer(EntityRendererProvider.Context contexto) {
        super(contexto);
        this.shadowRadius = 0.4f;
    }

    @Override
    public void render(EsquirlaCielo e, float giro, float parcial, PoseStack pose, MultiBufferSource buffers, int luz) {
        float edad = e.tickCount + parcial;
        pose.pushPose();
        pose.translate(0, 0.45, 0);
        pose.mulPose(Axis.YP.rotationDegrees(edad * 9.0f));
        pose.mulPose(Axis.XP.rotationDegrees(edad * 6.0f));
        pose.scale(0.85f, 0.85f, 0.85f);
        pose.translate(-0.5, -0.5, -0.5);
        Minecraft.getInstance().getBlockRenderer().renderSingleBlock(Blocks.CRYING_OBSIDIAN.defaultBlockState(), pose, buffers,
                LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY);
        pose.popPose();
        super.render(e, giro, parcial, pose, buffers, luz);
    }

    @Override
    @SuppressWarnings("deprecation")
    public ResourceLocation getTextureLocation(EsquirlaCielo e) {
        return TextureAtlas.LOCATION_BLOCKS;
    }
}
