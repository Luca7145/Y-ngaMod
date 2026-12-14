package com.lucarita.yonga.modulos.fe.anverso;

import com.lucarita.yonga.modulos.fe.ModuloFe;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.ThrowableProjectile;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;

/**
 * Un trozo de cielo roto que cae (fase 3 del Anverso): un bloque negro con el borde rojo. Al tocar algo estalla
 * (sin romper bloques).
 */
public class EsquirlaCielo extends ThrowableProjectile {

    private static final float FUERZA = 2.2f;

    public EsquirlaCielo(EntityType<? extends EsquirlaCielo> tipo, Level nivel) {
        super(tipo, nivel);
    }

    public EsquirlaCielo(Level nivel, LivingEntity dueno, double x, double y, double z) {
        super(ModuloFe.ESQUIRLA_CIELO.get(), dueno, nivel);
        this.setPos(x, y, z);
    }

    @Override
    protected void defineSynchedData() {
    }

    @Override
    protected float getGravity() {
        return 0.06f;
    }

    @Override
    public void tick() {
        super.tick();
        if (this.level().isClientSide) {
            this.level().addParticle(ParticleTypes.SQUID_INK, this.getX(), this.getY() + 0.4, this.getZ(), 0, 0, 0);
        }
        if (this.tickCount > 200) this.discard();
    }

    @Override
    protected boolean canHitEntity(net.minecraft.world.entity.Entity otra) {
        return super.canHitEntity(otra) && !(otra instanceof Anverso) && !(otra instanceof AnversoParte);
    }

    @Override
    protected void onHitEntity(EntityHitResult golpe) {
    }

    @Override
    protected void onHit(HitResult golpe) {
        super.onHit(golpe);
        if (this.level() instanceof ServerLevel nivel && !this.isRemoved()) {
            nivel.explode(this, this.getOwner() != null ? this.damageSources().explosion(this, this.getOwner()) : null, null,
                    this.getX(), this.getY(), this.getZ(), FUERZA, false, Level.ExplosionInteraction.NONE);
            nivel.sendParticles(ParticleTypes.SQUID_INK, this.getX(), this.getY(), this.getZ(), 30, 0.6, 0.4, 0.6, 0.1);
            nivel.sendParticles(new net.minecraft.core.particles.DustParticleOptions(new org.joml.Vector3f(1.0f, 0.15f, 0.2f), 1.5f),
                    this.getX(), this.getY(), this.getZ(), 20, 0.6, 0.4, 0.6, 0.05);
            this.discard();
        }
    }
}
