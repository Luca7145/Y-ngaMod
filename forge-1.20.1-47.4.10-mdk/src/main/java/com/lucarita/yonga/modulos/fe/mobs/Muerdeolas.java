package com.lucarita.yonga.modulos.fe.mobs;

import com.lucarita.yonga.modulos.sangrado.Sangrado;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Difficulty;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.control.SmoothSwimmingLookControl;
import net.minecraft.world.entity.ai.control.SmoothSwimmingMoveControl;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.RandomSwimmingGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.entity.ai.navigation.WaterBoundPathNavigation;
import net.minecraft.world.entity.animal.WaterAnimal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.phys.Vec3;

import java.util.EnumSet;

/**
 * EL MUERDEOLAS: ser oscuro INFERIOR (ataca del Ateo hacia arriba, ver MobFe). Un pez pequeño, negro y morado, con
 * la boca llena de dientes, que va en bancos de 2 a 4 por ríos y pantanos, como las pirañas.
 *
 *  - En el agua te persigue nadando y te muerde: poco daño, pero cada mordisco puede dejarte SANGRANDO.
 *  - Si sales del agua no se rinde: SALTA fuera tras de ti y te persigue A SALTITOS por tierra (como un pez fuera
 *    del agua, pero con mala idea), mordiendo si te alcanza.
 *  - Fuera del agua se ASFIXIA: aguanta unos 20 s; cuando le queda poco aire deja de perseguirte y vuelve dando
 *    saltos al agua más cercana. Si no la encuentra, se muere.
 */
public class Muerdeolas extends WaterAnimal implements MobFe {

    // ---- Ajustes ----
    public static final int AIRE = 400;                      // 20 s fuera del agua
    private static final int AIRE_PARA_VOLVER = 140;         // con menos de esto (7 s), vuelve al agua
    private static final int ENTRE_MORDISCOS = 15;
    private static final Sangrado.Tabla SANGRADO = new Sangrado.Tabla(0.01f, 0.08f, 0.35f, 300);

    private int esperaMordisco;

    public Muerdeolas(EntityType<? extends Muerdeolas> tipo, Level nivel) {
        super(tipo, nivel);
        this.moveControl = new SmoothSwimmingMoveControl(this, 85, 10, 0.06f, 0.1f, true);
        this.lookControl = new SmoothSwimmingLookControl(this, 10);
        this.xpReward = 2;
    }

    public static AttributeSupplier.Builder atributos() {
        return WaterAnimal.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 6.0)
                .add(Attributes.MOVEMENT_SPEED, 0.9)
                .add(Attributes.ATTACK_DAMAGE, 3.0)
                .add(Attributes.FOLLOW_RANGE, 20.0);
    }

    @Override
    public boolean esOscuro() {
        return true;
    }

    @Override
    public boolean esSuperior() {
        return false;
    }

    @Override
    public int getMaxAirSupply() {
        return AIRE;
    }

    @Override
    protected PathNavigation createNavigation(Level nivel) {
        return new WaterBoundPathNavigation(this, nivel);
    }

    // ---------- IA ----------

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(0, new VolverAlAgua(this));
        this.goalSelector.addGoal(1, new Cazar(this));
        this.goalSelector.addGoal(4, new RandomSwimmingGoal(this, 1.0, 20));
        this.targetSelector.addGoal(1, new HurtByTargetGoal(this));
        this.targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, 10, true, false, this::atacaA));
    }

    /** ¿Le queda poco aire fuera del agua? */
    boolean ahogandose() {
        return !this.isInWater() && this.getAirSupply() < AIRE_PARA_VOLVER;
    }

    /** Un saltito hacia ese sitio (solo si está en el suelo, fuera del agua). */
    void saltarHacia(Vec3 destino, double fuerza, double alto) {
        Vec3 dir = destino.subtract(this.position()).multiply(1, 0, 1);
        if (dir.lengthSqr() < 1.0E-4) dir = new Vec3(this.random.nextDouble() - 0.5, 0, this.random.nextDouble() - 0.5);
        dir = dir.normalize().scale(fuerza);
        this.setDeltaMovement(dir.x, alto, dir.z);
        this.setYRot((float) (Mth.atan2(dir.z, dir.x) * (180F / Math.PI)) - 90.0F);
        this.yBodyRot = this.getYRot();
        this.playSound(SoundEvents.COD_FLOP, 0.8f, 0.8f + this.random.nextFloat() * 0.4f);
    }

    /** El mordisco: poco daño y sangrado. */
    void morder(LivingEntity objetivo) {
        if (esperaMordisco > 0) return;
        esperaMordisco = ENTRE_MORDISCOS;
        this.swing(net.minecraft.world.InteractionHand.MAIN_HAND);
        if (this.doHurtTarget(objetivo)) {
            Sangrado.intentarAplicar(objetivo, this.random, SANGRADO);
            this.playSound(SoundEvents.PHANTOM_BITE, 0.9f, 1.6f + this.random.nextFloat() * 0.3f);
        }
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (esperaMordisco > 0) esperaMordisco--;
    }

    /** En el agua nada como los peces (como el delfín: sin hundirse); fuera, cae y salta como cualquiera. */
    @Override
    public void travel(Vec3 entrada) {
        if (this.isEffectiveAi() && this.isInWater()) {
            this.moveRelative(this.getSpeed(), entrada);
            this.move(net.minecraft.world.entity.MoverType.SELF, this.getDeltaMovement());
            this.setDeltaMovement(this.getDeltaMovement().scale(0.9));
            if (this.getTarget() == null) {
                this.setDeltaMovement(this.getDeltaMovement().add(0.0, -0.005, 0.0));
            }
        } else {
            super.travel(entrada);
        }
    }

    /** Perseguir: nadando en el agua; fuera, saltando tras él a saltitos. */
    static class Cazar extends Goal {
        private final Muerdeolas pez;
        private int espera;

        Cazar(Muerdeolas pez) {
            this.pez = pez;
            this.setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP));
        }

        @Override
        public boolean canUse() {
            LivingEntity objetivo = pez.getTarget();
            return objetivo != null && objetivo.isAlive() && !pez.ahogandose();
        }

        @Override
        public boolean canContinueToUse() {
            return canUse() && pez.distanceToSqr(pez.getTarget()) < 24 * 24;
        }

        @Override
        public void stop() {
            pez.getNavigation().stop();
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void tick() {
            LivingEntity objetivo = pez.getTarget();
            if (objetivo == null) return;
            pez.getLookControl().setLookAt(objetivo, 30f, 30f);
            double d = pez.distanceToSqr(objetivo);
            if (d < 1.6 * 1.6 + objetivo.getBbWidth()) {
                pez.morder(objetivo);
            }
            if (pez.isInWater()) {
                boolean objetivoFuera = !objetivo.isInWater();
                // Está fuera y cerca: ¡salta del agua tras él!
                if (objetivoFuera && d < 6 * 6 && pez.level().getFluidState(pez.blockPosition().above()).isEmpty()
                        && --espera <= 0) {
                    espera = 20;
                    pez.getNavigation().stop();
                    Vec3 dir = objetivo.position().subtract(pez.position()).multiply(1, 0, 1).normalize();
                    pez.setDeltaMovement(dir.x * 0.6, 0.55, dir.z * 0.6);
                    pez.playSound(SoundEvents.DOLPHIN_JUMP, 0.8f, 1.6f);
                    return;
                }
                if (--espera <= 0) {
                    espera = 10;
                    pez.getNavigation().moveTo(objetivo, 1.15);
                }
                return;
            }
            // Fuera del agua: a saltitos hacia él
            pez.getNavigation().stop();
            if (pez.onGround() && --espera <= 0) {
                espera = 8 + pez.random.nextInt(6);
                pez.saltarHacia(objetivo.position(), 0.32, 0.38);
            }
        }
    }

    /** Fuera del agua y casi sin aire: vuelve dando saltos al agua más cercana. */
    static class VolverAlAgua extends Goal {
        private final Muerdeolas pez;
        private BlockPos agua;
        private int espera;

        VolverAlAgua(Muerdeolas pez) {
            this.pez = pez;
            this.setFlags(EnumSet.of(Flag.MOVE, Flag.JUMP, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            if (!pez.ahogandose()) return false;
            agua = buscarAgua();
            return true;
        }

        @Override
        public boolean canContinueToUse() {
            return !pez.isInWater();
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        private BlockPos buscarAgua() {
            BlockPos centro = pez.blockPosition(), mejor = null;
            double distancia = Double.MAX_VALUE;
            for (BlockPos p : BlockPos.betweenClosed(centro.offset(-12, -4, -12), centro.offset(12, 3, 12))) {
                if (!pez.level().getFluidState(p).is(FluidTags.WATER)) continue;
                double dd = p.distSqr(centro);
                if (dd < distancia) {
                    distancia = dd;
                    mejor = p.immutable();
                }
            }
            return mejor;
        }

        @Override
        public void tick() {
            if (agua == null && pez.tickCount % 20 == 0) agua = buscarAgua();
            if (!pez.onGround() || --espera > 0) return;
            espera = 6 + pez.random.nextInt(5);
            if (agua != null) {
                pez.saltarHacia(Vec3.atCenterOf(agua), 0.38, 0.42);
            } else {
                pez.saltarHacia(pez.position(), 0.15, 0.35);       // coletazos sin rumbo
            }
        }
    }

    // ---------- Sonidos ----------

    @Override
    protected SoundEvent getHurtSound(DamageSource fuente) {
        return SoundEvents.COD_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.COD_DEATH;
    }

    @Override
    protected SoundEvent getSwimSound() {
        return SoundEvents.FISH_SWIM;
    }

    @Override
    protected float getSoundVolume() {
        return 0.6f;
    }

    // ---------- Aparición ----------

    /** En el agua (ríos y pantanos), y no en pacífico. */
    public static boolean puedeAparecer(EntityType<Muerdeolas> tipo, LevelAccessor nivel, MobSpawnType razon,
                                        BlockPos pos, RandomSource azar) {
        return nivel.getDifficulty() != Difficulty.PEACEFUL && nivel.getFluidState(pos).is(FluidTags.WATER)
                && nivel.getFluidState(pos.above()).is(FluidTags.WATER) || razon == MobSpawnType.SPAWNER;
    }

    @Override
    public boolean removeWhenFarAway(double distancia) {
        return !this.hasCustomName();
    }

    /** Un bicho del agua no se para a mirar alrededor como los terrestres. */
    @Override
    public int getMaxHeadXRot() {
        return 1;
    }
}
