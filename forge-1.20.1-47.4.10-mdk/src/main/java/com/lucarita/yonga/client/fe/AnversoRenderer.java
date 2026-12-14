package com.lucarita.yonga.client.fe;

import com.lucarita.yonga.YongaMain;
import com.lucarita.yonga.modulos.fe.anverso.Anverso;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

/**
 * El Anverso: la cara (con los ojos, la boca y las grietas encendidas), sus dos manos donde estén y, girando detrás,
 * las reliquias que le quedan (los objetos de verdad, enormes y brillando).
 */
public class AnversoRenderer extends EntityRenderer<Anverso> {

    private static final ResourceLocation CARA = new ResourceLocation(YongaMain.MOD_ID, "textures/entity/anverso.png");
    private static final ResourceLocation CARA_BRILLO = new ResourceLocation(YongaMain.MOD_ID, "textures/entity/anverso_brillo.png");
    private static final ResourceLocation MANO = new ResourceLocation(YongaMain.MOD_ID, "textures/entity/anverso_mano.png");
    private static final ResourceLocation MANO_BRILLO = new ResourceLocation(YongaMain.MOD_ID, "textures/entity/anverso_mano_brillo.png");
    private static final float ESCALA_CARA = 3.4f, ESCALA_MANO = 2.4f, ESCALA_RELIQUIA = 2.4f;

    private final ModeloAnverso.Cara cara;
    private final ModeloAnverso.Mano mano;

    public AnversoRenderer(EntityRendererProvider.Context contexto) {
        super(contexto);
        this.cara = new ModeloAnverso.Cara(contexto.bakeLayer(ModeloAnverso.CARA));
        this.mano = new ModeloAnverso.Mano(contexto.bakeLayer(ModeloAnverso.MANO));
        this.shadowRadius = 0.0f;
        Anverso.cargarObjetos();
    }

    @Override
    public void render(Anverso a, float giro, float parcial, PoseStack pose, MultiBufferSource buffers, int luz) {
        float edad = a.tickCount + parcial;
        float muerte = a.deathTime > 0 ? Math.min(1.0f, (a.deathTime + parcial) / 140.0f) : 0.0f;
        int sombra = LivingEntityRenderer.getOverlayCoords(a, 0.0f);
        float yaw = Mth.rotLerp(parcial, a.yBodyRotO, a.yBodyRot);

        // ---- la cara ----
        pose.pushPose();
        pose.mulPose(Axis.YP.rotationDegrees(180.0f - yaw));
        float s = ESCALA_CARA;
        pose.scale(-s, -s, s);
        if (muerte > 0) {
            float t = muerte * 0.06f;
            pose.translate((a.getRandom().nextFloat() - 0.5f) * t, (a.getRandom().nextFloat() - 0.5f) * t, 0);
        }
        cara.animar(edad, muerte);
        cara.render(pose, buffers.getBuffer(RenderType.entityCutoutNoCull(CARA)), luz, sombra);
        cara.render(pose, buffers.getBuffer(RenderType.eyes(CARA_BRILLO)), LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY);
        pose.popPose();

        // ---- las manos ----
        Vec3 aqui = a.getPosition(parcial);
        for (int i = 0; i < 2; i++) {
            if (a.manoRota(i)) continue;
            Vec3 m = a.posMano(i, parcial).subtract(aqui);
            pose.pushPose();
            pose.translate(m.x, m.y, m.z);
            pose.mulPose(Axis.YP.rotationDegrees(180.0f - yaw));
            float h = ESCALA_MANO;
            pose.scale(i == 0 ? h : -h, -h, h);              // la izquierda, en espejo
            boolean cerrada = a.agarrado() != null && i == manoActiva(a);
            mano.animar(cerrada ? 1.0f : (a.accion() == Anverso.PALMADA ? 0.0f : 0.15f + Mth.sin(edad * 0.1f + i) * 0.1f));
            mano.render(pose, buffers.getBuffer(RenderType.entityCutoutNoCull(MANO)), luz, sombra);
            mano.render(pose, buffers.getBuffer(RenderType.eyes(MANO_BRILLO)), LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY);
            pose.popPose();
        }

        // ---- las reliquias que le quedan ----
        var objetos = Minecraft.getInstance().getItemRenderer();
        for (int i = 0; i < Anverso.RELIQUIAS; i++) {
            if (!a.reliquiaViva(i) || Anverso.OBJETOS[i] == null) continue;
            Vec3 r = a.posReliquia(i, parcial).subtract(aqui);
            pose.pushPose();
            pose.translate(r.x, r.y - 0.4, r.z);
            pose.mulPose(Axis.YP.rotationDegrees(edad * 3.0f + i * 60.0f));
            pose.scale(ESCALA_RELIQUIA, ESCALA_RELIQUIA, ESCALA_RELIQUIA);
            objetos.renderStatic(new ItemStack(Anverso.OBJETOS[i]), ItemDisplayContext.GROUND, LightTexture.FULL_BRIGHT,
                    OverlayTexture.NO_OVERLAY, pose, buffers, a.level(), a.getId() + i);
            pose.popPose();
        }
        super.render(a, giro, parcial, pose, buffers, luz);
    }

    /** La mano que agarra: la que está más cerca de quien lleva. */
    private static int manoActiva(Anverso a) {
        var presa = a.agarrado();
        if (presa == null) return -1;
        return a.posMano(0, 1).distanceToSqr(presa.position()) < a.posMano(1, 1).distanceToSqr(presa.position()) ? 0 : 1;
    }

    @Override
    public ResourceLocation getTextureLocation(Anverso a) {
        return CARA;
    }

    @Override
    protected boolean shouldShowName(Anverso a) {
        return false;
    }
}
