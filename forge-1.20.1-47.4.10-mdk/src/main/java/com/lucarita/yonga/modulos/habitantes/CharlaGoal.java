package com.lucarita.yonga.modulos.habitantes;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.EnumSet;
import java.util.List;

/**
 * Por la tarde (la tarde libre, ver Rutina) los vecinos se juntan en la plaza, junto a la campana, o en la taberna:
 * se acercan a otro vecino, se miran y de vez en cuando se dicen algo (frases sencillas, sin IA, en un bocadillo).
 * Los niños corretean por la plaza. A la taberna van los mayores, unos días sí y otros no (los charlatanes y los
 * alegres, más a menudo); allí, si hay taburetes o bancos libres, se sientan.
 */
public class CharlaGoal extends Goal {

    private final Habitante habitante;
    private Habitante con;
    private int espera;
    private int cambio;

    public CharlaGoal(Habitante habitante) {
        this.habitante = habitante;
        this.setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
    }

    private boolean toca() {
        return habitante.etapa() >= 1 && !habitante.esGuardia() && habitante.aldea() != null
                && habitante.enemigo() == null && habitante.seguido() == null && habitante.interlocutor() == null
                && habitante.cliente() == null && Rutina.charla(habitante.level());
    }

    @Override
    public boolean canUse() {
        return toca() && habitante.getRandom().nextInt(10) == 0;
    }

    @Override
    public boolean canContinueToUse() {
        return toca();
    }

    @Override
    public void start() {
        this.con = null;
        this.irAsiento = null;
        this.espera = 0;
        this.cambio = 0;
    }

    @Override
    public void stop() {
        this.con = null;
        if (habitante.getVehicle() instanceof com.lucarita.yonga.modulos.habitantes.muebles.Asiento) habitante.stopRiding();
        habitante.getNavigation().stop();
    }

    /** ¿Hoy va a la taberna? (solo los mayores; se decide por día, así no cambia de idea a cada rato) */
    private boolean vaALaTaberna() {
        if (habitante.etapa() < 2) return false;
        long dia = habitante.level().getDayTime() / 24000L;
        int suerte = Math.floorMod(habitante.getUUID().hashCode() * 31 + (int) dia * 17, 100);
        int ganas = habitante.tieneRasgo(Habitante.CHARLATAN) || habitante.tieneRasgo(Habitante.ALEGRE) ? 60 : 35;
        return suerte < ganas;
    }

    /** Dónde se reúne hoy: la taberna (si va y la aldea tiene) o la plaza. */
    private BlockPos centro(BlockPos campana) {
        if (vaALaTaberna() && habitante.level() instanceof net.minecraft.server.level.ServerLevel nivel) {
            BlockPos dentro = com.lucarita.yonga.modulos.habitantes.taberna.Encargos.de(nivel).dentroDe(campana);
            if (dentro != null && dentro.distSqr(campana) < 112 * 112) return dentro;
        }
        return campana;
    }

    private int sentado, paciencia;
    private BlockPos irAsiento;

    @Override
    public void tick() {
        BlockPos aldea = habitante.aldea();
        if (aldea == null) return;
        BlockPos campana = centro(aldea);
        boolean taberna = !campana.equals(aldea);
        // En la taberna, sentado un rato mirando a con quien charla
        if (habitante.getVehicle() instanceof com.lucarita.yonga.modulos.habitantes.muebles.Asiento) {
            if (con != null) habitante.getLookControl().setLookAt(con, 30.0f, 30.0f);
            if (--sentado <= 0) habitante.stopRiding();
            return;
        }
        if (irAsiento != null) {
            if (habitante.distanceToSqr(Vec3.atBottomCenterOf(irAsiento)) < 1.6 * 1.6) {
                if (com.lucarita.yonga.modulos.habitantes.muebles.Muebles.sentarHabitante(habitante.level(), irAsiento, habitante)) {
                    sentado = 600 + habitante.getRandom().nextInt(900);      // de 30 s a 1 min y pico
                }
                irAsiento = null;
            } else if (--paciencia <= 0) {
                irAsiento = null;
            } else if (--espera <= 0) {
                espera = 20;
                habitante.getNavigation().moveTo(irAsiento.getX() + 0.5, irAsiento.getY(), irAsiento.getZ() + 0.5, 0.5);
            }
            return;
        }
        if (taberna && habitante.distanceToSqr(Vec3.atCenterOf(campana)) < 8 * 8 && habitante.getRandom().nextInt(200) == 0) {
            irAsiento = com.lucarita.yonga.modulos.habitantes.muebles.Muebles.asientoLibre(habitante.level(), campana, 8);
            paciencia = 200;
            if (irAsiento != null) return;
        }
        if (--cambio <= 0 || con == null || !con.isAlive() || con.distanceToSqr(Vec3.atCenterOf(campana)) > 20 * 20) {
            cambio = 400 + habitante.getRandom().nextInt(400);
            List<Habitante> cerca = habitante.level().getEntitiesOfClass(Habitante.class,
                    new AABB(campana).inflate(taberna ? 10 : 16), v -> v != habitante && v.etapa() >= 1);
            Habitante pareja = com.lucarita.yonga.modulos.habitantes.familia.Amor.parejaEntre(habitante, cerca);
            con = pareja != null ? pareja : cerca.isEmpty() ? null : cerca.get(habitante.getRandom().nextInt(cerca.size()));
        }
        Vec3 destino = con != null ? con.position() : Vec3.atBottomCenterOf(campana);
        double d = habitante.distanceToSqr(destino);
        if (d > 2.5 * 2.5) {
            if (--espera <= 0) {
                espera = 30;
                habitante.getNavigation().moveTo(destino.x, destino.y, destino.z, habitante.etapa() == 1 ? 0.7 : 0.5);
            }
        } else {
            habitante.getNavigation().stop();
            if (con != null) {
                habitante.getLookControl().setLookAt(con, 30.0f, 30.0f);
                // De vez en cuando le dice algo (cada ~15 s de media)
                if (habitante.getRandom().nextInt(300) == 0 && habitante.etapa() >= 2) {
                    com.lucarita.yonga.modulos.habitantes.familia.Amor.charlan(habitante, con);
                }
                if (habitante.getRandom().nextInt(300) == 0 && habitante.etapa() >= 2 && !habitante.cotillearCon(con)) {
                    String tipo = habitante.getRandom().nextInt(3) == 0 && habitante.oficio() != null ? "oficio" : "plaza";
                    habitante.decirEnAlto(Component.translatable("yonga.charla." + tipo + "." + habitante.getRandom().nextInt(6)));
                }
            }
        }
    }
}
