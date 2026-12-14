package com.lucarita.yonga.client.fe;

import com.lucarita.yonga.YongaMain;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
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
 * El Anverso: la CARA (bloque de piedra con la frente, la nariz, la barbilla y una corona de esquirlas que flotan
 * encima) y la MANO (palma, cuatro dedos y el pulgar). Las texturas las hace herramientas/dibujar_anverso.py. El
 * renderer las escala (la cara mide unos 5 x 6 bloques). Origen: los pies (la cara crece hacia -Y, como en vanilla).
 */
public final class ModeloAnverso {

    public static final ModelLayerLocation CARA = new ModelLayerLocation(new ResourceLocation(YongaMain.MOD_ID, "anverso"), "cara");
    public static final ModelLayerLocation MANO = new ModelLayerLocation(new ResourceLocation(YongaMain.MOD_ID, "anverso"), "mano");

    private ModeloAnverso() {}

    public static LayerDefinition crearCara() {
        MeshDefinition malla = new MeshDefinition();
        PartDefinition raiz = malla.getRoot();
        raiz.addOrReplaceChild("cara", CubeListBuilder.create()
                        .texOffs(0, 0).addBox(-12.0f, -28.0f, -5.0f, 24, 28, 10)          // la cabeza
                        .texOffs(0, 40).addBox(-2.0f, -17.0f, -7.0f, 4, 7, 2)             // la nariz
                        .texOffs(0, 52).addBox(-11.0f, -21.0f, -7.0f, 22, 2, 2)           // la frente (cejas)
                        .texOffs(0, 58).addBox(-7.0f, -3.0f, -6.0f, 14, 3, 1),            // la barbilla
                PartPose.ZERO);
        PartDefinition corona = raiz.addOrReplaceChild("corona", CubeListBuilder.create(), PartPose.offset(0, -30, 0));
        float[] xs = {-10.5f, -7.0f, -3.5f, 0.0f, 3.5f, 7.0f, 10.5f};
        int[] altos = {6, 8, 10, 12, 10, 8, 6};
        for (int i = 0; i < xs.length; i++) {
            corona.addOrReplaceChild("esquirla" + i, CubeListBuilder.create().texOffs(72, 0)
                            .addBox(-1.0f, -altos[i], -1.0f, 2, altos[i], 2),
                    PartPose.offsetAndRotation(xs[i], 0, 0, 0, 0, -xs[i] * 0.045f));
        }
        return LayerDefinition.create(malla, 128, 128);
    }

    public static LayerDefinition crearMano() {
        MeshDefinition malla = new MeshDefinition();
        PartDefinition raiz = malla.getRoot();
        PartDefinition mano = raiz.addOrReplaceChild("mano", CubeListBuilder.create()
                        .texOffs(0, 0).addBox(-6.0f, -2.0f, -6.0f, 12, 4, 12)            // la palma
                        .texOffs(28, 16).addBox(6.0f, -1.5f, -5.0f, 6, 3, 3),            // el pulgar
                PartPose.ZERO);
        float[] xs = {-5.5f, -2.5f, 0.5f, 3.5f};
        int[] largos = {7, 9, 9, 8};
        for (int i = 0; i < xs.length; i++) {
            mano.addOrReplaceChild("dedo" + i, CubeListBuilder.create().texOffs(0, 16)
                            .addBox(0.0f, -1.5f, -largos[i], 2, 3, largos[i]),
                    PartPose.offsetAndRotation(xs[i], 0, -6.0f, 0.25f, 0, 0));
        }
        return LayerDefinition.create(malla, 64, 64);
    }

    /** La cara con su corona (que gira despacio y se separa un poco al morir). */
    public static class Cara {
        private final ModelPart raiz, corona;

        public Cara(ModelPart raiz) {
            this.raiz = raiz;
            this.corona = raiz.getChild("corona");
        }

        public void animar(float edad, float rota) {
            corona.y = -30.0f - 1.5f - Mth.sin(edad * 0.06f) * 0.8f - rota * 6.0f;
            for (int i = 0; i < 7; i++) {
                ModelPart e = corona.getChild("esquirla" + i);
                e.xRot = Mth.sin(edad * 0.05f + i) * 0.12f - rota * 0.4f;
            }
        }

        public void render(PoseStack pose, VertexConsumer vc, int luz, int sombra) {
            raiz.render(pose, vc, luz, sombra);
        }
    }

    /** La mano: los dedos se cierran al agarrar y se estiran al golpear. */
    public static class Mano {
        private final ModelPart raiz, mano;

        public Mano(ModelPart raiz) {
            this.raiz = raiz;
            this.mano = raiz.getChild("mano");
        }

        public void animar(float cierre) {
            for (int i = 0; i < 4; i++) {
                mano.getChild("dedo" + i).xRot = 0.25f + cierre * 1.3f;
            }
        }

        public void render(PoseStack pose, VertexConsumer vc, int luz, int sombra) {
            raiz.render(pose, vc, luz, sombra);
        }
    }
}
