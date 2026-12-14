package com.lucarita.yonga.modulos.criaturas;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.PlayerRideableJumping;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.FollowOwnerGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.SitWhenOrderedToGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.animal.Chicken;
import net.minecraft.world.entity.animal.Cow;
import net.minecraft.world.entity.animal.Pig;
import net.minecraft.world.entity.animal.Sheep;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.function.Predicate;

/**
 * SALTARINA: una araña saltadora enorme. Vive en montañas (también nevadas), junglas y praderas, de una en una.
 *  - 24 de vida (12 corazones). Muerde con veneno y quita 6 (3 corazones). No trepa por las paredes.
 *  - De día es neutral (solo se defiende); de noche, y solo de noche, ataca a los jugadores y caza animales de
 *    granja (pollos, cerdos, vacas, ovejas). Caza desde lejos: se agazapa, carga y salta sobre la presa.
 *  - DOMARLA: de día, tráele uno de esos animales atado con una rienda. Se lo come, le salen corazones y ya es
 *    tuya: no vuelve a atacarte (ni de noche) y deja de cazar.
 *  - Domada: con una silla de montar te subes encima como a un caballo (algo más lenta). El salto es su habilidad:
 *    se carga como el del caballo (mientras carga se queda quieta, agazapada, y todos lo ven), pero en vez de hacia
 *    arriba salta hacia DELANTE, rasante: de unos 7 a unos 40 bloques. El jinete va sobre el abdomen, donde está la silla.
 *    Mayús + clic con la mano vacía: se sienta / se levanta.
 * Animaciones del modelo: idle, walk, attack, sit, charge (cargando el salto) y jump (en el aire).
 */
public class Saltarina extends TamableAnimal implements PlayerRideableJumping, Atacante, AnimadaPropia {

    private static final EntityDataAccessor<Boolean> SILLA = SynchedEntityData.defineId(Saltarina.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> CARGANDO = SynchedEntityData.defineId(Saltarina.class, EntityDataSerializers.BOOLEAN);
    private static final double ATRAS_JINETE = 1.1;     // el jinete va sobre el abdomen (opistosoma), donde está la silla
    private static final double ALTO_JINETE = 1.1;
    private static final byte EVENTO_ATAQUE = 4;
    private static final int TICKS_ATAQUE = 10;     // 0,5 s
    private static final double ALCANCE_COMIDA = 3.0;

    /** Lo pone el cliente: ¿está el jugador de este ordenador cargando el salto encima de ella? */
    public static Predicate<Entity> CARGANDO_SALTO = e -> false;

    private float saltoPendiente;                   // (quien la controla) fuerza del salto que se acaba de soltar
    private int ataque;                             // (cliente) ticks que quedan de animación de ataque
    private int enElAire;                           // (cliente) ticks seguidos sin tocar el suelo
    private boolean avisadoCargando;                // (cliente) lo último que se le dijo al servidor
    private boolean cazandoConSalto;                // (servidor) cargando un salto de caza
    private int planea;                             // tras un salto: en el aire apenas frena (salto rasante y largo)
    private static final double FRENO_AIRE = 0.98;  // lo que conserva por tick en el aire tras saltar (vanilla: 0,91)

    public Saltarina(EntityType<? extends Saltarina> tipo, Level nivel) {
        super(tipo, nivel);
        this.xpReward = 8;
        this.setMaxUpStep(1.0f);
    }

    public static AttributeSupplier.Builder atributos() {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 24.0)
                .add(Attributes.ATTACK_DAMAGE, 6.0)
                .add(Attributes.MOVEMENT_SPEED, 0.21)
                .add(Attributes.FOLLOW_RANGE, 24.0)
                .add(Attributes.KNOCKBACK_RESISTANCE, 0.2);
    }

    public static boolean puedeAparecer(EntityType<Saltarina> tipo, LevelAccessor nivel, MobSpawnType razon, BlockPos pos,
                                        RandomSource azar) {
        BlockPos debajo = pos.below();
        return nivel.getBlockState(debajo).isValidSpawn(nivel, debajo, tipo);
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        this.entityData.define(SILLA, false);
        this.entityData.define(CARGANDO, false);
    }

    public boolean ensillada() {
        return this.entityData.get(SILLA);
    }

    /** ¿Está cargando un salto? (la animación la ven todos; mientras carga no se mueve) */
    public boolean cargando() {
        return this.entityData.get(CARGANDO);
    }

    public void fijarCargando(boolean cargando) {
        this.entityData.set(CARGANDO, cargando);
    }

    private boolean esNoche() {
        return level().isNight();
    }

    private static boolean esPresa(LivingEntity e) {
        return e instanceof Chicken || e instanceof Pig || e instanceof Cow || e instanceof Sheep;
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(0, new FloatGoal(this));
        this.goalSelector.addGoal(1, new SitWhenOrderedToGoal(this));
        this.goalSelector.addGoal(2, new SaltoDeCaza());
        this.goalSelector.addGoal(3, new MeleeAttackGoal(this, 1.35, true));
        this.goalSelector.addGoal(5, new FollowOwnerGoal(this, 1.2, 10.0f, 3.0f, false));
        this.goalSelector.addGoal(6, new WaterAvoidingRandomStrollGoal(this, 0.8));
        this.goalSelector.addGoal(7, new LookAtPlayerGoal(this, Player.class, 8.0f));
        this.goalSelector.addGoal(8, new RandomLookAroundGoal(this));
        // de día solo se defiende; de noche (y salvaje) va a por jugadores y caza animales de granja
        this.targetSelector.addGoal(1, new HurtByTargetGoal(this));
        this.targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, 10, true, false,
                p -> esNoche() && !isTame()));
        this.targetSelector.addGoal(3, new NearestAttackableTargetGoal<>(this, Animal.class, 10, true, false,
                a -> esNoche() && !isTame() && esPresa(a)));
    }

    /** Montada, no piensa por su cuenta: la lleva el jinete. */
    @Override
    protected void updateControlFlags() {
        super.updateControlFlags();
        if (getControllingPassenger() instanceof Player) {
            this.goalSelector.setControlFlag(Goal.Flag.MOVE, false);
            this.goalSelector.setControlFlag(Goal.Flag.JUMP, false);
            this.goalSelector.setControlFlag(Goal.Flag.LOOK, false);
            this.targetSelector.setControlFlag(Goal.Flag.TARGET, false);
        } else {
            this.targetSelector.setControlFlag(Goal.Flag.TARGET, true);
        }
    }

    @Override
    public void tick() {
        super.tick();
        // tras el salto, en el aire casi no frena: vanilla deja 0,91 de la velocidad por tick; ella, 0,98
        if (planea > 0) {
            if (onGround() || isInWater() || !isControlledByLocalInstance()) {
                planea = onGround() || isInWater() ? 0 : planea - 1;
            } else {
                planea--;
                Vec3 v = getDeltaMovement();
                double k = FRENO_AIRE / 0.91;
                setDeltaMovement(v.x * k, v.y, v.z * k);
            }
        }
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (level().isClientSide) {
            if (ataque > 0) ataque--;
            enElAire = onGround() || isInWater() ? 0 : enElAire + 1;
            // quien la monta le cuenta al servidor si está cargando el salto
            boolean cargo = CARGANDO_SALTO.test(this);
            if (cargo != avisadoCargando) {
                avisadoCargando = cargo;
                com.lucarita.yonga.modulos.criaturas.red.CriaturasRed.CANAL.sendToServer(
                        new com.lucarita.yonga.modulos.criaturas.red.CargandoSaltoPacket(cargo));
            }
            return;
        }
        if (cargando() && getControllingPassenger() == null && !cazandoConSalto) fijarCargando(false);
        LivingEntity objetivo = getTarget();
        if (objetivo != null && !esNoche()) {
            // al amanecer se le pasan las ganas de cazar (salvo que le hayan pegado)
            boolean venganza = objetivo == getLastHurtByMob();
            if (!venganza) setTarget(null);
        }
        if (getControllingPassenger() != null) setTarget(null);
        if (!isTame() && !esNoche() && tickCount % 10 == 0) buscarOfrenda();
    }

    /** De día: si alguien le trae atado un animal de granja, se lo come y se deja domar por él. */
    private void buscarOfrenda() {
        for (Animal animal : level().getEntitiesOfClass(Animal.class, getBoundingBox().inflate(ALCANCE_COMIDA),
                a -> esPresa(a) && a.isAlive() && a.getLeashHolder() instanceof Player)) {
            Player dueno = (Player) animal.getLeashHolder();
            getLookControl().setLookAt(animal);
            level().broadcastEntityEvent(this, EVENTO_ATAQUE);
            animal.dropLeash(true, !dueno.getAbilities().instabuild);
            animal.hurt(damageSources().mobAttack(this), Float.MAX_VALUE);
            playSound(SoundEvents.GENERIC_EAT, 1.0F, 0.7F);
            heal(8.0F);
            tame(dueno);
            setTarget(null);
            getNavigation().stop();
            level().broadcastEntityEvent(this, (byte) 7);     // los corazones de domar
            return;
        }
    }

    // -----------------------------------------------------------------------------------------------------------
    // combate

    @Override
    public boolean doHurtTarget(Entity objetivo) {
        level().broadcastEntityEvent(this, EVENTO_ATAQUE);
        boolean golpe = super.doHurtTarget(objetivo);
        if (golpe && objetivo instanceof LivingEntity vivo) {
            vivo.addEffect(new MobEffectInstance(MobEffects.POISON, 140, 0), this);
        }
        return golpe;
    }

    @Override
    public void handleEntityEvent(byte evento) {
        if (evento == EVENTO_ATAQUE) ataque = TICKS_ATAQUE;
        else super.handleEntityEvent(evento);
    }

    @Override
    public float segundosAtaque(float parcial) {
        return ataque > 0 ? (TICKS_ATAQUE - ataque + parcial) / 20f : -1;
    }

    // -----------------------------------------------------------------------------------------------------------
    // domada: silla, montar, sentarse

    @Override
    public InteractionResult mobInteract(Player jugador, InteractionHand mano) {
        ItemStack enMano = jugador.getItemInHand(mano);
        if (!isTame()) return super.mobInteract(jugador, mano);
        if (enMano.is(Items.SADDLE) && !ensillada() && !isBaby()) {
            if (!level().isClientSide) {
                this.entityData.set(SILLA, true);
                level().playSound(null, this, SoundEvents.HORSE_SADDLE, SoundSource.NEUTRAL, 0.6F, 0.8F);
                if (!jugador.getAbilities().instabuild) enMano.shrink(1);
            }
            return InteractionResult.sidedSuccess(level().isClientSide);
        }
        if (jugador.isSecondaryUseActive() && enMano.isEmpty() && isOwnedBy(jugador)) {
            if (!level().isClientSide) {
                setOrderedToSit(!isOrderedToSit());
                getNavigation().stop();
                setTarget(null);
            }
            return InteractionResult.sidedSuccess(level().isClientSide);
        }
        if (ensillada() && !isVehicle() && !jugador.isSecondaryUseActive()) {
            if (!level().isClientSide) {
                setOrderedToSit(false);
                setInSittingPose(false);
                jugador.setYRot(getYRot());
                jugador.setXRot(getXRot());
                jugador.startRiding(this);
            }
            return InteractionResult.sidedSuccess(level().isClientSide);
        }
        return super.mobInteract(jugador, mano);
    }

    @Nullable
    @Override
    public LivingEntity getControllingPassenger() {
        return ensillada() && getFirstPassenger() instanceof Player jinete ? jinete : null;
    }

    @Override
    public double getPassengersRidingOffset() {
        return ALTO_JINETE;
    }

    /** El jinete, sobre el abdomen: detrás del centro, donde está dibujada la silla. */
    @Override
    protected void positionRider(Entity pasajero, Entity.MoveFunction mover) {
        if (!hasPassenger(pasajero)) return;
        float giro = this.yBodyRot * Mth.DEG_TO_RAD;
        double x = getX() + Mth.sin(giro) * ATRAS_JINETE;
        double z = getZ() - Mth.cos(giro) * ATRAS_JINETE;
        mover.accept(pasajero, x, getY() + getPassengersRidingOffset() + pasajero.getMyRidingOffset(), z);
    }

    @Override
    protected void tickRidden(Player jinete, Vec3 entrada) {
        super.tickRidden(jinete, entrada);
        setRot(jinete.getYRot(), jinete.getXRot() * 0.5F);
        this.yRotO = this.yBodyRot = this.yHeadRot = getYRot();
        if (isControlledByLocalInstance() && onGround() && saltoPendiente > 0) {
            // el salto de la saltarina: rasante y largo (de unos 7 a unos 40 bloques), apenas sube
            Vec3 delante = Vec3.directionFromRotation(0, getYRot());
            float s = (saltoPendiente - 0.4F) / 0.6F;
            double fuerza = 0.6 + 3.0 * s;
            setDeltaMovement(delante.x * fuerza, 0.35 + 0.12 * s, delante.z * fuerza);
            planea = 40;
            this.hasImpulse = true;
            playSound(SoundEvents.SPIDER_STEP, 1.0F, 0.6F);
            saltoPendiente = 0;
        }
    }

    @Override
    protected Vec3 getRiddenInput(Player jinete, Vec3 entrada) {
        if (cargando() || CARGANDO_SALTO.test(this)) return Vec3.ZERO;     // agazapada, cargando
        float lado = jinete.xxa * 0.5F, avance = jinete.zza;
        if (avance <= 0.0F) avance *= 0.25F;
        return new Vec3(lado, 0.0, avance);
    }

    @Override
    protected float getRiddenSpeed(Player jinete) {
        return (float) getAttributeValue(Attributes.MOVEMENT_SPEED);
    }

    // el salto cargado (como el del caballo: la barra de salto sale sola)
    @Override
    public void onPlayerJump(int fuerza) {
        if (!ensillada() || fuerza <= 0) return;
        saltoPendiente = fuerza >= 90 ? 1.0F : 0.4F + 0.6F * fuerza / 90.0F;
    }

    @Override
    public boolean canJump() {
        return ensillada();
    }

    @Override
    public void handleStartJump(int fuerza) {
        playSound(SoundEvents.SPIDER_AMBIENT, 0.6F, 1.4F);
    }

    @Override
    public void handleStopJump() {
    }

    /** Aguanta bien las caídas (es lo suyo, saltar). */
    @Override
    public boolean causeFallDamage(float distancia, float multiplicador, DamageSource fuente) {
        return super.causeFallDamage(Math.max(0, distancia - 10), multiplicador, fuente);
    }

    // -----------------------------------------------------------------------------------------------------------
    // animaciones (cliente)

    @Nullable
    @Override
    public String animacionBase(float parcial) {
        if (isInSittingPose()) return "sit";
        if (cargando() || CARGANDO_SALTO.test(this)) return "charge";
        if (enElAire > 3) return "jump";
        return null;
    }

    @Nullable
    @Override
    public String variante() {
        return ensillada() ? "silla" : null;
    }

    // -----------------------------------------------------------------------------------------------------------

    @Override
    protected void dropCustomDeathLoot(DamageSource fuente, int botin, boolean golpeJugador) {
        super.dropCustomDeathLoot(fuente, botin, golpeJugador);
        if (ensillada()) spawnAtLocation(Items.SADDLE);
    }

    @Override
    public boolean removeWhenFarAway(double distancia) {
        return false;
    }

    @Nullable
    @Override
    public AgeableMob getBreedOffspring(ServerLevel nivel, AgeableMob pareja) {
        return null;
    }

    @Override
    public boolean isFood(ItemStack objeto) {
        return false;
    }

    /**
     * Cazando: se queda lejos de su presa, se agazapa cargando el salto (1,5 s) y salta sobre ella desde hasta 28
     * bloques. Luego tarda 4 s en poder volver a hacerlo (mientras, muerde de cerca).
     */
    private class SaltoDeCaza extends Goal {
        private static final int CARGA = 30, ESPERA = 80;
        private static final double MIN = 5.0, MAX = 28.0;
        private int tiempo, espera;

        SaltoDeCaza() {
            setFlags(java.util.EnumSet.of(Flag.MOVE, Flag.JUMP, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            if (espera > 0) {
                espera--;
                return false;
            }
            LivingEntity presa = getTarget();
            if (presa == null || !presa.isAlive() || isVehicle() || isOrderedToSit() || !onGround()) return false;
            double d = Math.sqrt(distanceToSqr(presa));
            return d >= MIN && d <= MAX && hasLineOfSight(presa);
        }

        @Override
        public boolean canContinueToUse() {
            LivingEntity presa = getTarget();
            return tiempo < CARGA && presa != null && presa.isAlive() && hasLineOfSight(presa);
        }

        @Override
        public void start() {
            tiempo = 0;
            cazandoConSalto = true;
            fijarCargando(true);
            getNavigation().stop();
        }

        @Override
        public void stop() {
            cazandoConSalto = false;
            fijarCargando(false);
            espera = ESPERA;
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void tick() {
            LivingEntity presa = getTarget();
            if (presa == null) return;
            getLookControl().setLookAt(presa, 30.0F, 30.0F);
            getNavigation().stop();
            if (++tiempo >= CARGA && onGround()) saltarA(presa);
        }
    }

    /** Un salto con la fuerza justa para caer sobre la presa (simula la caída para saber cuánto dura). */
    private void saltarA(LivingEntity presa) {
        Vec3 hacia = presa.position().subtract(position());
        double dh = hacia.horizontalDistance();
        double vy = 0.33 + Math.min(0.12, dh / 250.0) + Math.max(0, hacia.y) * 0.05;
        // ticks en el aire hasta volver a la altura de la presa
        double y = 0, v = vy;
        int t = 0;
        while (t < 80) {
            y += v;
            v = (v - 0.08) * 0.98;
            t++;
            if (v < 0 && y <= hacia.y) break;
        }
        double recorre = (1 - Math.pow(FRENO_AIRE, t)) / (1 - FRENO_AIRE);   // lo que avanza por unidad de velocidad
        double vh = Math.min(4.0, dh / recorre);
        Vec3 dir = new Vec3(hacia.x, 0, hacia.z).normalize();
        setYRot((float) (Mth.atan2(hacia.z, hacia.x) * Mth.RAD_TO_DEG) - 90.0F);
        this.yBodyRot = getYRot();
        setDeltaMovement(dir.x * vh, vy, dir.z * vh);
        this.hasImpulse = true;
        planea = 40;
        playSound(SoundEvents.SPIDER_AMBIENT, 1.0F, 1.5F);
    }

    @Override
    public boolean canMate(Animal otro) {
        return false;
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putBoolean("Silla", ensillada());
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        this.entityData.set(SILLA, tag.getBoolean("Silla"));
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return SoundEvents.SPIDER_AMBIENT;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource fuente) {
        return SoundEvents.SPIDER_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.SPIDER_DEATH;
    }

    @Override
    protected void playStepSound(BlockPos pos, BlockState bloque) {
        playSound(SoundEvents.SPIDER_STEP, 0.15F, 0.8F);
    }

    @Override
    public float getVoicePitch() {
        return 0.7F + random.nextFloat() * 0.1F;
    }
}
