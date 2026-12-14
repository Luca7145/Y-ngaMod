package com.lucarita.yonga.modulos.criaturas;

import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.state.BlockState;

/**
 * FUNGÍFAGO: el depredador de los pequemicos. Vive en los bosques oscuros (solo o en pareja).
 *  - Solo caza pequemicos, y los huele desde muy lejos (150 bloques, a través de las paredes). De lejos va siguiendo
 *    el rastro por tramos; a 32 bloques ya la persigue de verdad.
 *  - Empieza a andar despacio y, cuanto más cerca está de su presa, más deprisa va (y su animación de andar con él).
 *  - Es neutral, como los piglins zombi: si le pegas a uno, van a por ti él y todos los fungífagos a 32 bloques, y te
 *    cazan como a una seta. Se les pasa a los 30 s sin que nadie les pegue (o si te pierden de vista del todo).
 *  - Vida de un jugador (20) y pega un poco más que un zombi.
 *  - Al morir suelta un fragmento de máscara (con varios se hace la máscara rastreadora).
 * Animaciones del modelo: idle, walk, attack, hit y death.
 */
public class Fungifago extends PathfinderMob implements Atacante {

    private static final double OLFATO = 150.0;
    private static final double PERSEGUIR = 32.0;     // más cerca que esto, la persigue de verdad (camino completo)
    private static final int PASO_RASTREO = 20;       // más lejos, va hacia ella por tramos de este largo
    private static final double LEJOS = 28.0, CERCA = 4.0;          // de dónde a dónde va acelerando
    private static final double LENTO = 0.55, RAPIDO = 1.55;         // multiplicadores de su velocidad
    private static final byte EVENTO_ATAQUE = 4;
    private static final int TICKS_ATAQUE = 15;                      // lo que dura la animación (0,75 s)

    private static final double AVISO_MANADA = 32.0;                 // a cuántos bloques avisa a los demás
    private static final int ENFADO = 600;                           // 30 s sin que le peguen y se le pasa

    private int ataque;                                              // (cliente) ticks que quedan de animación
    private int enfado;                                              // ticks que le quedan enfadado con alguien

    public Fungifago(EntityType<? extends Fungifago> tipo, Level nivel) {
        super(tipo, nivel);
        this.xpReward = 5;
    }

    public static AttributeSupplier.Builder atributos() {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 20.0)
                .add(Attributes.ATTACK_DAMAGE, 4.0)
                .add(Attributes.MOVEMENT_SPEED, 0.25)
                .add(Attributes.FOLLOW_RANGE, OLFATO)
                .add(Attributes.KNOCKBACK_RESISTANCE, 0.3);
    }

    public static boolean puedeAparecer(EntityType<Fungifago> tipo, LevelAccessor nivel, MobSpawnType razon, BlockPos pos,
                                        RandomSource azar) {
        return nivel.getBlockState(pos.below()).is(BlockTags.DIRT);
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(0, new FloatGoal(this));
        // de cerca, la persigue y la ataca
        this.goalSelector.addGoal(2, new MeleeAttackGoal(this, 1.0, false) {
            @Override
            public boolean canUse() {
                return cerca() && super.canUse();
            }

            @Override
            public boolean canContinueToUse() {
                return cerca() && super.canContinueToUse();
            }
        });
        // de lejos, sigue el rastro: anda hacia ella por tramos (calcular un camino de 150 bloques sería carísimo)
        this.goalSelector.addGoal(3, new Rastrear());
        this.goalSelector.addGoal(6, new WaterAvoidingRandomStrollGoal(this, 0.6));
        this.goalSelector.addGoal(7, new LookAtPlayerGoal(this, Player.class, 8.0f));
        this.goalSelector.addGoal(8, new RandomLookAroundGoal(this));
        // los pequemicos, por el olfato (no hace falta verlos)
        this.targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Pequemico.class, 10, false, false, null) {
            @Override
            public boolean canUse() {
                // enfadado con alguien, las setas pueden esperar
                LivingEntity actual = Fungifago.this.getTarget();
                if (enfado > 0 && actual != null && !(actual instanceof Pequemico)) return false;
                return super.canUse();
            }

            @Override
            protected net.minecraft.world.phys.AABB getTargetSearchArea(double distancia) {
                return this.mob.getBoundingBox().inflate(distancia, 32.0, distancia);   // el olor sube y baja
            }
        });
    }

    private boolean cerca() {
        LivingEntity presa = getTarget();
        return presa != null && distanceToSqr(presa) < PERSEGUIR * PERSEGUIR;
    }

    /** Seguir el rastro de una presa lejana: cada 2 segundos, un tramo de camino hacia ella. */
    private class Rastrear extends net.minecraft.world.entity.ai.goal.Goal {
        private int espera;

        Rastrear() {
            setFlags(java.util.EnumSet.of(Flag.MOVE));
        }

        @Override
        public boolean canUse() {
            LivingEntity presa = getTarget();
            return presa != null && presa.isAlive() && !cerca();
        }

        @Override
        public void start() {
            espera = 0;
        }

        @Override
        public void stop() {
            getNavigation().stop();
        }

        @Override
        public void tick() {
            LivingEntity presa = getTarget();
            if (presa == null) return;
            getLookControl().setLookAt(presa, 10.0F, 10.0F);
            if (--espera > 0 && !getNavigation().isDone()) return;
            espera = 40;
            net.minecraft.world.phys.Vec3 hacia = presa.position().subtract(position());
            net.minecraft.world.phys.Vec3 paso = hacia.horizontalDistance() > 0.01
                    ? new net.minecraft.world.phys.Vec3(hacia.x, 0, hacia.z).normalize().scale(PASO_RASTREO)
                    : net.minecraft.world.phys.Vec3.ZERO;
            int x = Mth.floor(getX() + paso.x), z = Mth.floor(getZ() + paso.z);
            int y = level().getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
            getNavigation().moveTo(x + 0.5, y, z + 0.5, LENTO);
        }
    }

    @Override
    public boolean hurt(DamageSource fuente, float cantidad) {
        boolean herido = super.hurt(fuente, cantidad);
        if (herido && !level().isClientSide && fuente.getEntity() instanceof LivingEntity quien && quien != this
                && !(quien instanceof Fungifago) && !(quien instanceof Player p && (p.isCreative() || p.isSpectator()))) {
            enfadarse(quien);
            // avisa a toda la manada
            for (Fungifago otro : level().getEntitiesOfClass(Fungifago.class, getBoundingBox().inflate(AVISO_MANADA, 12, AVISO_MANADA),
                    f -> f != this && f.isAlive())) {
                otro.enfadarse(quien);
            }
        }
        return herido;
    }

    private void enfadarse(LivingEntity con) {
        setTarget(con);
        setLastHurtByMob(con);
        enfado = ENFADO;
    }

    /** Cuanto más cerca de su presa, más rápido: de LENTO a LEJOS bloques a RAPIDO a CERCA. */
    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        LivingEntity presa = getTarget();
        // con quien no es una seta, el enfado se le pasa
        if (presa != null && !(presa instanceof Pequemico) && enfado > 0 && --enfado == 0) {
            setTarget(null);
            setLastHurtByMob(null);
            return;
        }
        if (presa != null && presa.isAlive()) {
            double d = Math.sqrt(distanceToSqr(presa));
            double t = Mth.clamp((LEJOS - d) / (LEJOS - CERCA), 0.0, 1.0);
            getNavigation().setSpeedModifier(Mth.lerp(t * t, LENTO, RAPIDO));
        }
    }

    @Override
    public boolean doHurtTarget(Entity objetivo) {
        level().broadcastEntityEvent(this, EVENTO_ATAQUE);
        boolean golpe = super.doHurtTarget(objetivo);
        if (golpe) playSound(SoundEvents.RAVAGER_ATTACK, 0.8F, 1.3F);
        return golpe;
    }

    /** Cuando se come una seta, recupera un poco. */
    @Override
    public void awardKillScore(Entity muerto, int puntos, DamageSource fuente) {
        super.awardKillScore(muerto, puntos, fuente);
        if (muerto instanceof Pequemico) {
            heal(4.0F);
            playSound(SoundEvents.GENERIC_EAT, 1.0F, 0.8F);
        }
    }

    @Override
    public void handleEntityEvent(byte evento) {
        if (evento == EVENTO_ATAQUE) ataque = TICKS_ATAQUE;
        else super.handleEntityEvent(evento);
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (level().isClientSide && ataque > 0) ataque--;
    }

    @Override
    public float segundosAtaque(float parcial) {
        return ataque > 0 ? (TICKS_ATAQUE - ataque + parcial) / 20f : -1;
    }

    @Override
    public boolean removeWhenFarAway(double distancia) {
        return false;
    }

    @Override
    protected void tickDeath() {
        ++this.deathTime;
        if (this.deathTime >= 26 && !this.level().isClientSide() && !this.isRemoved()) {
            this.level().broadcastEntityEvent(this, (byte) 60);
            this.remove(RemovalReason.KILLED);
        }
    }

    // sonidos: olfatea como un sniffer, pero más grave
    @Override
    protected SoundEvent getAmbientSound() {
        return SoundEvents.SNIFFER_SNIFFING;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource fuente) {
        return SoundEvents.SNIFFER_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.SNIFFER_DEATH;
    }

    @Override
    protected void playStepSound(BlockPos pos, BlockState bloque) {
        playSound(SoundEvents.SNIFFER_STEP, 0.4F, 1.2F);
    }

    @Override
    public float getVoicePitch() {
        return 0.7F + random.nextFloat() * 0.15F;
    }
}
