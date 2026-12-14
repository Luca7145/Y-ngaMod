package com.lucarita.yonga.modulos.fe.mobs;

import com.lucarita.yonga.modulos.fe.ModuloFe;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingEvent;

/**
 * El YELMO DE ASTAS (con las astas del Astado). Puesto en la cabeza:
 *  - Visión nocturna (como el Astado, que caza a oscuras).
 *  - Los mobs de fe LUMINOSOS INFERIORES (hadas, gnomos, enanos luminosos) le temen: si están a menos de 10 bloques,
 *    dejan de perseguirle y huyen de él (como las hadas del Astado de verdad).
 */
public final class YelmoAstas {

    private YelmoAstas() {}

    private static final double MIEDO = 10.0;

    public static boolean lleva(Player p) {
        return p.getItemBySlot(EquipmentSlot.HEAD).is(ModuloFe.YELMO_ASTAS.get());
    }

    /** Visión nocturna mientras lo lleve puesto. */
    public static void alTickJugador(TickEvent.PlayerTickEvent evento) {
        if (evento.phase != TickEvent.Phase.END || evento.player.level().isClientSide || evento.player.tickCount % 40 != 0) return;
        if (lleva(evento.player)) {
            evento.player.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, 260, 0, true, false, true));
        }
    }

    /** Los luminosos inferiores huyen de quien lo lleva. */
    public static void alTickMob(LivingEvent.LivingTickEvent evento) {
        if (!(evento.getEntity() instanceof Mob mob) || !(mob instanceof MobFe fe) || fe.esOscuro() || fe.esSuperior()
                || mob.level().isClientSide || (mob.tickCount + mob.getId()) % 10 != 0) {
            return;
        }
        Player temido = mob.level().getNearestPlayer(mob.getX(), mob.getY(), mob.getZ(), MIEDO,
                e -> e instanceof Player p && lleva(p) && !p.isSpectator());
        if (temido == null) return;
        if (mob.getTarget() == temido) mob.setTarget(null);
        Vec3 lejos = mob.position().subtract(temido.position()).multiply(1, 0, 1);
        if (lejos.lengthSqr() < 1.0E-3) lejos = new Vec3(1, 0, 0);
        lejos = lejos.normalize();
        mob.setDeltaMovement(mob.getDeltaMovement().add(lejos.x * 0.2, mob.onGround() ? 0.1 : 0.05, lejos.z * 0.2));
        mob.hurtMarked = true;
        if (mob instanceof PathfinderMob andante) {
            Vec3 destino = temido.position().add(lejos.scale(MIEDO + 6));
            Path camino = andante.getNavigation().createPath(destino.x, mob.getY(), destino.z, 1);
            if (camino != null) andante.getNavigation().moveTo(camino, 1.4);
        }
        if (mob.level() instanceof ServerLevel nivel && mob.getRandom().nextInt(3) == 0) {
            nivel.sendParticles(ParticleTypes.SMOKE, mob.getX(), mob.getY() + mob.getBbHeight() * 0.6, mob.getZ(), 2, 0.2, 0.2, 0.2, 0.01);
        }
    }
}
