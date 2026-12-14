package com.lucarita.yonga.modulos.fe.anverso;

import com.lucarita.yonga.YongaMain;
import com.lucarita.yonga.modulos.fe.red.FeRed;
import com.lucarita.yonga.modulos.fe.red.IntroAnversoPacket;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.TagKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.network.PacketDistributor;

import java.util.List;

/**
 * La invocación del ANVERSO (el jefe final, de fe oscura):
 *
 *        V . . . F        V = vara del End        (Pez del viento)
 *        . L L L .        F = farol de almas      (Zor el quemado)
 *        . L E L .        M = linterna marina     (Tálasa)
 *        . L L L .        O = bloque de oro       (Rey de arenisca)
 *        M . . . O        E = el EXHIBIDOR, sobre la plataforma de 3x3 de lucarita (L, debajo, al nivel del suelo)
 *
 *  Las cuatro esquinas pueden estar en cualquier orden. Con el altar completo y a cielo abierto, el HUEVO DE DRAGÓN
 *  sobre el exhibidor empieza la invocación. El huevo SE GASTA (solo hay uno por mundo: una única oportunidad).
 *
 *  La intro (unos 14 s), con todo el que esté cerca viéndola (ClienteAnverso, en el cliente, hace el temblor de la
 *  cámara, oscurece el cielo, lo agrieta y el destello final):
 *    0 s     el huevo sube despacio del exhibidor girando; empieza la tormenta y la tierra a temblar.
 *    3-6 s   cada esquina, una a una: un rayo, un haz hacia el huevo, y se deshace.
 *    7 s     el cielo empieza a agrietarse; rugido del Wither; rayos alrededor.
 *    10 s    la plataforma de lucarita se deshace bloque a bloque; el temblor es brutal.
 *    13,5 s  el huevo ESTALLA: destello, onda que empuja a todos, el exhibidor desaparece... y llega el Anverso.
 */
public final class RitualAnverso {

    public static final int DURACION = 270;
    private static final int RADIO_AVISO = 256;
    public static final TagKey<Block> BASE = TagKey.create(Registries.BLOCK, new ResourceLocation(YongaMain.MOD_ID, "base_anverso"));
    private static final List<Block> ESQUINAS = List.of(Blocks.END_ROD, Blocks.SOUL_LANTERN, Blocks.SEA_LANTERN, Blocks.GOLD_BLOCK);
    private static final int[][] DESPLAZ = {{-2, -2}, {2, -2}, {-2, 2}, {2, 2}};

    private RitualAnverso() {}

    // ------------------------------------------------------------------ comprobar y empezar

    private static boolean altarCompleto(Level nivel, BlockPos centro) {
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                if (!nivel.getBlockState(centro.offset(dx, -1, dz)).is(BASE)) return false;
            }
        }
        boolean[] hay = new boolean[ESQUINAS.size()];
        for (int[] d : DESPLAZ) {
            Block b = nivel.getBlockState(centro.offset(d[0], 0, d[1])).getBlock();
            int i = ESQUINAS.indexOf(b);
            if (i < 0 || hay[i]) return false;
            hay[i] = true;
        }
        return true;
    }

    /** A cielo abierto: nada encima del altar y alrededor (24 bloques) casi todo el terreno a poca altura. */
    private static boolean abierto(ServerLevel nivel, BlockPos centro) {
        if (!nivel.dimensionType().hasSkyLight() || nivel.dimensionType().hasCeiling()) return false;
        for (int dx = -2; dx <= 2; dx++) {
            for (int dz = -2; dz <= 2; dz++) {
                if (!nivel.canSeeSky(centro.offset(dx, 1, dz))) return false;
            }
        }
        int bien = 0, total = 0;
        for (int dx = -24; dx <= 24; dx += 6) {
            for (int dz = -24; dz <= 24; dz += 6) {
                total++;
                int y = nivel.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, centro.getX() + dx, centro.getZ() + dz);
                if (y <= centro.getY() + 10) bien++;
            }
        }
        return bien >= total * 0.8;
    }

    /** Con el huevo en la mano sobre el exhibidor: si todo está bien, empieza (y el huevo se gasta). */
    static boolean intentar(ServerLevel nivel, BlockPos centro, Player jugador) {
        if (!altarCompleto(nivel, centro)) return false;          // sin altar: el huevo se expone y ya
        if (!abierto(nivel, centro)) {
            jugador.displayClientMessage(Component.translatable("yonga.ritual.sin_espacio").withStyle(ChatFormatting.RED), true);
            return false;
        }
        if (!(nivel.getBlockEntity(centro) instanceof Exhibidor.Entidad ex)) return false;
        ex.empezarRitual(nivel.getGameTime());
        nivel.setWeatherParameters(0, 12000, true, true);          // tormenta
        avisarClientes(nivel, centro, ex.inicio());
        nivel.playSound(null, centro, SoundEvents.END_PORTAL_FRAME_FILL, SoundSource.HOSTILE, 3.0f, 0.5f);
        nivel.playSound(null, centro, SoundEvents.BEACON_ACTIVATE, SoundSource.HOSTILE, 4.0f, 0.4f);
        return true;
    }

    private static void avisarClientes(ServerLevel nivel, BlockPos centro, long inicio) {
        IntroAnversoPacket paquete = new IntroAnversoPacket(centro, inicio);
        for (ServerPlayer p : nivel.players()) {
            if (p.blockPosition().closerThan(centro, RADIO_AVISO)) {
                FeRed.CANAL.send(PacketDistributor.PLAYER.with(() -> p), paquete);
            }
        }
    }

    /** Dónde está el huevo en cada momento (lo mismo calcula el renderizador del exhibidor). */
    public static double alturaHuevo(double t) {
        double p = Math.min(1.0, t / 250.0);
        return 1.2 + 7.0 * Math.pow(p, 1.5);
    }

    private static void sonido(ServerLevel nivel, BlockPos centro, net.minecraft.sounds.SoundEvent s, float volumen, float tono) {
        nivel.playSound(null, centro, s, SoundSource.HOSTILE, volumen, tono);
    }

    private static void rayo(ServerLevel nivel, Vec3 donde) {
        LightningBolt rayo = EntityType.LIGHTNING_BOLT.create(nivel);
        if (rayo == null) return;
        rayo.moveTo(donde);
        rayo.setVisualOnly(true);
        nivel.addFreshEntity(rayo);
    }

    // ------------------------------------------------------------------ la intro, tick a tick (desde el exhibidor)

    public static void tick(Level nivel0, BlockPos centro, BlockState estado, Exhibidor.Entidad ex) {
        if (!ex.enRitual() || !(nivel0 instanceof ServerLevel nivel)) return;
        long t = nivel.getGameTime() - ex.inicio();
        RandomSource azar = nivel.random;
        Vec3 base = Vec3.atBottomCenterOf(centro);
        Vec3 huevo = base.add(0, alturaHuevo(t), 0);
        float intensidad = Math.min(1.0f, t / (float) DURACION);

        if (t % 40 == 0) avisarClientes(nivel, centro, ex.inicio());   // por si llega alguien a mitad

        // el huevo absorbe oscuridad: remolino de tinta y portal inverso hacia él
        int remolino = 2 + (int) (intensidad * 10);
        for (int i = 0; i < remolino; i++) {
            double a = azar.nextDouble() * Math.PI * 2, r = 3 + azar.nextDouble() * 5;
            Vec3 desde = huevo.add(Math.cos(a) * r, (azar.nextDouble() - 0.5) * 4, Math.sin(a) * r);
            Vec3 v = huevo.subtract(desde).scale(0.08);
            nivel.sendParticles(ParticleTypes.REVERSE_PORTAL, desde.x, desde.y, desde.z, 0, v.x, v.y, v.z, 1.0);
            nivel.sendParticles(ParticleTypes.SQUID_INK, desde.x, desde.y, desde.z, 0, v.x, v.y, v.z, 1.0);
        }

        // la tierra tiembla: polvo y piedras saltando alrededor, cada vez más y más lejos
        if (t % 3 == 0) {
            int golpes = 2 + (int) (intensidad * 10);
            double radio = 4 + intensidad * 22;
            for (int i = 0; i < golpes; i++) {
                double a = azar.nextDouble() * Math.PI * 2, r = 2 + azar.nextDouble() * radio;
                int x = (int) Math.floor(base.x + Math.cos(a) * r), z = (int) Math.floor(base.z + Math.sin(a) * r);
                int y = nivel.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
                BlockState suelo = nivel.getBlockState(new BlockPos(x, y - 1, z));
                if (suelo.isAir()) continue;
                nivel.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, suelo), x + 0.5, y + 0.1, z + 0.5,
                        6 + (int) (intensidad * 10), 0.4, 0.1, 0.4, 0.15 + intensidad * 0.3);
                if (azar.nextInt(4) == 0) {
                    nivel.sendParticles(ParticleTypes.LARGE_SMOKE, x + 0.5, y + 0.2, z + 0.5, 2, 0.3, 0.1, 0.3, 0.02);
                }
            }
        }
        // retumbar: latidos cada vez más seguidos
        int cada = t < 140 ? 30 : t < 220 ? 16 : 8;
        if (t % cada == 0) {
            sonido(nivel, centro, SoundEvents.WARDEN_HEARTBEAT, 8.0f + intensidad * 8, 0.5f);
            sonido(nivel, centro, SoundEvents.AMBIENT_BASALT_DELTAS_MOOD.value(), 6.0f, 0.5f);
        }
        if (t == 1) sonido(nivel, centro, SoundEvents.WITHER_AMBIENT, 8.0f, 0.3f);

        // las cuatro esquinas, una a una: rayo, haz hacia el huevo y se deshacen
        for (int i = 0; i < DESPLAZ.length; i++) {
            if (t == 60 + i * 20) {
                BlockPos esquina = centro.offset(DESPLAZ[i][0], 0, DESPLAZ[i][1]);
                Vec3 desde = Vec3.atCenterOf(esquina);
                rayo(nivel, desde);
                for (int k = 0; k <= 24; k++) {
                    Vec3 p = desde.lerp(huevo, k / 24.0);
                    nivel.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, p.x, p.y, p.z, 2, 0.05, 0.05, 0.05, 0.01);
                    nivel.sendParticles(ParticleTypes.DRAGON_BREATH, p.x, p.y, p.z, 1, 0.05, 0.05, 0.05, 0.01);
                }
                nivel.destroyBlock(esquina, false);
                sonido(nivel, centro, SoundEvents.ENDER_EYE_DEATH, 4.0f, 0.5f);
            }
        }
        // el cielo se agrieta (lo dibuja el cliente): rugido, y rayos alrededor
        if (t == 140) {
            sonido(nivel, centro, SoundEvents.WITHER_SPAWN, 16.0f, 0.5f);
            sonido(nivel, centro, SoundEvents.GLASS_BREAK, 16.0f, 0.3f);
        }
        if (t > 140 && t % 14 == 0) {
            double a = azar.nextDouble() * Math.PI * 2, r = 8 + azar.nextDouble() * 18;
            int x = (int) (base.x + Math.cos(a) * r), z = (int) (base.z + Math.sin(a) * r);
            rayo(nivel, new Vec3(x + 0.5, nivel.getHeight(Heightmap.Types.MOTION_BLOCKING, x, z), z + 0.5));
        }
        if (t > 140 && t % 30 == 0) sonido(nivel, centro, SoundEvents.GLASS_BREAK, 12.0f, 0.2f + azar.nextFloat() * 0.2f);
        // la plataforma de lucarita se deshace, bloque a bloque (el del centro, al final)
        if (t >= 200 && t < 232 && (t - 200) % 4 == 0) {
            int k = (int) (t - 200) / 4;               // 0..7, el anillo alrededor del exhibidor
            int[][] anillo = {{-1, -1}, {0, -1}, {1, -1}, {1, 0}, {1, 1}, {0, 1}, {-1, 1}, {-1, 0}};
            nivel.destroyBlock(centro.offset(anillo[k][0], -1, anillo[k][1]), false);
        }
        if (t == 245) sonido(nivel, centro, SoundEvents.ENDER_DRAGON_GROWL, 16.0f, 0.4f);

        // ¡ESTALLA!
        if (t >= DURACION) {
            nivel.sendParticles(ParticleTypes.EXPLOSION_EMITTER, huevo.x, huevo.y, huevo.z, 3, 1.0, 1.0, 1.0, 0);
            nivel.sendParticles(ParticleTypes.SONIC_BOOM, huevo.x, huevo.y, huevo.z, 1, 0, 0, 0, 0);
            nivel.sendParticles(ParticleTypes.REVERSE_PORTAL, huevo.x, huevo.y, huevo.z, 400, 0.5, 0.5, 0.5, 1.6);
            nivel.sendParticles(ParticleTypes.SQUID_INK, huevo.x, huevo.y, huevo.z, 200, 0.5, 0.5, 0.5, 0.8);
            sonido(nivel, centro, SoundEvents.WARDEN_SONIC_BOOM, 16.0f, 0.5f);
            sonido(nivel, centro, SoundEvents.GENERIC_EXPLODE, 16.0f, 0.4f);
            sonido(nivel, centro, SoundEvents.END_PORTAL_SPAWN, 16.0f, 0.6f);
            // la onda empuja a todos hacia fuera
            for (ServerPlayer p : nivel.players()) {
                Vec3 desde = p.position().subtract(huevo);
                double d = desde.length();
                if (d < 28 && d > 0.1) {
                    Vec3 empuje = desde.normalize().scale((28 - d) / 28 * 2.2).add(0, 0.6, 0);
                    p.setDeltaMovement(p.getDeltaMovement().add(empuje));
                    p.hurtMarked = true;
                }
            }
            // no queda nada del altar: toda la lucarita de la zona (debajo y a su altura) y lo que quede de las esquinas
            for (int dx = -2; dx <= 2; dx++) {
                for (int dz = -2; dz <= 2; dz++) {
                    for (int dy = -1; dy <= 0; dy++) {
                        BlockPos p = centro.offset(dx, dy, dz);
                        BlockState b = nivel.getBlockState(p);
                        if (!p.equals(centro) && (b.is(BASE) || ESQUINAS.contains(b.getBlock()))) nivel.destroyBlock(p, false);
                    }
                }
            }
            nivel.removeBlock(centro, false);             // el exhibidor desaparece (y con él el huevo)
            aparecer(nivel, huevo);
        }
    }

    /** Aquí aparece EL ANVERSO, bajando de la grieta del cielo sobre el altar. */
    private static void aparecer(ServerLevel nivel, Vec3 donde) {
        Anverso anverso = com.lucarita.yonga.modulos.fe.ModuloFe.ANVERSO.get().create(nivel);
        if (anverso == null) return;
        anverso.invocar(BlockPos.containing(donde.x, Math.floor(donde.y - alturaHuevo(DURACION)), donde.z));
        nivel.addFreshEntity(anverso);
    }
}
