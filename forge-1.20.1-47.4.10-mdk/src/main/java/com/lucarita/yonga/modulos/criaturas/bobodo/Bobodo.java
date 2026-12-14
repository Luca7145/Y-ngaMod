package com.lucarita.yonga.modulos.criaturas.bobodo;

import com.lucarita.yonga.modulos.criaturas.AnimadaPropia;
import com.lucarita.yonga.modulos.criaturas.ModuloCriaturas;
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
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.PanicGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.EnumSet;

/**
 * BOBODO: un ave grande y tranquila que solo sale del huevo que se encuentra en la grava sospechosa de las ruinas.
 * Escarba en la tierra (hierba, tierra, musgo, podsol...) una vez cada 8 minutos y saca:
 *   70 %: pum-piñones (la semilla de la pumplanta, y también bomba arrojadiza) · 30 %: una mandrágora.
 * Animaciones del modelo: idle, walk, dig, hit y death.
 */
public class Bobodo extends PathfinderMob implements AnimadaPropia {

    private static final EntityDataAccessor<Boolean> ESCARBANDO = SynchedEntityData.defineId(Bobodo.class, EntityDataSerializers.BOOLEAN);
    public static final int ESPERA_ESCARBAR = 8 * 60 * 20;     // 8 minutos
    private static final int DURA_ESCARBAR = 80;               // la animación "dig" dura 4 s

    private int espera = ESPERA_ESCARBAR / 4;                  // el primero, antes

    public Bobodo(EntityType<? extends Bobodo> tipo, Level nivel) {
        super(tipo, nivel);
        this.setMaxUpStep(1.0f);
    }

    public static AttributeSupplier.Builder atributos() {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 20.0)
                .add(Attributes.MOVEMENT_SPEED, 0.2);
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        this.entityData.define(ESCARBANDO, false);
    }

    public boolean escarbando() {
        return this.entityData.get(ESCARBANDO);
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(0, new FloatGoal(this));
        this.goalSelector.addGoal(1, new PanicGoal(this, 1.6));
        this.goalSelector.addGoal(2, new Escarbar());
        this.goalSelector.addGoal(5, new WaterAvoidingRandomStrollGoal(this, 0.8));
        this.goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 8.0f));
        this.goalSelector.addGoal(7, new RandomLookAroundGoal(this));
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (!level().isClientSide && espera > 0) espera--;
    }

    private boolean sobreTierra() {
        BlockState suelo = level().getBlockState(blockPosition().below());
        return suelo.is(BlockTags.SNIFFER_DIGGABLE_BLOCK) || suelo.is(BlockTags.DIRT);
    }

    /** Se para, escarba 4 s y saca algo. */
    private class Escarbar extends Goal {
        private int tiempo;

        Escarbar() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP));
        }

        @Override
        public boolean canUse() {
            return espera <= 0 && onGround() && !isInWater() && sobreTierra() && getRandom().nextInt(100) == 0;
        }

        @Override
        public boolean canContinueToUse() {
            return tiempo < DURA_ESCARBAR && onGround();
        }

        @Override
        public void start() {
            tiempo = 0;
            getNavigation().stop();
            entityData.set(ESCARBANDO, true);
        }

        @Override
        public void stop() {
            entityData.set(ESCARBANDO, false);
            if (tiempo >= DURA_ESCARBAR) espera = ESPERA_ESCARBAR;
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void tick() {
            tiempo++;
            getNavigation().stop();
            if (!(level() instanceof ServerLevel servidor)) return;
            BlockState suelo = level().getBlockState(blockPosition().below());
            if (tiempo % 10 == 0) {
                Vec3 pico = position().add(Vec3.directionFromRotation(0, getYRot()).scale(0.7));
                servidor.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, suelo), pico.x, getY() + 0.1, pico.z,
                        6, 0.2, 0.05, 0.2, 0.05);
                playSound(SoundEvents.SNIFFER_DIGGING, 0.8F, 1.1F);
            }
            if (tiempo == DURA_ESCARBAR) sacarAlgo(servidor);
        }
    }

    private void sacarAlgo(ServerLevel nivel) {
        ItemStack hallazgo = random.nextFloat() < 0.7F
                ? new ItemStack(ModuloCriaturas.PUM_PINON.get(), 1 + random.nextInt(3))
                : new ItemStack(ModuloCriaturas.MANDRAGORA.get());
        Vec3 pico = position().add(Vec3.directionFromRotation(0, getYRot()).scale(0.8));
        ItemEntity objeto = new ItemEntity(nivel, pico.x, getY() + 0.3, pico.z, hallazgo);
        objeto.setDefaultPickUpDelay();
        nivel.addFreshEntity(objeto);
        playSound(SoundEvents.SNIFFER_DROP_SEED, 1.0F, 1.0F);
    }

    @Nullable
    @Override
    public String animacionBase(float parcial) {
        return escarbando() ? "dig" : null;
    }

    @Override
    public boolean removeWhenFarAway(double distancia) {
        return false;
    }

    @Override
    protected void tickDeath() {
        ++this.deathTime;
        if (this.deathTime >= 40 && !this.level().isClientSide() && !this.isRemoved()) {
            this.level().broadcastEntityEvent(this, (byte) 60);
            this.remove(RemovalReason.KILLED);
        }
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("EsperaEscarbar", espera);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        if (tag.contains("EsperaEscarbar")) espera = tag.getInt("EsperaEscarbar");
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return SoundEvents.CHICKEN_AMBIENT;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource fuente) {
        return SoundEvents.CHICKEN_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.CHICKEN_DEATH;
    }

    @Override
    protected void playStepSound(BlockPos pos, BlockState bloque) {
        playSound(SoundEvents.CHICKEN_STEP, 0.4F, 0.6F);
    }

    @Override
    public float getVoicePitch() {
        return 0.5F + random.nextFloat() * 0.1F;
    }
}
