package com.lucarita.yonga.client.fe;

import com.lucarita.yonga.YongaMain;
import com.lucarita.yonga.modulos.fe.mobs.Muerdeolas;
import net.minecraft.client.model.HierarchicalModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

/**
 * Modelo del muerdeolas: un pez de cuerpo alto y corto, como una piraña, con la mandíbula de abajo que se abre al
 * morder (y mordisquea el agua sin parar), cola, aleta dorsal y dos aletillas. Textura de 32x32
 * (herramientas/dibujar_muerdeolas.py).
 */
public class ModeloMuerdeolas extends HierarchicalModel<Muerdeolas> {

    public static final ModelLayerLocation CAPA = new ModelLayerLocation(new ResourceLocation(YongaMain.MOD_ID, "muerdeolas"), "main");

    private final ModelPart raiz, cuerpo, mandibula, cola, aletaI, aletaD;

    public ModeloMuerdeolas(ModelPart raiz) {
        this.raiz = raiz;
        this.cuerpo = raiz.getChild("cuerpo");
        ModelPart cabeza = cuerpo.getChild("cabeza");
        this.mandibula = cabeza.getChild("mandibula");
        this.cola = cuerpo.getChild("cola");
        this.aletaI = cuerpo.getChild("aleta_izquierda");
        this.aletaD = cuerpo.getChild("aleta_derecha");
    }

    public static LayerDefinition crearCapa() {
        MeshDefinition malla = new MeshDefinition();
        PartDefinition raiz = malla.getRoot();
        PartDefinition cuerpo = raiz.addOrReplaceChild("cuerpo",
                CubeListBuilder.create().texOffs(0, 0).addBox(-1.5f, -2.5f, -3.0f, 3, 5, 6),
                PartPose.offset(0.0f, 21.5f, 0.0f));
        PartDefinition cabeza = cuerpo.addOrReplaceChild("cabeza",
                CubeListBuilder.create().texOffs(0, 11).addBox(-1.5f, -2.5f, -3.0f, 3, 3, 3),
                PartPose.offset(0.0f, 0.0f, -3.0f));
        cabeza.addOrReplaceChild("mandibula",
                CubeListBuilder.create().texOffs(12, 11).addBox(-1.5f, 0.0f, -3.0f, 3, 2, 3),
                PartPose.offset(0.0f, 0.5f, 0.0f));
        cuerpo.addOrReplaceChild("cola",
                CubeListBuilder.create().texOffs(18, 0).addBox(0.0f, -2.5f, 0.0f, 0, 5, 4),
                PartPose.offset(0.0f, 0.0f, 3.0f));
        cuerpo.addOrReplaceChild("aleta_dorsal",
                CubeListBuilder.create().texOffs(0, 17).addBox(0.0f, -2.0f, -2.0f, 0, 2, 4),
                PartPose.offset(0.0f, -2.5f, 0.5f));
        cuerpo.addOrReplaceChild("aleta_izquierda",
                CubeListBuilder.create().texOffs(8, 17).addBox(0.0f, 0.0f, 0.0f, 0, 1, 2),
                PartPose.offsetAndRotation(1.5f, 1.0f, -1.5f, 0.0f, 0.6f, 0.0f));
        cuerpo.addOrReplaceChild("aleta_derecha",
                CubeListBuilder.create().texOffs(8, 17).addBox(0.0f, 0.0f, 0.0f, 0, 1, 2),
                PartPose.offsetAndRotation(-1.5f, 1.0f, -1.5f, 0.0f, -0.6f, 0.0f));
        return LayerDefinition.create(malla, 32, 32);
    }

    @Override
    public ModelPart root() {
        return raiz;
    }

    @Override
    public void setupAnim(Muerdeolas pez, float paso, float cantidadPaso, float edad, float giroCabeza, float inclinacion) {
        float rapido = pez.isInWater() ? 1.0f : 1.8f;      // fuera del agua, coletazos
        this.cola.yRot = Mth.sin(edad * 0.6f * rapido) * 0.45f * rapido;
        this.aletaI.yRot = 0.6f + Mth.sin(edad * 0.4f) * 0.25f;
        this.aletaD.yRot = -0.6f - Mth.sin(edad * 0.4f) * 0.25f;
        // Mordisquea sin parar; al morder, la boca se abre del todo
        float mordisco = Mth.sin(this.attackTime * (float) Math.PI);
        this.mandibula.xRot = 0.12f + Math.max(0, Mth.sin(edad * 0.5f)) * 0.18f + mordisco * 0.9f;
        this.cuerpo.xRot = inclinacion * ((float) Math.PI / 180f) * 0.5f;
    }
}
