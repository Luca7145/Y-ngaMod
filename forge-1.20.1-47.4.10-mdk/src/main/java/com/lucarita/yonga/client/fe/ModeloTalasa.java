package com.lucarita.yonga.client.fe;

import com.lucarita.yonga.YongaMain;
import com.lucarita.yonga.modulos.fe.mobs.Talasa;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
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
 * Tálasa: la cabeza (el manto, enorme y bulboso, que late como si respirara, la cabeza con los ojos y el pico por
 * debajo). Los tentáculos los dibuja el renderer con ModeloTalasa.Tramo. Textura de 128x128
 * (herramientas/dibujar_talasa.py).
 */
public class ModeloTalasa extends HierarchicalModel<Talasa> {

    public static final ModelLayerLocation CAPA = new ModelLayerLocation(new ResourceLocation(YongaMain.MOD_ID, "talasa"), "main");
    public static final ModelLayerLocation CAPA_TRAMO = new ModelLayerLocation(new ResourceLocation(YongaMain.MOD_ID, "talasa"), "tramo");

    private final ModelPart raiz, manto;

    public ModeloTalasa(ModelPart raiz) {
        this.raiz = raiz;
        this.manto = raiz.getChild("cabeza").getChild("manto");
    }

    public static LayerDefinition crearCapa() {
        MeshDefinition malla = new MeshDefinition();
        PartDefinition raiz = malla.getRoot();
        PartDefinition cabeza = raiz.addOrReplaceChild("cabeza",
                CubeListBuilder.create().texOffs(0, 56).addBox(-12.0f, -10.0f, -12.0f, 24, 10, 24)
                        .texOffs(96, 56).addBox(-3.0f, 0.0f, -3.0f, 6, 4, 6),       // el pico
                PartPose.offset(0.0f, 18.0f, 0.0f));
        cabeza.addOrReplaceChild("manto",
                CubeListBuilder.create().texOffs(0, 0).addBox(-14.0f, -26.0f, -14.0f, 28, 26, 28),
                PartPose.offsetAndRotation(0.0f, -9.0f, 3.0f, 0.35f, 0.0f, 0.0f));
        return LayerDefinition.create(malla, 128, 128);
    }

    @Override
    public ModelPart root() {
        return raiz;
    }

    @Override
    public void setupAnim(Talasa talasa, float paso, float cantidadPaso, float edad, float giroCabeza, float inclinacion) {
        // el manto se hincha y se deshincha (respira); expuesta, jadea más deprisa
        float ritmo = talasa.accion() == Talasa.EXPUESTA ? 0.35f : 0.12f;
        float latido = 1.0f + Mth.sin(edad * ritmo) * 0.06f;
        manto.xScale = latido;
        manto.zScale = latido;
        manto.yScale = 2.0f - latido;
        manto.xRot = 0.35f + Mth.sin(edad * 0.05f) * 0.08f;
    }

    /** Un tramo de tentáculo: un cilindro (caja) con ventosas por debajo. ANCHO en bloques; el renderer lo escala. */
    public static class Tramo {
        public static final float ANCHO = 0.75f, LARGO = 1.375f;
        private final ModelPart raiz;

        public Tramo(ModelPart raiz) {
            this.raiz = raiz;
        }

        public static LayerDefinition crearCapa() {
            MeshDefinition malla = new MeshDefinition();
            malla.getRoot().addOrReplaceChild("tramo",
                    CubeListBuilder.create().texOffs(0, 92).addBox(-6.0f, -6.0f, -11.0f, 12, 12, 22), PartPose.ZERO);
            return LayerDefinition.create(malla, 128, 128);
        }

        public void render(PoseStack pose, VertexConsumer vertices, int luz, int superposicion) {
            raiz.render(pose, vertices, luz, superposicion);
        }
    }
}
