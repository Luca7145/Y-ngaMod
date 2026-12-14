package com.lucarita.yonga.modulos.criaturas;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntitySelector;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.AvoidEntityGoal;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.PanicGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

/**
 * PEQUEMICO: una setita roja con patas, asustadiza. Vive en los bosques oscuros y en las islas champiñón, en grupos
 * de 3 a 6.
 *  - Las que aparecen solas en el mundo están ENTERRADAS: solo asoma el sombrerito, como una seta más. Cuando un
 *    jugador se acerca (a 6 bloques; agachado, a 2,5) saltan de la tierra y salen corriendo, y avisan a las de al
 *    lado, que saltan también. Si le pegas a una enterrada, salta igual.
 *  - Huyen de los jugadores (no muy deprisa: un jugador corriendo las alcanza). Si le pegan, corren más.
 *  - Huyen de su depredador, el fungífago. Enterradas lo notan venir a 16 bloques: saltan de la tierra y huyen.
 *  - Se pueden atar con una rienda (atadas ya no huyen).
 *  - Poca vida (2 corazones). Al morir sueltan champiñones.
 * Animaciones del modelo: idle, walk, hit y death.
 */
public class Pequemico extends PathfinderMob implements Enterrable {

    private static final EntityDataAccessor<Boolean> ENTERRADO =
            SynchedEntityData.defineId(Pequemico.class, EntityDataSerializers.BOOLEAN);

    private static final double OLOR_FUNGIFAGO = 16.0;   // enterradas, lo notan venir desde aquí y saltan
    private static final double AVISO = 6.0, AVISO_AGACHADO = 2.5, AVISO_A_OTRAS = 10.0;
    private static final int TICKS_SALIR = 6;          // lo que tarda en salir de la tierra (dibujo)

    private int retrasoSalir = -1;                      // avisada por otra: sale dentro de unos ticks
    private int salida, salidaAntes;                    // (cliente) cuánto ha salido ya, de 0 a TICKS_SALIR

    public Pequemico(EntityType<? extends Pequemico> tipo, Level nivel) {
        super(tipo, nivel);
    }

    public static AttributeSupplier.Builder atributos() {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 4.0)
                .add(Attributes.MOVEMENT_SPEED, 0.2);
    }

    /** Dónde puede aparecer: sobre tierra, hierba, podsol o micelio, con o sin luz. */
    public static boolean puedeAparecer(EntityType<Pequemico> tipo, LevelAccessor nivel, MobSpawnType razon, BlockPos pos,
                                        RandomSource azar) {
        return nivel.getBlockState(pos.below()).is(BlockTags.DIRT);
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        this.entityData.define(ENTERRADO, false);
    }

    public boolean enterrado() {
        return this.entityData.get(ENTERRADO);
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(0, new FloatGoal(this));
        this.goalSelector.addGoal(1, new PanicGoal(this, 1.45));
        // del fungífago huyen siempre, atadas o no, y más deprisa
        this.goalSelector.addGoal(1, new AvoidEntityGoal<>(this, Fungifago.class, 20.0f, 1.2, 1.5));
        this.goalSelector.addGoal(2, new AvoidEntityGoal<>(this, Player.class, 10.0f, 1.0, 1.3,
                EntitySelector.NO_CREATIVE_OR_SPECTATOR::test) {
            @Override
            public boolean canUse() {
                return !Pequemico.this.isLeashed() && super.canUse();
            }

            @Override
            public boolean canContinueToUse() {
                return !Pequemico.this.isLeashed() && super.canContinueToUse();
            }
        });
        this.goalSelector.addGoal(5, new WaterAvoidingRandomStrollGoal(this, 0.8));
        this.goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 6.0f));
        this.goalSelector.addGoal(7, new RandomLookAroundGoal(this));
    }

    // -----------------------------------------------------------------------------------------------------------
    // enterradas

    @Nullable
    @Override
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor nivel, DifficultyInstance dificultad, MobSpawnType razon,
                                        @Nullable SpawnGroupData datos, @Nullable CompoundTag etiqueta) {
        if (razon == MobSpawnType.NATURAL || razon == MobSpawnType.CHUNK_GENERATION) {
            this.entityData.set(ENTERRADO, true);
            float giro = this.random.nextFloat() * 360F;
            this.setYRot(giro);
            this.yBodyRot = giro;
            this.yHeadRot = giro;
        }
        return super.finalizeSpawn(nivel, dificultad, razon, datos, etiqueta);
    }

    /** Enterrada no piensa ni se mueve (vanilla no ejecuta la IA de los mobs "inmóviles"). */
    @Override
    protected boolean isImmobile() {
        return enterrado() || super.isImmobile();
    }

    @Override
    public boolean isPushable() {
        return !enterrado() && super.isPushable();
    }

    @Override
    public boolean canBeLeashed(Player jugador) {
        return !enterrado() && super.canBeLeashed(jugador);
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide) {
            salidaAntes = salida;
            salida = enterrado() ? 0 : Math.min(TICKS_SALIR, salida + 1);
            return;
        }
        if (!enterrado()) return;
        setDeltaMovement(0, Math.min(0, getDeltaMovement().y), 0);
        if (retrasoSalir > 0 && --retrasoSalir == 0) {
            salir();
            return;
        }
        if (tickCount % 4 == 0) {
            Player cerca = level().getNearestPlayer(getX(), getY(), getZ(), AVISO,
                    e -> EntitySelector.NO_CREATIVE_OR_SPECTATOR.test(e)
                            && (!e.isShiftKeyDown() || e.distanceToSqr(this) < AVISO_AGACHADO * AVISO_AGACHADO));
            if (cerca != null) salir();
            else if (!level().getEntitiesOfClass(Fungifago.class, getBoundingBox().inflate(OLOR_FUNGIFAGO)).isEmpty()) salir();
        }
    }

    /** ¡Salta de la tierra! Y avisa a las enterradas de al lado. */
    public void salir() {
        if (!enterrado()) return;
        this.entityData.set(ENTERRADO, false);
        retrasoSalir = -1;
        setDeltaMovement((random.nextDouble() - 0.5) * 0.2, 0.45, (random.nextDouble() - 0.5) * 0.2);
        hasImpulse = true;
        if (level() instanceof ServerLevel servidor) {
            BlockState suelo = level().getBlockState(blockPosition().below());
            servidor.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, suelo), getX(), getY() + 0.1, getZ(),
                    24, 0.25, 0.1, 0.25, 0.15);
            servidor.playSound(null, getX(), getY(), getZ(), SoundEvents.ROOTED_DIRT_BREAK, getSoundSource(), 0.9F, 1.3F);
            servidor.playSound(null, getX(), getY(), getZ(), ModuloCriaturas.SONIDO_PEQUEMICO_AMBIENTE.get(), getSoundSource(),
                    0.7F, 1.25F);
            for (Pequemico otra : servidor.getEntitiesOfClass(Pequemico.class, getBoundingBox().inflate(AVISO_A_OTRAS),
                    p -> p != this && p.enterrado() && p.retrasoSalir < 0)) {
                otra.retrasoSalir = 2 + random.nextInt(12);
            }
        }
    }

    @Override
    public float hundimiento(float parcial) {
        if (enterrado()) return 1F;
        return 1F - Mth.lerp(parcial, salidaAntes, salida) / TICKS_SALIR;
    }

    @Override
    public boolean hurt(DamageSource fuente, float cantidad) {
        if (!level().isClientSide && enterrado()) salir();
        return super.hurt(fuente, cantidad);
    }

    @Override
    public boolean removeWhenFarAway(double distancia) {
        return false;      // como los animales: se quedan donde nacieron
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putBoolean("Enterrado", enterrado());
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        this.entityData.set(ENTERRADO, tag.getBoolean("Enterrado"));
    }

    /** Aguanta un poco más tumbada: la animación de morir dura más de lo que vanilla deja el cuerpo. */
    @Override
    protected void tickDeath() {
        ++this.deathTime;
        if (this.deathTime >= 30 && !this.level().isClientSide() && !this.isRemoved()) {
            this.level().broadcastEntityEvent(this, (byte) 60);     // la nubecita de humo de vanilla
            this.remove(RemovalReason.KILLED);
        }
    }

    // Sus sonidos: chillidos de criaturita con crujidos, gorgoteos y esporas de seta (enterrada, calla)
    @Override
    protected SoundEvent getAmbientSound() {
        return enterrado() ? null : ModuloCriaturas.SONIDO_PEQUEMICO_AMBIENTE.get();
    }

    @Override
    public int getAmbientSoundInterval() {
        return 200;                     // de media, cada 10 s
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource fuente) {
        return ModuloCriaturas.SONIDO_PEQUEMICO_HERIDO.get();
    }

    @Override
    protected SoundEvent getDeathSound() {
        return ModuloCriaturas.SONIDO_PEQUEMICO_MUERTE.get();
    }

    @Override
    protected void playStepSound(BlockPos pos, BlockState bloque) {
        this.playSound(ModuloCriaturas.SONIDO_PEQUEMICO_PASO.get(), 0.35f, 1.0f);
    }

    @Override
    protected float getSoundVolume() {
        return 0.6f;
    }

    @Override
    public float getVoicePitch() {
        return 0.9f + this.random.nextFloat() * 0.2f;
    }
}
