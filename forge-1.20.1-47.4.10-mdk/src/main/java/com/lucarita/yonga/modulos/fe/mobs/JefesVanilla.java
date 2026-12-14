package com.lucarita.yonga.modulos.fe.mobs;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.entity.boss.wither.WitherBoss;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.living.LivingEvent;

/**
 * Los jefes de Minecraft pasan a ser jefes de fe: el WITHER, de fe oscura, y la DRAGONA DEL END, de fe luminosa
 * (ver MobFe.lado). Como los demás jefes del mod:
 *  - Al morir sueltan orbes de fe con la experiencia (los del Wither suman, los de la dragona restan; OrbesFe.jefe).
 *  - Las flechas les rebotan (los tridentes y la lanza sí les dan). A la dragona se le siguen pudiendo romper los
 *    cristales a flechazos: eso no es pegarle a ella.
 *  - Tienen más vida cuantos más jugadores haya cerca (+60 % por cada uno más, hasta 6).
 *  - El agua bendita (al Wither) y el agua oscura (a la dragona) les hacen daño, y la túnica sagrada, el halo y los
 *    cuernos protegen de ellos, como de cualquier mob de fe.
 */
public final class JefesVanilla {

    private JefesVanilla() {}

    private static boolean esJefeVanilla(LivingEntity e) {
        return e instanceof WitherBoss || e instanceof EnderDragon;
    }

    /** Las flechas rebotan (como en todos los jefes). */
    public static void alAtacar(LivingAttackEvent evento) {
        if (esJefeVanilla(evento.getEntity()) && Jefe.esFlecha(evento.getSource())) {
            evento.setCanceled(true);
        }
    }

    /** Cada 5 s, su vida según los jugadores que haya cerca (conserva el porcentaje que le quede). */
    public static void alTick(LivingEvent.LivingTickEvent evento) {
        LivingEntity e = evento.getEntity();
        if (e.level().isClientSide || !esJefeVanilla(e) || e.tickCount % 100 != 0 || e.isDeadOrDying()) return;
        // El Wither, mientras se carga al aparecer, se llena la vida él solo: no tocarla entonces
        if (e instanceof WitherBoss wither && wither.getInvulnerableTicks() > 0) return;
        Jefe.escalarVida(e, e instanceof EnderDragon ? 150 : 64);
    }
}
