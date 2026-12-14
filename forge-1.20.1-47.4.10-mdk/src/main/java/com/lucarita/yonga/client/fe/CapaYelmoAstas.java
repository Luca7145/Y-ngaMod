package com.lucarita.yonga.client.fe;

import com.lucarita.yonga.YongaMain;
import com.lucarita.yonga.modulos.fe.ModuloFe;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.EntityModelSet;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EquipmentSlot;

/**
 * Las astas del yelmo de astas: las del propio Astado (su forma y su textura), a un 60 %, saliendo de los lados de la
 * cabeza por encima del cráneo de ciervo (el yelmo en sí es la capa de armadura astas_layer_1).
 */
public class CapaYelmoAstas extends RenderLayer<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> {

    public static final ModelLayerLocation CAPA = new ModelLayerLocation(new ResourceLocation(YongaMain.MOD_ID, "yelmo_astas"), "main");
    private static final ResourceLocation TEXTURA = new ResourceLocation(YongaMain.MOD_ID, "textures/entity/astado.png");

    private final ModelPart astas;

    public CapaYelmoAstas(RenderLayerParent<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> padre, EntityModelSet modelos) {
        super(padre);
        this.astas = modelos.bakeLayer(CAPA).getChild("astas");
    }

    /** Las mismas astas que lleva el Astado (misma forma y su misma textura), más pequeñas, en la cabeza del jugador. */
    public static LayerDefinition crearCapa() {
        MeshDefinition malla = new MeshDefinition();
        PartDefinition astas = malla.getRoot().addOrReplaceChild("astas", CubeListBuilder.create(), PartPose.ZERO);
        for (int lado = -1; lado <= 1; lado += 2) {
            asta(astas, lado < 0 ? "derecha" : "izquierda", lado);
        }
        return LayerDefinition.create(malla, 128, 64);
    }

    private static void asta(PartDefinition padre, String nombre, float lado) {
        // (las medidas, en el espacio ya encogido: ver ESCALA)
        PartDefinition asta = padre.addOrReplaceChild(nombre,
                CubeListBuilder.create()
                        .texOffs(102, 8).addBox(-1.0f, -4.0f, -1.0f, 2, 4, 2)
                        .texOffs(78, 8).addBox(-0.5f, -14.0f, -0.5f, 1, 10, 1),
                PartPose.offsetAndRotation(lado * 5.5f, -12.0f, -1.0f, -0.3f, 0.0f, lado * 0.6f));
        asta.addOrReplaceChild("punta_afuera", CubeListBuilder.create().texOffs(84, 8).addBox(-0.5f, -7.0f, -0.5f, 1, 7, 1),
                PartPose.offsetAndRotation(0.0f, -5.0f, 0.0f, 0.0f, 0.0f, lado * 0.85f));
        asta.addOrReplaceChild("punta_arriba", CubeListBuilder.create().texOffs(90, 8).addBox(-0.5f, -8.0f, -0.5f, 1, 8, 1),
                PartPose.offsetAndRotation(0.0f, -13.5f, 0.0f, -0.35f, 0.0f, -lado * 0.5f));
        asta.addOrReplaceChild("punta_media", CubeListBuilder.create().texOffs(84, 8).addBox(-0.5f, -7.0f, -0.5f, 1, 7, 1),
                PartPose.offsetAndRotation(0.0f, -10.0f, 0.0f, 0.2f, 0.0f, lado * 0.9f));
        asta.addOrReplaceChild("punta_delante", CubeListBuilder.create().texOffs(96, 8).addBox(-0.5f, -5.0f, -0.5f, 1, 5, 1),
                PartPose.offsetAndRotation(0.0f, -3.0f, 0.0f, -1.0f, 0.0f, -lado * 0.3f));
    }

    private static final float ESCALA = 0.6f;

    @Override
    public void render(PoseStack pose, MultiBufferSource buffers, int luz, AbstractClientPlayer jugador,
                       float limbSwing, float limbSwingAmount, float parcial, float edad, float giroCabeza, float inclinacionCabeza) {
        if (!jugador.getItemBySlot(EquipmentSlot.HEAD).is(ModuloFe.YELMO_ASTAS.get()) || jugador.isInvisible()) return;
        pose.pushPose();
        getParentModel().head.translateAndRotate(pose);
        pose.scale(ESCALA, ESCALA, ESCALA);
        astas.render(pose, buffers.getBuffer(RenderType.entityCutoutNoCull(TEXTURA)), luz, OverlayTexture.NO_OVERLAY);
        pose.popPose();
    }
}
