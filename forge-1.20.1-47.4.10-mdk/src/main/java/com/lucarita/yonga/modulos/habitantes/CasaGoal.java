package com.lucarita.yonga.modulos.habitantes;

import com.lucarita.yonga.modulos.habitantes.muebles.Asiento;
import com.lucarita.yonga.modulos.habitantes.muebles.Muebles;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.phys.Vec3;

import java.util.EnumSet;

/**
 * En casa (al levantarse, a la hora de comer y por la noche antes de acostarse, ver Rutina): vuelve a su casa (la
 * zona de su cama), por la noche enciende las luces, y se sienta un rato en una silla, un banco o el sofá, o anda por
 * casa. Las parejas y las familias acaban juntas porque viven en la misma casa.
 */
public class CasaGoal extends Goal {

    private static final double CERCA = 7.0;          // "en casa": a menos de esto de su cama
    private final Habitante habitante;
    private BlockPos asiento;
    private int espera, cambio, sentado, buscandoAsiento;
    private long lucesDia = -1;

    public CasaGoal(Habitante habitante) {
        this.habitante = habitante;
        this.setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
    }

    private boolean toca() {
        return habitante.etapa() >= 1 && !habitante.esGuardia() && habitante.cama() != null
                && habitante.enemigo() == null && habitante.seguido() == null && habitante.interlocutor() == null
                && habitante.cliente() == null && habitante.quieto() == null && Rutina.casa(habitante.level());
    }

    @Override
    public boolean canUse() {
        return toca();
    }

    @Override
    public boolean canContinueToUse() {
        return toca();
    }

    @Override
    public void start() {
        asiento = null;
        espera = cambio = sentado = buscandoAsiento = 0;
    }

    @Override
    public void stop() {
        if (habitante.getVehicle() instanceof Asiento) habitante.stopRiding();
        habitante.getNavigation().stop();
        asiento = null;
    }

    @Override
    public boolean requiresUpdateEveryTick() {
        return true;
    }

    @Override
    public void tick() {
        if (!(habitante.level() instanceof ServerLevel nivel)) return;
        BlockPos cama = habitante.cama();
        if (cama == null) return;

        // Sentado: se queda un rato y luego se levanta
        if (habitante.getVehicle() instanceof Asiento) {
            if (--sentado <= 0) habitante.stopRiding();
            return;
        }

        Vec3 casa = Vec3.atBottomCenterOf(cama);
        if (habitante.distanceToSqr(casa) > CERCA * CERCA) {
            if (--espera <= 0) {
                espera = 20;
                habitante.getNavigation().moveTo(casa.x, casa.y, casa.z, 0.55);
            }
            return;
        }

        // Ya en casa. Por la noche, lo primero, las luces (una vez por noche)
        long dia = nivel.getDayTime() / 24000L;
        if (Rutina.nocheEnCasa(nivel) && lucesDia != dia) {
            lucesDia = dia;
            Luces.encender(nivel, cama);
        }

        // Yendo a sentarse
        if (asiento != null) {
            Vec3 a = Vec3.atBottomCenterOf(asiento);
            if (habitante.distanceToSqr(a) < 1.6 * 1.6) {
                if (Muebles.sentarHabitante(nivel, asiento, habitante)) {
                    sentado = 400 + habitante.getRandom().nextInt(800);      // de 20 s a 1 min
                }
                asiento = null;
            } else if (--buscandoAsiento <= 0) {
                asiento = null;                                           // no llega: lo deja
            } else if (--espera <= 0) {
                espera = 20;
                habitante.getNavigation().moveTo(a.x, a.y, a.z, 0.5);
            }
            return;
        }

        // Cada poco cambia: sentarse si hay sitio, o dar unos pasos por casa
        if (--cambio <= 0) {
            cambio = 200 + habitante.getRandom().nextInt(300);
            if (habitante.getRandom().nextInt(3) > 0) {
                asiento = Muebles.asientoLibre(nivel, cama, (int) CERCA);
                buscandoAsiento = 200;
            }
            if (asiento == null) {
                var azar = habitante.getRandom();
                habitante.getNavigation().moveTo(casa.x + azar.nextInt(7) - 3, casa.y, casa.z + azar.nextInt(7) - 3, 0.45);
            }
        }
    }
}
