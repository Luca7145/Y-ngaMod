package com.lucarita.yonga.client.criaturas;

import com.lucarita.yonga.YongaMain;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Mob;

/**
 * El renderer de las criaturas: dibuja su modelo de Bedrock y elige la animación con las de Blockbench que tenga:
 *   "death" al morir (y se queda en el último fotograma), "walk" al andar (más o menos según lo rápido que vaya),
 *   "idle" quieta (o la que pida la criatura si es AnimadaPropia: "sit", "jump"...), "attack" al atacar (si la criatura es Atacante) y "hit" encima de lo demás al recibir un golpe.
 *   Si falta alguna, no pasa nada.
 * Con el destello rojo de vanilla al recibir daño.
 */
public class CriaturaRenderer<T extends Mob> extends EntityRenderer<T> {

    private final String nombre;
    private final ResourceLocation textura;
    private final java.util.Map<String, ResourceLocation> variantes = new java.util.HashMap<>();
    private final float escala;

    public CriaturaRenderer(EntityRendererProvider.Context contexto, String nombre, float sombra, float escala) {
        super(contexto);
        this.nombre = nombre;
        this.textura = new ResourceLocation(YongaMain.MOD_ID, "textures/entity/criaturas/" + nombre + ".png");
        this.shadowRadius = sombra;
        this.escala = escala;
    }

    public static <T extends Mob> EntityRendererProvider<T> de(String nombre, float sombra) {
        return contexto -> new CriaturaRenderer<>(contexto, nombre, sombra, 1.0f);
    }

    @Override
    public void render(T mob, float giro, float parcial, PoseStack pose, MultiBufferSource buffers, int luz) {
        ModeloBedrock modelo = ModeloBedrock.modelo(nombre);
        var anims = ModeloBedrock.animaciones(nombre);
        float segundos = (mob.tickCount + parcial) / 20f;
        ModeloBedrock.Pose animada = new ModeloBedrock.Pose();

        if (mob.deathTime > 0) {
            animada.aplicar(anims.get("death"), (mob.deathTime + parcial) / 20f, 1.0f);
        } else {
            // atacando: el ataque manda y lo demás se apaga (con una pequeña transición al entrar y al salir)
            float ataque = mob instanceof com.lucarita.yonga.modulos.criaturas.Atacante atacante ? atacante.segundosAtaque(parcial) : -1;
            ModeloBedrock.Animacion animAtaque = anims.get("attack");
            float pesoAtaque = 0;
            if (ataque >= 0 && animAtaque != null) {
                pesoAtaque = Math.max(0, Math.min(1, Math.min(ataque / 0.08f, (animAtaque.duracion - ataque) / 0.15f)));
            }
            float resto = 1.0f - pesoAtaque;
            String propia = mob instanceof com.lucarita.yonga.modulos.criaturas.AnimadaPropia p ? p.animacionBase(parcial) : null;
            if (propia != null && anims.containsKey(propia)) {
                // sentada, saltando, cargando...: la que pida la criatura, en vez de andar o estar quieta
                animada.aplicar(anims.get(propia), segundos, resto);
            } else {
                float velocidad = Math.min(1.0f, mob.walkAnimation.speed(parcial) * 2.5f);
                float andar = velocidad > 0.05f ? velocidad : 0f;
                if (andar > 0) {
                    // el ciclo de andar va al ritmo de los pasos (posición de la animación de patas de vanilla)
                    animada.aplicar(anims.get("walk"), mob.walkAnimation.position(parcial) * 0.15f, andar * resto);
                }
                animada.aplicar(anims.get("idle"), segundos, (1.0f - andar) * resto);
            }
            if (pesoAtaque > 0) animada.aplicar(animAtaque, ataque, pesoAtaque);
            if (mob.hurtTime > 0) {
                animada.aplicar(anims.get("hit"), (10 - mob.hurtTime + parcial) / 20f, 1.0f);
            }
        }

        pose.pushPose();
        if (mob instanceof com.lucarita.yonga.modulos.criaturas.Enterrable enterrable) {
            // enterrada: hundida en el suelo, que solo asome la parte de arriba
            pose.translate(0, -enterrable.hundimiento(parcial) * mob.getBbHeight() * 0.7f, 0);
        }
        float cuerpo = Mth.rotLerp(parcial, mob.yBodyRotO, mob.yBodyRot);
        pose.mulPose(Axis.YP.rotationDegrees(180.0f - cuerpo));
        if (mob.isBaby()) pose.scale(0.5f, 0.5f, 0.5f);
        if (escala != 1.0f) pose.scale(escala, escala, escala);
        int sombra = LivingEntityRenderer.getOverlayCoords(mob, 0.0f);
        modelo.dibujar(pose, buffers.getBuffer(RenderType.entityCutoutNoCull(getTextureLocation(mob))), animada, luz, sombra, 1, 1, 1, 1);
        pose.popPose();
        // la rienda (MobRenderer la dibuja solo, pero este renderer no hereda de él)
        net.minecraft.world.entity.Entity atadoA = mob.getLeashHolder();
        if (atadoA != null) dibujarRienda(mob, parcial, pose, buffers, atadoA);
        super.render(mob, giro, parcial, pose, buffers, luz);
    }

    /** Que se dibuje también si se ve a quien la lleva atada (aunque ella quede fuera de la pantalla). */
    @Override
    public boolean shouldRender(T mob, net.minecraft.client.renderer.culling.Frustum vista, double x, double y, double z) {
        if (super.shouldRender(mob, vista, x, y, z)) return true;
        net.minecraft.world.entity.Entity atadoA = mob.getLeashHolder();
        return atadoA != null && vista.isVisible(atadoA.getBoundingBoxForCulling());
    }

    // ---- La rienda: igual que la de MobRenderer de Minecraft 1.20.1 ----

    private void dibujarRienda(T mob, float parcial, PoseStack pose, MultiBufferSource buffers, net.minecraft.world.entity.Entity atadoA) {
        pose.pushPose();
        net.minecraft.world.phys.Vec3 mano = atadoA.getRopeHoldPosition(parcial);
        double angulo = Mth.lerp(parcial, mob.yBodyRotO, mob.yBodyRot) * (Math.PI / 180.0) + Math.PI / 2.0;
        net.minecraft.world.phys.Vec3 enganche = mob.getLeashOffset(parcial);
        double dx = Math.cos(angulo) * enganche.z + Math.sin(angulo) * enganche.x;
        double dz = Math.sin(angulo) * enganche.z - Math.cos(angulo) * enganche.x;
        double x0 = Mth.lerp(parcial, mob.xo, mob.getX()) + dx;
        double y0 = Mth.lerp(parcial, mob.yo, mob.getY()) + enganche.y;
        double z0 = Mth.lerp(parcial, mob.zo, mob.getZ()) + dz;
        pose.translate(dx, enganche.y, dz);
        float fx = (float) (mano.x - x0), fy = (float) (mano.y - y0), fz = (float) (mano.z - z0);
        com.mojang.blaze3d.vertex.VertexConsumer vertices = buffers.getBuffer(RenderType.leash());
        org.joml.Matrix4f matriz = pose.last().pose();
        float grosor = Mth.invSqrt(fx * fx + fz * fz) * 0.025F / 2.0F;
        float ax = fz * grosor, az = fx * grosor;
        net.minecraft.core.BlockPos aqui = net.minecraft.core.BlockPos.containing(mob.getEyePosition(parcial));
        net.minecraft.core.BlockPos alli = net.minecraft.core.BlockPos.containing(atadoA.getEyePosition(parcial));
        int luzAqui = getBlockLightLevel(mob, aqui);
        int luzAlli = atadoA.isOnFire() ? 15 : atadoA.level().getBrightness(net.minecraft.world.level.LightLayer.BLOCK, alli);
        int cieloAqui = mob.level().getBrightness(net.minecraft.world.level.LightLayer.SKY, aqui);
        int cieloAlli = mob.level().getBrightness(net.minecraft.world.level.LightLayer.SKY, alli);
        for (int i = 0; i <= 24; i++) tramo(vertices, matriz, fx, fy, fz, luzAqui, luzAlli, cieloAqui, cieloAlli, 0.025F, 0.025F, ax, az, i, false);
        for (int i = 24; i >= 0; i--) tramo(vertices, matriz, fx, fy, fz, luzAqui, luzAlli, cieloAqui, cieloAlli, 0.025F, 0.0F, ax, az, i, true);
        pose.popPose();
    }

    private static void tramo(com.mojang.blaze3d.vertex.VertexConsumer v, org.joml.Matrix4f m, float x, float y, float z,
                              int luz0, int luz1, int cielo0, int cielo1, float alto1, float alto2, float ax, float az,
                              int i, boolean al_reves) {
        float t = i / 24.0F;
        int luz = net.minecraft.client.renderer.LightTexture.pack((int) Mth.lerp(t, luz0, luz1), (int) Mth.lerp(t, cielo0, cielo1));
        float tono = i % 2 == (al_reves ? 1 : 0) ? 0.7F : 1.0F;
        float r = 0.5F * tono, g = 0.4F * tono, b = 0.3F * tono;
        float px = x * t;
        float py = y > 0.0F ? y * t * t : y - y * (1.0F - t) * (1.0F - t);
        float pz = z * t;
        v.vertex(m, px - ax, py + alto2, pz + az).color(r, g, b, 1.0F).uv2(luz).endVertex();
        v.vertex(m, px + ax, py + alto1 - alto2, pz - az).color(r, g, b, 1.0F).uv2(luz).endVertex();
    }

    @Override
    public ResourceLocation getTextureLocation(T mob) {
        if (mob instanceof com.lucarita.yonga.modulos.criaturas.AnimadaPropia p && p.variante() != null) {
            return variantes.computeIfAbsent(p.variante(), v ->
                    new ResourceLocation(YongaMain.MOD_ID, "textures/entity/criaturas/" + nombre + "_" + v + ".png"));
        }
        return textura;
    }
}
