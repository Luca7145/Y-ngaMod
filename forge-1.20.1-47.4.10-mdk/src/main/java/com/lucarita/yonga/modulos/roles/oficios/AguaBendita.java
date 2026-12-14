package com.lucarita.yonga.modulos.roles.oficios;

import com.lucarita.yonga.modulos.fe.FeDatos;
import com.lucarita.yonga.modulos.fe.mobs.MobFe;
import com.lucarita.yonga.modulos.roles.ModuloRoles;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ItemParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.ThrowableItemProjectile;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import org.jetbrains.annotations.Nullable;
import org.joml.Vector3f;

import java.util.List;

/**
 * AGUA BENDITA y AGUA OSCURA (Sacerdote, desde Aprendiz). Frascos que se lanzan como una poción arrojadiza.
 * Al romperse salpican 4 bloques alrededor:
 *  - A los mobs de fe del bando contrario (la bendita, a los oscuros; la oscura, a los luminosos) les hace mucho
 *    daño: 10 a los inferiores y también 10 a los superiores (el Astado, la enana madre...), a los que el incensario
 *    no afecta. A los jefes, la mitad.
 *  - A los jugadores de su lado (fe positiva la bendita, negativa la oscura) les cura 2 corazones y les da
 *    Regeneración I 5 segundos. A los demás no les hace nada.
 */
public final class AguaBendita {

    private AguaBendita() {}

    private static final double RADIO = 4.0;
    private static final float DANO = 10.0f;

    /** El frasco (en la mano): clic derecho lo lanza. */
    public static class Frasco extends Item {
        private final boolean oscura;

        public Frasco(boolean oscura, Properties propiedades) {
            super(propiedades);
            this.oscura = oscura;
        }

        @Override
        public InteractionResultHolder<ItemStack> use(Level nivel, Player jugador, InteractionHand mano) {
            ItemStack frasco = jugador.getItemInHand(mano);
            nivel.playSound(null, jugador.getX(), jugador.getY(), jugador.getZ(), SoundEvents.SPLASH_POTION_THROW,
                    SoundSource.PLAYERS, 0.5f, 0.4f / (nivel.getRandom().nextFloat() * 0.4f + 0.8f));
            if (!nivel.isClientSide) {
                Lanzada lanzada = new Lanzada(nivel, jugador, oscura);
                lanzada.setItem(frasco.copyWithCount(1));
                lanzada.shootFromRotation(jugador, jugador.getXRot(), jugador.getYRot(), -20.0f, 0.5f, 1.0f);
                nivel.addFreshEntity(lanzada);
            }
            if (!jugador.getAbilities().instabuild) frasco.shrink(1);
            jugador.getCooldowns().addCooldown(this, 10);
            return InteractionResultHolder.sidedSuccess(frasco, nivel.isClientSide());
        }

        @Override
        public void appendHoverText(ItemStack objeto, @Nullable Level nivel, List<Component> lineas, TooltipFlag flag) {
            lineas.add(Component.translatable(oscura ? "item.yonga.agua_oscura.desc" : "item.yonga.agua_bendita.desc")
                    .withStyle(net.minecraft.ChatFormatting.GRAY));
        }
    }

    /** El frasco en el aire. */
    public static class Lanzada extends ThrowableItemProjectile {
        private boolean oscura;

        public Lanzada(EntityType<? extends Lanzada> tipo, Level nivel) {
            super(tipo, nivel);
        }

        Lanzada(Level nivel, LivingEntity quien, boolean oscura) {
            super(ModuloRoles.AGUA_LANZADA.get(), quien, nivel);
            this.oscura = oscura;
        }

        @Override
        protected Item getDefaultItem() {
            return ModuloRoles.AGUA_BENDITA.get();
        }

        @Override
        protected float getGravity() {
            return 0.05f;    // como las pociones arrojadizas
        }

        @Override
        protected void onHit(HitResult golpe) {
            super.onHit(golpe);
            if (!(this.level() instanceof ServerLevel nivel)) return;
            boolean deOscura = this.oscura || this.getItem().is(ModuloRoles.AGUA_OSCURA.get());
            // Lo que se ve y se oye
            nivel.playSound(null, this.getX(), this.getY(), this.getZ(), SoundEvents.SPLASH_POTION_BREAK, SoundSource.NEUTRAL, 1.0f, deOscura ? 0.7f : 1.3f);
            nivel.sendParticles(new ItemParticleOption(ParticleTypes.ITEM, this.getItem()), this.getX(), this.getY(), this.getZ(), 12, 0.2, 0.2, 0.2, 0.1);
            Vector3f color = deOscura ? new Vector3f(0.35f, 0.05f, 0.45f) : new Vector3f(0.75f, 0.9f, 1.0f);
            nivel.sendParticles(new DustParticleOptions(color, 1.2f), this.getX(), this.getY() + 0.3, this.getZ(), 60, RADIO / 2, 0.5, RADIO / 2, 0.0);
            nivel.sendParticles(deOscura ? ParticleTypes.SMOKE : ParticleTypes.END_ROD, this.getX(), this.getY() + 0.3, this.getZ(), 20, 1.0, 0.4, 1.0, 0.02);

            AABB zona = this.getBoundingBox().inflate(RADIO, 2.0, RADIO);
            for (LivingEntity vivo : nivel.getEntitiesOfClass(LivingEntity.class, zona, e -> e.isAlive() && e.distanceToSqr(this) <= RADIO * RADIO * 1.5)) {
                Boolean lado = MobFe.lado(vivo);                           // (también el Wither y la dragona)
                if (lado != null) {
                    if (lado == deOscura) continue;                        // los de su propio lado, nada
                    float dano = MobFe.esJefe(vivo) ? DANO / 2 : DANO;
                    vivo.hurt(nivel.damageSources().indirectMagic(this, this.getOwner()), dano);
                    nivel.sendParticles(deOscura ? ParticleTypes.SOUL_FIRE_FLAME : ParticleTypes.FLAME,
                            vivo.getX(), vivo.getY() + vivo.getBbHeight() / 2, vivo.getZ(), 10, 0.3, 0.4, 0.3, 0.02);
                } else if (vivo instanceof Player p) {
                    int nivelFe = FeDatos.obtenerNivel(p);
                    if (deOscura ? nivelFe < 0 : nivelFe > 0) {
                        p.heal(4.0f);
                        p.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 100, 0));
                    }
                }
            }
            this.discard();
        }

        @Override
        public void addAdditionalSaveData(net.minecraft.nbt.CompoundTag datos) {
            super.addAdditionalSaveData(datos);
            datos.putBoolean("Oscura", oscura);
        }

        @Override
        public void readAdditionalSaveData(net.minecraft.nbt.CompoundTag datos) {
            super.readAdditionalSaveData(datos);
            oscura = datos.getBoolean("Oscura");
        }
    }
}
