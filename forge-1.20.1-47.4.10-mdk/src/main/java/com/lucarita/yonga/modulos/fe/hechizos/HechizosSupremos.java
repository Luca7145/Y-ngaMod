package com.lucarita.yonga.modulos.fe.hechizos;

import com.lucarita.yonga.modulos.fe.FeDatos;
import com.lucarita.yonga.modulos.fe.FeNiveles;
import com.lucarita.yonga.modulos.fe.TipoMana;
import com.lucarita.yonga.modulos.roles.oficios.Sacerdote;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.LargeFireball;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.UUID;

/**
 * Versiones III de los hechizos: solo el Sacerdote Maestro en el nivel supremo de fe.
 *
 *  - CASTIGO DEL CIELO III (Alfa, nivel 101): los mismos objetivos que la II (todo lo que haya a 6 bloques), pero a
 *    cada uno le caen TRES rayos, uno por segundo, siguiéndolo aunque se mueva. A quien lo lanza no le hacen nada.
 *  - PROYECTIL OSCURO III (Omega, nivel -101): la bola no explota al chocar: abre un AGUJERO NEGRO que durante 3 s
 *    se traga hacia su centro todo lo que esté a 8 bloques (mobs, jugadores, objetos sueltos), haciendo daño a los
 *    vivos, y al final revienta con la explosión de la II. A quien lo lanza ni lo atrae ni lo daña.
 */
public final class HechizosSupremos {

    private HechizosSupremos() {}

    // ---- Ajustes ----
    private static final int RAYOS = 3;
    private static final int TICKS_ENTRE_RAYOS = 20;

    private static final int AGUJERO_TICKS = 60;              // 3 s tragando
    private static final double AGUJERO_RADIO = 8.0;
    private static final double AGUJERO_FUERZA = 0.18;        // cuánto tira por tick (más cuanto más cerca)
    private static final float AGUJERO_DANO = 2.0f;           // cada medio segundo, a los vivos que atrapa
    private static final float AGUJERO_EXPLOSION = 3.0f;      // la de la II

    /** ¿Le toca la versión III? Sacerdote Maestro (ya tiene la II) y en el nivel supremo de su lado. */
    public static boolean supremo(Player jugador, Hechizo hechizo) {
        if (!Sacerdote.hechizoMejorado(jugador, hechizo)) return false;
        int nivel = FeDatos.obtenerNivel(jugador);
        return hechizo.tipo() == TipoMana.LUZ ? nivel >= FeNiveles.NIVEL_SUPREMO : nivel <= -FeNiveles.NIVEL_SUPREMO;
    }

    // ------------------------------------------------------------------ lo que queda por hacer, tick a tick

    private interface Pendiente {
        /** Un tick; devuelve false cuando ha terminado. */
        boolean tick(ServerLevel nivel);
        Level nivel();
    }

    private static final List<Pendiente> PENDIENTES = new ArrayList<>();

    public static void alTick(TickEvent.LevelTickEvent evento) {
        if (evento.phase != TickEvent.Phase.END || !(evento.level instanceof ServerLevel nivel)) return;
        Iterator<Pendiente> it = PENDIENTES.iterator();
        List<Pendiente> copia = new ArrayList<>();
        while (it.hasNext()) {
            Pendiente p = it.next();
            if (p.nivel() == nivel) copia.add(p);
        }
        for (Pendiente p : copia) {
            if (!p.tick(nivel)) PENDIENTES.remove(p);
        }
    }

    // ------------------------------------------------------------------ CASTIGO DEL CIELO III

    /** Tres rayos, uno por segundo, a cada objetivo (el primero ya). */
    public static void tresRayos(ServerPlayer jugador, List<LivingEntity> objetivos) {
        ServerLevel nivel = jugador.serverLevel();
        for (LivingEntity objetivo : objetivos) {
            UUID causa = jugador.getUUID();
            UUID quien = objetivo.getUUID();
            PENDIENTES.add(new Pendiente() {
                int t = 0, caidos = 0;

                @Override
                public Level nivel() {
                    return nivel;
                }

                @Override
                public boolean tick(ServerLevel n) {
                    if (t++ % TICKS_ENTRE_RAYOS != 0) return true;
                    Entity e = n.getEntity(quien);
                    if (!(e instanceof LivingEntity vivo) || !vivo.isAlive()) return false;
                    LightningBolt rayo = EntityType.LIGHTNING_BOLT.create(n);
                    if (rayo != null) {
                        rayo.moveTo(vivo.getX(), vivo.getY(), vivo.getZ());
                        if (n.getEntity(causa) instanceof ServerPlayer lanzador) rayo.setCause(lanzador);
                        n.addFreshEntity(rayo);
                    }
                    return ++caidos < RAYOS;
                }
            });
        }
    }

    // ------------------------------------------------------------------ PROYECTIL OSCURO III

    /** La bola del Omega: al chocar abre un agujero negro en vez de explotar. */
    public static LargeFireball bolaAgujero(ServerPlayer jugador, Vec3 mirada) {
        return new LargeFireball(jugador.level(), jugador, mirada.x, mirada.y, mirada.z, 0) {
            @Override
            protected void onHit(HitResult golpe) {
                if (!this.level().isClientSide && this.level() instanceof ServerLevel n) {
                    abrirAgujero(n, golpe.getLocation(), this.getOwner());
                    this.discard();
                }
            }
        };
    }

    private static void abrirAgujero(ServerLevel nivel, Vec3 centro, Entity dueno) {
        UUID idDueno = dueno == null ? null : dueno.getUUID();
        nivel.playSound(null, centro.x, centro.y, centro.z, SoundEvents.WARDEN_SONIC_CHARGE, SoundSource.PLAYERS, 2.0f, 0.5f);
        nivel.playSound(null, centro.x, centro.y, centro.z, SoundEvents.END_PORTAL_SPAWN, SoundSource.PLAYERS, 0.6f, 1.6f);
        PENDIENTES.add(new Pendiente() {
            int t = 0;

            @Override
            public Level nivel() {
                return nivel;
            }

            @Override
            public boolean tick(ServerLevel n) {
                t++;
                // Lo que se ve: una bola negra que crece y un remolino de partículas cayendo hacia ella
                double tam = 0.3 + 0.9 * Math.min(1.0, t / 20.0);
                n.sendParticles(ParticleTypes.SQUID_INK, centro.x, centro.y, centro.z, 6, tam * 0.4, tam * 0.4, tam * 0.4, 0.0);
                n.sendParticles(ParticleTypes.SCULK_SOUL, centro.x, centro.y, centro.z, 1, tam * 0.3, tam * 0.3, tam * 0.3, 0.0);
                for (int i = 0; i < 6; i++) {
                    double a = (t * 0.35) + i * Math.PI / 3, r = AGUJERO_RADIO * (0.5 + 0.5 * n.random.nextDouble());
                    double x = centro.x + Math.cos(a) * r, z = centro.z + Math.sin(a) * r, y = centro.y + (n.random.nextDouble() - 0.5) * 4;
                    Vec3 hacia = centro.subtract(x, y, z).normalize().scale(0.6);
                    // velocidad en las partículas: count 0 = usa dx, dy, dz como dirección
                    n.sendParticles(ParticleTypes.REVERSE_PORTAL, x, y, z, 0, hacia.x, hacia.y, hacia.z, 1.0);
                }
                if (t % 10 == 0) {
                    n.playSound(null, centro.x, centro.y, centro.z, SoundEvents.PORTAL_AMBIENT, SoundSource.PLAYERS, 0.8f, 0.5f + t / 120f);
                }

                // Tirar de todo hacia el centro (y hacer daño a los vivos cada medio segundo)
                AABB zona = new AABB(centro, centro).inflate(AGUJERO_RADIO);
                for (Entity e : n.getEntities((Entity) null, zona, e -> e.isAlive() && !e.isSpectator()
                        && !(idDueno != null && e.getUUID().equals(idDueno)))) {
                    if (e instanceof Player p && (p.isCreative())) continue;
                    Vec3 hacia = centro.subtract(e.position().add(0, e.getBbHeight() / 2, 0));
                    double d = hacia.length();
                    if (d > AGUJERO_RADIO || d < 0.01) continue;
                    double fuerza = AGUJERO_FUERZA * (1.0 + (AGUJERO_RADIO - d) / AGUJERO_RADIO);
                    e.setDeltaMovement(e.getDeltaMovement().scale(0.6).add(hacia.normalize().scale(fuerza)));
                    e.hurtMarked = true;          // que los jugadores también noten el tirón
                    e.fallDistance = 0;
                    if (t % 10 == 0 && e instanceof LivingEntity vivo) {
                        Entity d2 = idDueno == null ? null : n.getEntity(idDueno);
                        vivo.hurt(d2 instanceof LivingEntity l ? n.damageSources().indirectMagic(l, l) : n.damageSources().magic(), AGUJERO_DANO);
                    }
                }

                if (t >= AGUJERO_TICKS) {
                    Entity d2 = idDueno == null ? null : n.getEntity(idDueno);
                    n.explode(d2, centro.x, centro.y, centro.z, AGUJERO_EXPLOSION,
                            n.getGameRules().getBoolean(net.minecraft.world.level.GameRules.RULE_MOBGRIEFING),
                            Level.ExplosionInteraction.MOB);
                    return false;
                }
                return true;
            }
        });
    }
}
