package com.lucarita.yonga.client.roles;

import com.lucarita.yonga.YongaMain;
import com.lucarita.yonga.modulos.roles.ModuloRoles;
import com.lucarita.yonga.modulos.roles.cara.CaraCliente;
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

/**
 * La capa de melena: una melena dorada de león sobre los hombros, alrededor del cuello, que cae un poco por la
 * espalda. Va enganchada al cuerpo. Medidas en píxeles del modelo: el pecho va de x -4 a 4, de y 0 (hombros) a 12.
 */
public class CapaMelena extends RenderLayer<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> {

    public static final ModelLayerLocation CAPA = new ModelLayerLocation(new ResourceLocation(YongaMain.MOD_ID, "capa_melena"), "main");
    private static final ResourceLocation TEXTURA = new ResourceLocation(YongaMain.MOD_ID, "textures/entity/capa_melena.png");

    private final ModelPart melena;

    public CapaMelena(RenderLayerParent<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> padre, EntityModelSet modelos) {
        super(padre);
        this.melena = modelos.bakeLayer(CAPA).getChild("melena");
    }

    public static LayerDefinition crearCapa() {
        MeshDefinition malla = new MeshDefinition();
        PartDefinition melena = malla.getRoot().addOrReplaceChild("melena", CubeListBuilder.create()
                        .texOffs(0, 0).addBox(-5.0f, -1.5f, 2.0f, 10, 8, 2)          // por la espalda
                        .texOffs(0, 10).addBox(-6.5f, -1.5f, -2.5f, 3, 3, 5)        // hombro derecho
                        .texOffs(0, 10).addBox(3.5f, -1.5f, -2.5f, 3, 3, 5)         // hombro izquierdo
                        .texOffs(0, 18).addBox(-4.0f, -1.5f, -3.2f, 8, 2, 1),       // el cuello, por delante
                PartPose.ZERO);
        melena.addOrReplaceChild("puntas", CubeListBuilder.create()
                        .texOffs(16, 10).addBox(-4.0f, 6.5f, 2.3f, 8, 3, 1),        // las puntas que caen
                PartPose.ZERO);
        return LayerDefinition.create(malla, 32, 32);
    }

    @Override
    public void render(PoseStack pose, MultiBufferSource buffers, int luz, AbstractClientPlayer jugador,
                       float limbSwing, float limbSwingAmount, float parcial, float edad, float giroCabeza, float inclinacionCabeza) {
        if (!CaraCliente.obtener(jugador.getId()).is(ModuloRoles.CAPA_MELENA.get()) || jugador.isInvisible()) return;
        pose.pushPose();
        getParentModel().body.translateAndRotate(pose);
        melena.render(pose, buffers.getBuffer(RenderType.entityCutoutNoCull(TEXTURA)), luz, OverlayTexture.NO_OVERLAY);
        pose.popPose();
    }
}
