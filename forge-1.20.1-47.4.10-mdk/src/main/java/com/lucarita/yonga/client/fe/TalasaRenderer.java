package com.lucarita.yonga.client.fe;

import com.lucarita.yonga.YongaMain;
import com.lucarita.yonga.modulos.fe.mobs.Talasa;
import com.lucarita.yonga.modulos.fe.mobs.TalasaParte;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.layers.EyesLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/**
 * Tálasa. La cabeza se dibuja como cualquier mob y, después, cada tentáculo tramo a tramo: cada tramo va de un punto
 * del tentáculo al siguiente (con el largo justo, sin huecos), cada vez más fino. Los ojos y las manchas brillan.
 * Un tentáculo cortado se queda en un muñón.
 */
public class TalasaRenderer extends MobRenderer<Talasa, ModeloTalasa> {

    private static final ResourceLocation TEXTURA = new ResourceLocation(YongaMain.MOD_ID, "textures/entity/talasa.png");
    private static final RenderType BRILLO = RenderType.eyes(new ResourceLocation(YongaMain.MOD_ID, "textures/entity/talasa_brillo.png"));
    private static final float CENTRO = 1.5f;

    private final ModeloTalasa.Tramo tramo;

    public TalasaRenderer(EntityRendererProvider.Context contexto) {
        super(contexto, new ModeloTalasa(contexto.bakeLayer(ModeloTalasa.CAPA)), 2.5f);
        this.tramo = new ModeloTalasa.Tramo(contexto.bakeLayer(ModeloTalasa.CAPA_TRAMO));
        this.addLayer(new EyesLayer<>(this) {
            @Override
            public RenderType renderType() {
                return BRILLO;
            }
        });
    }

    /** La cabeza, más grande que el modelo (2,5 bloques de ancho). */
    @Override
    protected void scale(Talasa talasa, PoseStack pose, float parcial) {
        pose.scale(1.6f, 1.6f, 1.6f);
    }

    @Override
    protected void setupRotations(Talasa talasa, PoseStack pose, float edad, float giro, float parcial) {
        pose.mulPose(Axis.YP.rotationDegrees(180.0f - giro));
        pose.translate(0.0f, CENTRO, 0.0f);
        pose.mulPose(Axis.XP.rotationDegrees(-Mth.lerp(parcial, talasa.xRotO, talasa.getXRot())));
        pose.translate(0.0f, -CENTRO, 0.0f);
    }

    @Override
    public void render(Talasa talasa, float giro, float parcial, PoseStack pose, MultiBufferSource buffers, int luz) {
        super.render(talasa, giro, parcial, pose, buffers, luz);
        double ex = Mth.lerp(parcial, talasa.xo, talasa.getX());
        double ey = Mth.lerp(parcial, talasa.yo, talasa.getY());
        double ez = Mth.lerp(parcial, talasa.zo, talasa.getZ());
        Vec3 desplazamiento = new Vec3(ex - talasa.getX(), ey - talasa.getY(), ez - talasa.getZ());
        int superposicion = LivingEntityRenderer.getOverlayCoords(talasa, 0.0f);
        TalasaParte[] partes = talasa.partes();
        for (int capa = 0; capa < 2; capa++) {
            var vertices = buffers.getBuffer(capa == 0 ? RenderType.entityCutoutNoCull(TEXTURA) : BRILLO);
            for (int t = 0; t < Talasa.TENTACULOS; t++) {
                Vec3 anterior = talasa.raiz(t).add(desplazamiento);
                if (talasa.cortado(t)) {
                    // el muñón
                    Vec3 punta = anterior.add(0, -0.7, 0);
                    dibujarTramo(talasa, pose, vertices, anterior, punta, 1.4f, capa, superposicion, ex, ey, ez);
                    continue;
                }
                for (int k = 0; k < Talasa.TRAMOS; k++) {
                    TalasaParte p = partes[t * Talasa.TRAMOS + k];
                    Vec3 c = new Vec3(Mth.lerp(parcial, p.xo, p.getX()), Mth.lerp(parcial, p.yo, p.getY()) + p.getBbHeight() * 0.5,
                            Mth.lerp(parcial, p.zo, p.getZ()));
                    float ancho = p.getBbWidth() / ModeloTalasa.Tramo.ANCHO;
                    dibujarTramo(talasa, pose, vertices, anterior, c, ancho, capa, superposicion, ex, ey, ez);
                    anterior = c;
                }
            }
        }
    }

    /** Un tramo de "desde" a "hasta", de ese grosor. */
    private void dibujarTramo(Talasa talasa, PoseStack pose, com.mojang.blaze3d.vertex.VertexConsumer vertices, Vec3 desde, Vec3 hasta,
                              float ancho, int capa, int superposicion, double ex, double ey, double ez) {
        Vec3 d = desde.subtract(hasta);
        double largo = d.length();
        if (largo < 1.0E-3) return;
        Vec3 medio = desde.add(hasta).scale(0.5);
        float giroT = (float) (Mth.atan2(d.z, d.x) * Mth.RAD_TO_DEG) - 90.0f;
        float cabeceo = (float) (-Mth.atan2(d.y, d.horizontalDistance()) * Mth.RAD_TO_DEG);
        pose.pushPose();
        pose.translate(medio.x - ex, medio.y - ey, medio.z - ez);
        pose.mulPose(Axis.YP.rotationDegrees(180.0f - giroT));
        pose.mulPose(Axis.XP.rotationDegrees(-cabeceo));
        pose.scale(-ancho, -ancho, (float) (largo / ModeloTalasa.Tramo.LARGO) * 1.12f);
        if (capa == 0) {
            tramo.render(pose, vertices, LevelRenderer.getLightColor(talasa.level(), BlockPos.containing(medio)), superposicion);
        } else {
            tramo.render(pose, vertices, 0xF000F0, OverlayTexture.NO_OVERLAY);
        }
        pose.popPose();
    }

    @Override
    public ResourceLocation getTextureLocation(Talasa talasa) {
        return TEXTURA;
    }
}
