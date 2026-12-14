package com.lucarita.yonga.client.fe;

import com.lucarita.yonga.YongaMain;
import com.lucarita.yonga.modulos.fe.anverso.RitualAnverso;
import com.lucarita.yonga.modulos.fe.red.IntroAnversoPacket;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderGuiEvent;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.client.event.ViewportEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.joml.Matrix4f;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * Lo que se VE en la invocación del Anverso (ver RitualAnverso): la cámara tiembla, el cielo se oscurece, se
 * AGRIETA desde lo más alto hacia el horizonte (grietas negras con el borde rojo encendido) y, al estallar el huevo,
 * un destello que lo llena todo. Lo cuenta el tiempo desde que empezó (el paquete trae el tick de inicio).
 */
@Mod.EventBusSubscriber(modid = YongaMain.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
public final class ClienteAnverso {

    private static final int FIN = RitualAnverso.DURACION;
    private static final int APAGADO = 90;        // ticks que tarda en irse todo tras el estallido (hasta que exista el jefe)
    private static final float RADIO_CIELO = 90f;

    private static BlockPos centro;
    private static long inicio = Long.MIN_VALUE;
    private static ResourceKey<Level> mundo;
    private static List<float[]> grietas = List.of();   // segmentos: {dx1,dy1,dz1, dx2,dy2,dz2, orden 0..1, grosor}

    private ClienteAnverso() {}

    public static void recibir(IntroAnversoPacket p) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) return;
        if (p.centro().equals(centro) && p.inicio() == inicio) return;
        centro = p.centro();
        inicio = p.inicio();
        mundo = mc.level.dimension();
        grietas = hacerGrietas(new Random(centro.asLong() ^ inicio));
    }

    /** Ticks desde el inicio (con la fracción del frame), o -1 si no hay nada que mostrar. */
    private static double tiempo(float parcial) {
        Minecraft mc = Minecraft.getInstance();
        if (centro == null || mc.level == null || mc.level.dimension() != mundo) return -1;
        double t = mc.level.getGameTime() - inicio + parcial;
        if (t < 0 || t > FIN + APAGADO) {
            if (t > FIN + APAGADO) centro = null;
            return -1;
        }
        return t;
    }

    // ---------- con el Anverso vivo, el cielo sigue roto (y se cura al morir) ----------
    private static com.lucarita.yonga.modulos.fe.anverso.Anverso jefe;

    @SubscribeEvent
    public static void alTickCliente(net.minecraftforge.event.TickEvent.ClientTickEvent evento) {
        if (evento.phase != net.minecraftforge.event.TickEvent.Phase.END) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null) {
            jefe = null;
            return;
        }
        if (jefe != null && (jefe.isRemoved() || jefe.level() != mc.level)) jefe = null;
        if (mc.level.getGameTime() % 10 == 0) {
            var lista = mc.level.getEntitiesOfClass(com.lucarita.yonga.modulos.fe.anverso.Anverso.class,
                    mc.player.getBoundingBox().inflate(256));
            jefe = lista.isEmpty() ? null : lista.get(0);
            if (jefe != null && grietas.isEmpty()) grietas = hacerGrietas(new Random(jefe.altar().asLong()));
        }
    }

    /** Lo que queda de cielo roto por el jefe (1 = todo; baja mientras muere). */
    private static double porJefe() {
        if (jefe == null) return 0;
        return jefe.deathTime > 0 ? Math.max(0, 1.0 - jefe.deathTime / 140.0) : 1.0;
    }

    private static double oscuroTotal(double t) {
        double o = t >= 0 ? oscuridad(t) : 0;
        if (jefe != null) o = Math.max(o, (jefe.fase() == 3 ? 0.92 : 0.8) * porJefe());
        return o;
    }

    private static double abiertoTotal(double t) {
        return Math.max(t >= 0 ? grieta(t) : 0, porJefe());
    }

    private static double brilloTotal(double t) {
        double b = t >= 0 ? brilloGrieta(t) : 0;
        if (jefe != null) b = Math.max(b, (jefe.fase() == 3 ? 0.95 : 0.75) * porJefe());
        return b;
    }

    private static double cerca() {
        if (centro == null) return 0.5;
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) return 0;
        double d = Math.sqrt(mc.player.blockPosition().distSqr(centro));
        return Math.max(0.15, 1.0 - d / 160.0);
    }

    private static double suave(double x) {
        x = Math.max(0, Math.min(1, x));
        return x * x * (3 - 2 * x);
    }

    /** Lo oscuro que está el cielo (0..1). */
    private static double oscuridad(double t) {
        double subir = suave(t / 200.0) * 0.8;
        if (t > FIN) subir *= 1.0 - suave((t - FIN - 20) / (APAGADO - 20.0));
        return subir;
    }

    /** Cuánto se ha abierto el cielo (0..1); tras el estallido, las grietas brillan más y luego se apagan. */
    private static double grieta(double t) {
        return suave((t - 140) / 110.0);
    }

    private static double brilloGrieta(double t) {
        if (t < FIN) return 0.75;
        double destello = 1.0 - suave((t - FIN) / 25.0) * 0.25;
        return destello * (1.0 - suave((t - FIN - 30) / (APAGADO - 30.0)));
    }

    // ------------------------------------------------------------------ el temblor de la cámara

    @SubscribeEvent
    public static void alCamara(ViewportEvent.ComputeCameraAngles evento) {
        double t = tiempo((float) evento.getPartialTick());
        if (t < 0) {
            // durante la pelea, un temblor leve que no para (más en la última fase)
            if (jefe == null || porJefe() <= 0) return;
            double f = (jefe.fase() == 3 ? 0.35 : 0.12) * porJefe() + (jefe.deathTime > 0 ? 1.5 * porJefe() : 0);
            double e = jefe.tickCount + evento.getPartialTick();
            evento.setYaw(evento.getYaw() + (float) (f * Math.sin(e * 1.9) * 0.6));
            evento.setPitch(evento.getPitch() + (float) (f * Math.sin(e * 2.7 + 2.0) * 0.6));
            evento.setRoll(evento.getRoll() + (float) (f * Math.sin(e * 3.3) * 0.6));
            return;
        }
        double fuerza;
        if (t < 60) fuerza = 0.3 * t / 60;
        else if (t < 140) fuerza = 0.3 + 0.5 * (t - 60) / 80;
        else if (t < FIN) fuerza = 0.8 + 1.4 * (t - 140) / (FIN - 140);
        else fuerza = 4.0 * (1.0 - suave((t - FIN) / 50.0));
        fuerza *= cerca();
        evento.setYaw(evento.getYaw() + (float) (fuerza * (Math.sin(t * 1.9) + Math.sin(t * 4.3 + 1.0) * 0.6) * 0.6));
        evento.setPitch(evento.getPitch() + (float) (fuerza * (Math.sin(t * 2.7 + 2.0) + Math.sin(t * 5.1) * 0.5) * 0.6));
        evento.setRoll(evento.getRoll() + (float) (fuerza * Math.sin(t * 3.3 + 0.5) * 0.8));
    }

    @SubscribeEvent
    public static void alNiebla(ViewportEvent.ComputeFogColor evento) {
        double t = tiempo((float) evento.getPartialTick());
        if (t < 0 && porJefe() <= 0) return;
        float o = (float) oscuroTotal(t);
        evento.setRed(evento.getRed() * (1 - o * 0.75f) + 0.08f * o);
        evento.setGreen(evento.getGreen() * (1 - o * 0.9f));
        evento.setBlue(evento.getBlue() * (1 - o * 0.85f) + 0.02f * o);
    }

    // ------------------------------------------------------------------ el cielo: oscuridad y grietas

    @SubscribeEvent
    public static void alDibujarMundo(RenderLevelStageEvent evento) {
        if (evento.getStage() != RenderLevelStageEvent.Stage.AFTER_SKY) return;
        double t = tiempo(evento.getPartialTick());
        if (t < 0 && porJefe() <= 0) return;
        float o = (float) oscuroTotal(t);
        double abierto = abiertoTotal(t), brillo = brilloTotal(t);
        boolean hayGrietas = abierto > 0 && brillo > 0.01;
        if (o <= 0.01f && !hayGrietas) return;
        Matrix4f m = evento.getPoseStack().last().pose();
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.disableCull();
        RenderSystem.depthMask(false);
        RenderSystem.setShader(GameRenderer::getPositionColorShader);
        BufferBuilder b = Tesselator.getInstance().getBuilder();
        b.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);

        // 1) una cúpula oscura (rojiza) que tapa el cielo poco a poco
        if (o > 0.01f) {
            int anillos = 8, gajos = 16;
            for (int i = 0; i < anillos; i++) {
                double f1 = Math.PI * i / anillos, f2 = Math.PI * (i + 1) / anillos;
                for (int j = 0; j < gajos; j++) {
                    double a1 = 2 * Math.PI * j / gajos, a2 = 2 * Math.PI * (j + 1) / gajos;
                    vertice(b, m, f1, a1, RADIO_CIELO, 12, 0, 4, o);
                    vertice(b, m, f1, a2, RADIO_CIELO, 12, 0, 4, o);
                    vertice(b, m, f2, a2, RADIO_CIELO, 12, 0, 4, o);
                    vertice(b, m, f2, a1, RADIO_CIELO, 12, 0, 4, o);
                }
            }
        }
        // 2) las grietas: borde negro ancho, resplandor rojo y núcleo encendido
        if (hayGrietas) {
            float r = RADIO_CIELO - 2;
            for (float[] s : grietas) {
                if (s[6] > abierto) continue;
                double crecido = Math.min(1.0, (abierto - s[6]) * 12);       // cada tramo se estira al aparecer
                Vector3f p1 = new Vector3f(s[0], s[1], s[2]).mul(r);
                Vector3f p2 = new Vector3f(s[0], s[1], s[2]).lerp(new Vector3f(s[3], s[4], s[5]), (float) crecido).normalize().mul(r);
                float g = s[7];
                tramo(b, m, p1, p2, g * 3.2f, 0, 0, 0, (float) (0.85 * brillo));
                tramo(b, m, p1, p2, g * 1.6f, 170, 10, 30, (float) (0.55 * brillo));
                tramo(b, m, p1, p2, g * 0.55f, 255, 90, 70, (float) (0.95 * brillo));
            }
        }
        BufferUploader.drawWithShader(b.end());
        RenderSystem.depthMask(true);
        RenderSystem.enableCull();
        RenderSystem.disableBlend();
    }

    private static void vertice(BufferBuilder b, Matrix4f m, double polar, double azimut, float r, int rojo, int verde, int azul, float alfa) {
        float x = (float) (Math.sin(polar) * Math.cos(azimut) * r);
        float y = (float) (Math.cos(polar) * r);
        float z = (float) (Math.sin(polar) * Math.sin(azimut) * r);
        b.vertex(m, x, y, z).color(rojo, verde, azul, (int) (alfa * 255)).endVertex();
    }

    private static void tramo(BufferBuilder b, Matrix4f m, Vector3f p1, Vector3f p2, float ancho, int rojo, int verde, int azul, float alfa) {
        Vector3f dir = new Vector3f(p2).sub(p1);
        if (dir.lengthSquared() < 1.0e-4f) return;
        Vector3f lado = new Vector3f(dir).cross(p1).normalize().mul(ancho * 0.5f);
        int a = (int) (Math.max(0, Math.min(1, alfa)) * 255);
        b.vertex(m, p1.x + lado.x, p1.y + lado.y, p1.z + lado.z).color(rojo, verde, azul, a).endVertex();
        b.vertex(m, p1.x - lado.x, p1.y - lado.y, p1.z - lado.z).color(rojo, verde, azul, a).endVertex();
        b.vertex(m, p2.x - lado.x, p2.y - lado.y, p2.z - lado.z).color(rojo, verde, azul, a).endVertex();
        b.vertex(m, p2.x + lado.x, p2.y + lado.y, p2.z + lado.z).color(rojo, verde, azul, a).endVertex();
    }

    /** Grietas que nacen en lo más alto del cielo y bajan hacia el horizonte, con ramas. */
    private static List<float[]> hacerGrietas(Random azar) {
        List<float[]> lista = new ArrayList<>();
        int principales = 7;
        for (int i = 0; i < principales; i++) {
            double azimut = 2 * Math.PI * i / principales + azar.nextGaussian() * 0.2;
            rama(lista, azar, 0.03, azimut, 0.0, 1.35 + azar.nextDouble() * 0.15, 2.4f, 2);
        }
        return lista;
    }

    private static void rama(List<float[]> lista, Random azar, double polar, double azimut, double orden, double polarFin,
                             float grosor, int profundidad) {
        double paso = 0.055;
        int pasos = (int) ((polarFin - polar) / paso);
        Vector3f antes = direccion(polar, azimut);
        double deriva = azar.nextGaussian() * 0.03;          // hacia dónde tuerce (cambia poco a poco)
        for (int k = 0; k < pasos; k++) {
            polar += paso * (0.7 + azar.nextDouble() * 0.6);
            deriva = deriva * 0.8 + azar.nextGaussian() * 0.025;
            azimut += (deriva + azar.nextGaussian() * 0.03) / Math.max(Math.sin(polar), 0.25) * 0.35;
            Vector3f ahora = direccion(polar, azimut);
            double o = orden + (1.0 - orden) * k / (double) pasos * 0.9;
            float g = grosor * (1.0f - 0.55f * k / pasos);
            lista.add(new float[]{antes.x, antes.y, antes.z, ahora.x, ahora.y, ahora.z, (float) o, g});
            if (profundidad > 0 && azar.nextFloat() < 0.12f) {
                rama(lista, azar, polar, azimut + (azar.nextBoolean() ? 1 : -1) * (0.12 + azar.nextDouble() * 0.15),
                        o, Math.min(1.45, polar + 0.25 + azar.nextDouble() * 0.35), g * 0.6f, profundidad - 1);
            }
            antes = ahora;
        }
    }

    private static Vector3f direccion(double polar, double azimut) {
        return new Vector3f((float) (Math.sin(polar) * Math.cos(azimut)), (float) Math.cos(polar), (float) (Math.sin(polar) * Math.sin(azimut)));
    }

    // ------------------------------------------------------------------ el destello del estallido

    @SubscribeEvent
    public static void alDibujarPantalla(RenderGuiEvent.Post evento) {
        double t = tiempo(evento.getPartialTick());
        if (t < FIN || t > FIN + 40) return;
        double a = (1.0 - (t - FIN) / 40.0);
        a = a * a * cerca();
        int alfa = (int) (Math.min(1, a) * 235);
        var g = evento.getGuiGraphics();
        g.fill(0, 0, g.guiWidth(), g.guiHeight(), (alfa << 24) | (255 << 16) | (215 << 8) | 215);
    }
}
