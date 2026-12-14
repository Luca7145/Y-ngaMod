package com.lucarita.yonga.client.fe;

import com.lucarita.yonga.modulos.fe.anverso.Exhibidor;
import com.lucarita.yonga.modulos.fe.anverso.RitualAnverso;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;

/** Lo que hay sobre el exhibidor, flotando y girando. En la invocación, el huevo sube, gira cada vez más rápido y crece. */
public class ExhibidorRenderer implements BlockEntityRenderer<Exhibidor.Entidad> {

    public ExhibidorRenderer(BlockEntityRendererProvider.Context contexto) {}

    @Override
    public void render(Exhibidor.Entidad ex, float parcial, PoseStack pose, MultiBufferSource buffers, int luz, int sombra) {
        ItemStack objeto = ex.objeto();
        if (objeto.isEmpty() || ex.getLevel() == null) return;
        double tiempo = ex.getLevel().getGameTime() + parcial;
        pose.pushPose();
        if (ex.enRitual()) {
            double t = tiempo - ex.inicio();
            double p = Math.min(1.0, t / RitualAnverso.DURACION);
            pose.translate(0.5, RitualAnverso.alturaHuevo(t), 0.5);
            pose.mulPose(Axis.YP.rotationDegrees((float) (t * (3 + 25 * p * p))));
            // tiembla cada vez más
            double temblor = p * p * 0.08;
            pose.translate(Math.sin(t * 2.3) * temblor, Math.sin(t * 3.7) * temblor, Math.cos(t * 2.9) * temblor);
            float escala = (float) (1.2 + 1.3 * p);
            pose.scale(escala, escala, escala);
            luz = LightTexture.FULL_BRIGHT;
        } else {
            pose.translate(0.5, 1.15 + Math.sin(tiempo / 12.0) * 0.06, 0.5);
            pose.mulPose(Axis.YP.rotationDegrees((float) (tiempo * 2.0 % 360)));
            pose.scale(0.9f, 0.9f, 0.9f);
        }
        Minecraft.getInstance().getItemRenderer().renderStatic(objeto, ItemDisplayContext.GROUND, luz, sombra, pose, buffers,
                ex.getLevel(), (int) ex.getBlockPos().asLong());
        pose.popPose();
    }

    @Override
    public boolean shouldRenderOffScreen(Exhibidor.Entidad ex) {
        return ex.enRitual();
    }

    @Override
    public int getViewDistance() {
        return 128;
    }
}
