package com.lucarita.yonga.client.criaturas;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.lucarita.yonga.YongaMain;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceManagerReloadListener;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.joml.Vector3f;

import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.TreeMap;

/**
 * Lee y dibuja los modelos y animaciones de Blockbench en formato BEDROCK (los .geo.json y .animation.json tal
 * cual salen de Blockbench), para no tener que pasarlos a Java a mano. Soporta lo que usan nuestros mobs:
 *   · huesos con padre, pivote y giro; cubos con UV por cara (también decimales y tamaños negativos = espejo)
 *     o con UV de caja, y cubos girados sobre su propio pivote;
 *   · animaciones con fotogramas (giro, posición y escala), interpolación lineal, en bucle, una vez o
 *     "hold_on_last_frame". Las expresiones Molang (texto) no se entienden y cuentan como 0.
 * El hueso llamado "hitbox" no se dibuja (es la caja de choque).
 *
 * Archivos de cada criatura (con su nombre, p. ej. "pequemico"):
 *   assets/yonga/geo/NOMBRE.geo.json · assets/yonga/animations/NOMBRE.animation.json ·
 *   assets/yonga/textures/entity/criaturas/NOMBRE.png
 * Se vuelven a leer al recargar los recursos (F3+T), así que se pueden retocar sin reiniciar.
 *
 * Ejes: como hacen Blockbench y GeckoLib, al cargar se da la vuelta a la X (Bedrock la tiene al revés que Java):
 * los cubos y pivotes van en espejo, los giros cambian de signo en X e Y y las posiciones animadas en X. Así cada cara
 * del modelo queda donde se ve en Blockbench. Y arriba, en píxeles/16; el renderer gira 180-yaw, como vanilla.
 */
public final class ModeloBedrock {

    private static final org.slf4j.Logger LOG = com.mojang.logging.LogUtils.getLogger();

    // ------------------------------------------------------------------ cache (se vacía al recargar recursos)
    private static final Map<String, ModeloBedrock> MODELOS = new HashMap<>();
    private static final Map<String, Map<String, Animacion>> ANIMACIONES = new HashMap<>();

    public static final ResourceManagerReloadListener RECARGA = gestor -> {
        MODELOS.clear();
        ANIMACIONES.clear();
    };

    public static ModeloBedrock modelo(String nombre) {
        return MODELOS.computeIfAbsent(nombre, n -> {
            JsonObject raiz = leer(new ResourceLocation(YongaMain.MOD_ID, "geo/" + n + ".geo.json"));
            return raiz == null ? new ModeloBedrock(List.of(), 64, 64) : desdeJson(raiz);
        });
    }

    public static Map<String, Animacion> animaciones(String nombre) {
        return ANIMACIONES.computeIfAbsent(nombre, n -> {
            JsonObject raiz = leer(new ResourceLocation(YongaMain.MOD_ID, "animations/" + n + ".animation.json"));
            Map<String, Animacion> mapa = new HashMap<>();
            if (raiz == null || !raiz.has("animations")) return mapa;
            for (var e : raiz.getAsJsonObject("animations").entrySet()) {
                mapa.put(e.getKey(), Animacion.desdeJson(e.getValue().getAsJsonObject()));
            }
            return mapa;
        });
    }

    private static JsonObject leer(ResourceLocation donde) {
        Optional<Resource> recurso = Minecraft.getInstance().getResourceManager().getResource(donde);
        if (recurso.isEmpty()) {
            LOG.warn("No encuentro {}", donde);
            return null;
        }
        try (Reader lector = new InputStreamReader(recurso.get().open(), StandardCharsets.UTF_8)) {
            return JsonParser.parseReader(lector).getAsJsonObject();
        } catch (Exception e) {
            LOG.error("No puedo leer {}", donde, e);
            return null;
        }
    }

    // ------------------------------------------------------------------ el modelo

    public record Cara(float u0, float v0, float u1, float v1) {}

    /** Un cubo: esquina mínima, tamaño, crecimiento (inflate) y las seis caras (null = sin cara). */
    public record Cubo(Vector3f desde, Vector3f tamano, float crece, Map<String, Cara> caras, Vector3f pivote, Vector3f giro) {}

    public static final class Hueso {
        public final String nombre;
        final String padre;
        final Vector3f pivote;
        final Vector3f giro;              // ya en grados de Minecraft Java (X e Y cambiados de signo)
        final List<Cubo> cubos = new ArrayList<>();
        final List<Hueso> hijos = new ArrayList<>();

        Hueso(String nombre, String padre, Vector3f pivote, Vector3f giro) {
            this.nombre = nombre;
            this.padre = padre;
            this.pivote = pivote;
            this.giro = giro;
        }
    }

    private final List<Hueso> raices;
    private final float anchoTextura, altoTextura;

    private ModeloBedrock(List<Hueso> raices, float anchoTextura, float altoTextura) {
        this.raices = raices;
        this.anchoTextura = anchoTextura;
        this.altoTextura = altoTextura;
    }

    /** Bedrock tiene la X al revés que Minecraft Java: Blockbench (y GeckoLib) dan la vuelta a la X al cargar. */
    private static Vector3f espejo(Vector3f v) {
        return new Vector3f(-v.x, v.y, v.z);
    }

    private static Vector3f vec(JsonElement e, float x, float y, float z) {
        if (e == null || !e.isJsonArray()) return new Vector3f(x, y, z);
        JsonArray a = e.getAsJsonArray();
        return new Vector3f(a.get(0).getAsFloat(), a.get(1).getAsFloat(), a.get(2).getAsFloat());
    }

    private static ModeloBedrock desdeJson(JsonObject raiz) {
        JsonObject geo = raiz.getAsJsonArray("minecraft:geometry").get(0).getAsJsonObject();
        JsonObject desc = geo.getAsJsonObject("description");
        float tw = desc.has("texture_width") ? desc.get("texture_width").getAsFloat() : 64;
        float th = desc.has("texture_height") ? desc.get("texture_height").getAsFloat() : 64;
        Map<String, Hueso> huesos = new java.util.LinkedHashMap<>();
        for (JsonElement eb : geo.getAsJsonArray("bones")) {
            JsonObject b = eb.getAsJsonObject();
            String nombre = b.get("name").getAsString();
            Vector3f g = vec(b.get("rotation"), 0, 0, 0);
            Hueso h = new Hueso(nombre, b.has("parent") ? b.get("parent").getAsString() : null,
                    espejo(vec(b.get("pivot"), 0, 0, 0)), new Vector3f(-g.x, -g.y, g.z));
            if (b.has("cubes") && !nombre.equalsIgnoreCase("hitbox")) {
                for (JsonElement ec : b.getAsJsonArray("cubes")) {
                    JsonObject c = ec.getAsJsonObject();
                    Map<String, Cara> caras = new HashMap<>();
                    if (c.has("uv") && c.get("uv").isJsonObject()) {
                        for (var cara : c.getAsJsonObject("uv").entrySet()) {
                            JsonObject f = cara.getValue().getAsJsonObject();
                            JsonArray uv0 = f.getAsJsonArray("uv");
                            JsonArray tam = f.getAsJsonArray("uv_size");
                            float u = uv0.get(0).getAsFloat(), v = uv0.get(1).getAsFloat();
                            float su = tam.get(0).getAsFloat(), sv = tam.get(1).getAsFloat();
                            caras.put(cara.getKey(), new Cara(u, v, u + su, v + sv));
                        }
                    }
                    Vector3f tam = vec(c.get("size"), 0, 0, 0);
                    if (c.has("uv") && c.get("uv").isJsonArray()) {
                        // UV "de caja" (box UV): las seis caras salen de una sola esquina, como las pone Blockbench
                        JsonArray uv = c.getAsJsonArray("uv");
                        float u = uv.get(0).getAsFloat(), v = uv.get(1).getAsFloat();
                        float w = (float) Math.floor(tam.x), alto = (float) Math.floor(tam.y), d = (float) Math.floor(tam.z);
                        caras.put("north", new Cara(u + d, v + d, u + d + w, v + d + alto));
                        caras.put("east", new Cara(u, v + d, u + d, v + d + alto));
                        caras.put("south", new Cara(u + 2 * d + w, v + d, u + 2 * d + 2 * w, v + d + alto));
                        caras.put("west", new Cara(u + d + w, v + d, u + 2 * d + w, v + d + alto));
                        caras.put("up", new Cara(u + d + w, v + d, u + d, v));
                        caras.put("down", new Cara(u + d + 2 * w, v, u + d + w, v + d));
                        if (c.has("mirror") && c.get("mirror").getAsBoolean()) {
                            // en espejo (como hace Blockbench): este y oeste se cambian y todas las caras se voltean
                            Cara este = caras.get("east");
                            caras.put("east", caras.get("west"));
                            caras.put("west", este);
                            caras.replaceAll((k, f) -> new Cara(f.u1(), f.v0(), f.u0(), f.v1()));
                        }
                    }
                    float crece = c.has("inflate") ? c.get("inflate").getAsFloat() : 0;
                    Vector3f giroCubo = null, pivoteCubo = null;
                    if (c.has("rotation")) {
                        Vector3f gc = vec(c.get("rotation"), 0, 0, 0);
                        giroCubo = new Vector3f(-gc.x, -gc.y, gc.z);
                        pivoteCubo = espejo(vec(c.get("pivot"), 0, 0, 0));
                    }
                    Vector3f origen = vec(c.get("origin"), 0, 0, 0);
                    origen.x = -(origen.x + tam.x);      // en espejo, como Blockbench
                    h.cubos.add(new Cubo(origen, tam, crece, caras, pivoteCubo, giroCubo));
                }
            }
            huesos.put(nombre, h);
        }
        List<Hueso> raices = new ArrayList<>();
        for (Hueso h : huesos.values()) {
            Hueso padre = h.padre == null ? null : huesos.get(h.padre);
            if (padre != null) padre.hijos.add(h);
            else raices.add(h);
        }
        return new ModeloBedrock(raices, tw, th);
    }

    // ------------------------------------------------------------------ pose (lo que suman las animaciones)

    /** Lo que cada animación le hace a un hueso en este momento. */
    public static final class Pose {
        final Map<String, Vector3f[]> huesos = new HashMap<>();     // nombre -> {giro, posición, escala}

        Vector3f[] de(String hueso) {
            return huesos.computeIfAbsent(hueso, k -> new Vector3f[]{new Vector3f(), new Vector3f(), new Vector3f(1, 1, 1)});
        }

        /** Suma una animación en el instante t (segundos), con un peso (0..1). */
        public Pose aplicar(Animacion a, float t, float peso) {
            if (a == null || peso <= 0) return this;
            float tiempo = a.tiempoEn(t);
            for (var e : a.canales.entrySet()) {
                Vector3f[] d = de(e.getKey());
                Canal[] c = e.getValue();
                if (a.anula) {
                    // "override_previous_animation": lo que ya hubiera en estos huesos se va apagando
                    if (c[0] != null) d[0].mul(1 - peso);
                    if (c[1] != null) d[1].mul(1 - peso);
                    if (c[2] != null) d[2].set(1 + (d[2].x - 1) * (1 - peso), 1 + (d[2].y - 1) * (1 - peso), 1 + (d[2].z - 1) * (1 - peso));
                }
                if (c[0] != null) {
                    Vector3f g = c[0].en(tiempo);
                    d[0].add(-g.x * peso, -g.y * peso, g.z * peso);
                }
                if (c[1] != null) {
                    Vector3f p = c[1].en(tiempo);
                    d[1].add(-p.x * peso, p.y * peso, p.z * peso);
                }
                if (c[2] != null) {
                    Vector3f s = c[2].en(tiempo);
                    d[2].mul(1 + (s.x - 1) * peso, 1 + (s.y - 1) * peso, 1 + (s.z - 1) * peso);
                }
            }
            return this;
        }
    }

    // ------------------------------------------------------------------ dibujar

    public void dibujar(PoseStack pose, VertexConsumer vc, Pose animada, int luz, int sombra, float r, float g, float b, float a) {
        for (Hueso h : raices) hueso(h, pose, vc, animada, luz, sombra, r, g, b, a);
    }

    private void hueso(Hueso h, PoseStack pose, VertexConsumer vc, Pose animada, int luz, int sombra, float r, float g, float b, float a) {
        Vector3f[] anim = animada.huesos.get(h.nombre);
        pose.pushPose();
        float px = h.pivote.x / 16f, py = h.pivote.y / 16f, pz = h.pivote.z / 16f;
        if (anim != null) pose.translate(anim[1].x / 16f, anim[1].y / 16f, anim[1].z / 16f);
        pose.translate(px, py, pz);
        float gx = h.giro.x + (anim != null ? anim[0].x : 0);
        float gy = h.giro.y + (anim != null ? anim[0].y : 0);
        float gz = h.giro.z + (anim != null ? anim[0].z : 0);
        if (gz != 0) pose.mulPose(Axis.ZP.rotationDegrees(gz));
        if (gy != 0) pose.mulPose(Axis.YP.rotationDegrees(gy));
        if (gx != 0) pose.mulPose(Axis.XP.rotationDegrees(gx));
        if (anim != null) pose.scale(anim[2].x, anim[2].y, anim[2].z);
        pose.translate(-px, -py, -pz);
        for (Cubo c : h.cubos) cubo(c, pose, vc, luz, sombra, r, g, b, a);
        for (Hueso hijo : h.hijos) hueso(hijo, pose, vc, animada, luz, sombra, r, g, b, a);
        pose.popPose();
    }

    private void cubo(Cubo c, PoseStack pose, VertexConsumer vc, int luz, int sombra, float r, float g, float b, float a) {
        if (c.giro() != null) {
            // un cubo girado sobre su propio pivote
            pose.pushPose();
            pose.translate(c.pivote().x / 16f, c.pivote().y / 16f, c.pivote().z / 16f);
            if (c.giro().z != 0) pose.mulPose(Axis.ZP.rotationDegrees(c.giro().z));
            if (c.giro().y != 0) pose.mulPose(Axis.YP.rotationDegrees(c.giro().y));
            if (c.giro().x != 0) pose.mulPose(Axis.XP.rotationDegrees(c.giro().x));
            pose.translate(-c.pivote().x / 16f, -c.pivote().y / 16f, -c.pivote().z / 16f);
            caras(c, pose, vc, luz, sombra, r, g, b, a);
            pose.popPose();
        } else {
            caras(c, pose, vc, luz, sombra, r, g, b, a);
        }
    }

    private void caras(Cubo c, PoseStack pose, VertexConsumer vc, int luz, int sombra, float r, float g, float b, float a) {
        Matrix4f m = pose.last().pose();
        Matrix3f n = pose.last().normal();
        float x0 = (c.desde().x - c.crece()) / 16f, y0 = (c.desde().y - c.crece()) / 16f, z0 = (c.desde().z - c.crece()) / 16f;
        float x1 = (c.desde().x + c.tamano().x + c.crece()) / 16f, y1 = (c.desde().y + c.tamano().y + c.crece()) / 16f,
                z1 = (c.desde().z + c.tamano().z + c.crece()) / 16f;
        // Cada cara: sus 4 esquinas en el orden (arriba-izq, arriba-der, abajo-der, abajo-izq) vistas desde fuera
        cara(c, "north", m, n, vc, 0, 0, -1, new float[][]{{x1, y1, z0}, {x0, y1, z0}, {x0, y0, z0}, {x1, y0, z0}}, luz, sombra, r, g, b, a);
        cara(c, "south", m, n, vc, 0, 0, 1, new float[][]{{x0, y1, z1}, {x1, y1, z1}, {x1, y0, z1}, {x0, y0, z1}}, luz, sombra, r, g, b, a);
        cara(c, "east", m, n, vc, 1, 0, 0, new float[][]{{x1, y1, z1}, {x1, y1, z0}, {x1, y0, z0}, {x1, y0, z1}}, luz, sombra, r, g, b, a);
        cara(c, "west", m, n, vc, -1, 0, 0, new float[][]{{x0, y1, z0}, {x0, y1, z1}, {x0, y0, z1}, {x0, y0, z0}}, luz, sombra, r, g, b, a);
        // arriba y abajo: Blockbench guarda su UV "al revés" (con tamaño negativo); el punto de inicio del UV va en
        // la esquina (-X, -Z) de arriba y en la (-X, +Z) de abajo, igual que en los modelos de Minecraft Java
        cara(c, "up", m, n, vc, 0, 1, 0, new float[][]{{x0, y1, z0}, {x1, y1, z0}, {x1, y1, z1}, {x0, y1, z1}}, luz, sombra, r, g, b, a);
        cara(c, "down", m, n, vc, 0, -1, 0, new float[][]{{x0, y0, z1}, {x1, y0, z1}, {x1, y0, z0}, {x0, y0, z0}}, luz, sombra, r, g, b, a);
    }

    private void cara(Cubo c, String nombre, Matrix4f m, Matrix3f n, VertexConsumer vc, float nx, float ny, float nz,
                      float[][] esquinas, int luz, int sombra, float r, float g, float b, float a) {
        Cara f = c.caras().get(nombre);
        if (f == null) return;
        float u0 = f.u0() / anchoTextura, v0 = f.v0() / altoTextura, u1 = f.u1() / anchoTextura, v1 = f.v1() / altoTextura;
        float[][] uv = {{u0, v0}, {u1, v0}, {u1, v1}, {u0, v1}};
        // el orden de los vértices, antihorario visto desde fuera: arriba-izq, abajo-izq, abajo-der, arriba-der
        int[] orden = {0, 3, 2, 1};
        for (int i : orden) {
            float[] p = esquinas[i];
            vc.vertex(m, p[0], p[1], p[2]).color(r, g, b, a).uv(uv[i][0], uv[i][1]).overlayCoords(sombra).uv2(luz)
                    .normal(n, nx, ny, nz).endVertex();
        }
    }

    // ------------------------------------------------------------------ animaciones

    /** Un canal (giro, posición o escala): fotogramas ordenados por tiempo, con interpolación lineal. */
    static final class Canal {
        final TreeMap<Float, Vector3f> claves = new TreeMap<>();

        Vector3f en(float t) {
            if (claves.isEmpty()) return new Vector3f();
            var antes = claves.floorEntry(t);
            var despues = claves.ceilingEntry(t);
            if (antes == null) return new Vector3f(despues.getValue());
            if (despues == null || despues.getKey().equals(antes.getKey())) return new Vector3f(antes.getValue());
            float f = (t - antes.getKey()) / (despues.getKey() - antes.getKey());
            return new Vector3f(antes.getValue()).lerp(despues.getValue(), f);
        }

        static Vector3f valor(JsonElement e, float porDefecto) {
            if (e == null) return new Vector3f(porDefecto);
            if (e.isJsonPrimitive()) {
                float v = e.getAsJsonPrimitive().isNumber() ? e.getAsFloat() : porDefecto;   // Molang: no
                return new Vector3f(v);
            }
            if (e.isJsonArray()) {
                JsonArray a = e.getAsJsonArray();
                float[] v = new float[3];
                for (int i = 0; i < 3; i++) {
                    JsonElement x = a.get(Math.min(i, a.size() - 1));
                    v[i] = x.isJsonPrimitive() && x.getAsJsonPrimitive().isNumber() ? x.getAsFloat() : (porDefecto == 1 ? 1 : 0);
                }
                return new Vector3f(v[0], v[1], v[2]);
            }
            JsonObject o = e.getAsJsonObject();
            if (o.has("vector")) return valor(o.get("vector"), porDefecto);
            if (o.has("post")) return valor(o.get("post"), porDefecto);
            if (o.has("pre")) return valor(o.get("pre"), porDefecto);
            return new Vector3f(porDefecto);
        }

        static Canal desdeJson(JsonElement e, float porDefecto) {
            Canal c = new Canal();
            if (e.isJsonObject()) {
                JsonObject o = e.getAsJsonObject();
                boolean sonTiempos = !o.has("vector") && !o.has("pre") && !o.has("post");
                if (sonTiempos) {
                    for (var k : o.entrySet()) {
                        try {
                            c.claves.put(Float.parseFloat(k.getKey()), valor(k.getValue(), porDefecto));
                        } catch (NumberFormatException ignorada) {
                            // no es un tiempo
                        }
                    }
                    return c;
                }
            }
            c.claves.put(0f, valor(e, porDefecto));
            return c;
        }
    }

    public static final class Animacion {
        final Map<String, Canal[]> canales = new HashMap<>();   // hueso -> {giro, posición, escala}
        public final float duracion;
        public final boolean bucle, quedarseAlFinal;
        boolean anula;

        Animacion(float duracion, boolean bucle, boolean quedarseAlFinal) {
            this.duracion = duracion;
            this.bucle = bucle;
            this.quedarseAlFinal = quedarseAlFinal;
        }

        float tiempoEn(float t) {
            if (duracion <= 0) return t;
            if (bucle) return t % duracion;
            return Math.min(t, duracion);
        }

        static Animacion desdeJson(JsonObject o) {
            boolean bucle = false, quedarse = false;
            if (o.has("loop")) {
                JsonElement l = o.get("loop");
                if (l.isJsonPrimitive() && l.getAsJsonPrimitive().isBoolean()) bucle = l.getAsBoolean();
                else if (l.isJsonPrimitive() && "hold_on_last_frame".equals(l.getAsString())) quedarse = true;
            }
            float duracion = o.has("animation_length") ? o.get("animation_length").getAsFloat() : 0;
            Animacion a = new Animacion(duracion, bucle, quedarse);
            a.anula = o.has("override_previous_animation") && o.get("override_previous_animation").getAsBoolean();
            if (o.has("bones")) {
                for (var e : o.getAsJsonObject("bones").entrySet()) {
                    JsonObject b = e.getValue().getAsJsonObject();
                    Canal[] c = new Canal[3];
                    if (b.has("rotation")) c[0] = Canal.desdeJson(b.get("rotation"), 0);
                    if (b.has("position")) c[1] = Canal.desdeJson(b.get("position"), 0);
                    if (b.has("scale")) c[2] = Canal.desdeJson(b.get("scale"), 1);
                    a.canales.put(e.getKey(), c);
                }
            }
            return a;
        }
    }
}
