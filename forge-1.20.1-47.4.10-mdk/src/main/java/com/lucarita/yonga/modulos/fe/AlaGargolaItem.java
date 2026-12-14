package com.lucarita.yonga.modulos.fe;

import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraftforge.event.TickEvent;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * ALA DE GÁRGOLA (la suelta la gárgola). De un solo uso.
 *  - DE NOCHE: te sube en vertical unos 15-20 bloques, como sube ella con su presa (si hay techo, te paras en él),
 *    y luego caes planeando despacio, sin daño, hasta tocar el suelo.
 *  - DE DÍA el ala está "dormida" (es de piedra): solo da un salto de unos 6 bloques, sin caída lenta.
 */
public class AlaGargolaItem extends Item {

    private static final int SUBIDA = 22;                  // ticks de subida (algo más de 1 s)
    private static final int NIVEL_LEVITACION = 21;        // ~1,1 bloques por tick: sale disparado
    private static final double SALTO_DIA = 1.15;          // ~6 bloques
    private static final String MARCA = "YongaAlaGargola"; // tick en que se usó (para quitar la caída lenta al aterrizar)

    public AlaGargolaItem(Properties propiedades) {
        super(propiedades);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level nivel, Player jugador, InteractionHand mano) {
        ItemStack ala = jugador.getItemInHand(mano);
        if (!nivel.isClientSide) {
            boolean noche = nivel.isNight();
            if (noche) {
                jugador.addEffect(new MobEffectInstance(MobEffects.LEVITATION, SUBIDA, NIVEL_LEVITACION, false, false, false));
                jugador.setDeltaMovement(jugador.getDeltaMovement().x, 1.0, jugador.getDeltaMovement().z);   // arranca ya rápido
                jugador.hurtMarked = true;
                jugador.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 20 * 60, 0, false, false, false));
                jugador.getPersistentData().putLong(MARCA, nivel.getGameTime());
            } else {
                jugador.setDeltaMovement(jugador.getDeltaMovement().x, SALTO_DIA, jugador.getDeltaMovement().z);
                jugador.hurtMarked = true;          // que le llegue el empujón al cliente
            }
            jugador.resetFallDistance();
            nivel.playSound(null, jugador.getX(), jugador.getY(), jugador.getZ(), SoundEvents.PHANTOM_FLAP, SoundSource.PLAYERS, 1.2f, 0.6f);
            nivel.playSound(null, jugador.getX(), jugador.getY(), jugador.getZ(), SoundEvents.GRINDSTONE_USE, SoundSource.PLAYERS, 0.5f, 0.6f);
            if (nivel instanceof ServerLevel servidor) {
                servidor.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.STONE.defaultBlockState()),
                        jugador.getX(), jugador.getY() + 0.3, jugador.getZ(), 24, 0.4, 0.2, 0.4, 0.05);
            }
        }
        jugador.getCooldowns().addCooldown(this, 20);
        if (!jugador.getAbilities().instabuild) ala.shrink(1);
        return InteractionResultHolder.sidedSuccess(ala, nivel.isClientSide());
    }

    /** Al tocar el suelo (o el agua) después de la subida, se acaba la caída lenta. */
    public static void alTickJugador(TickEvent.PlayerTickEvent evento) {
        Player jugador = evento.player;
        if (evento.phase != TickEvent.Phase.END || jugador.level().isClientSide) return;
        CompoundTag datos = jugador.getPersistentData();
        if (!datos.contains(MARCA)) return;
        long desde = jugador.level().getGameTime() - datos.getLong(MARCA);
        if (desde > SUBIDA + 5 && (jugador.onGround() || jugador.isInWater() || desde > 20 * 60)) {
            jugador.removeEffect(MobEffects.SLOW_FALLING);
            datos.remove(MARCA);
        }
    }

    @Override
    public void appendHoverText(ItemStack objeto, @Nullable Level nivel, List<Component> lineas, TooltipFlag flag) {
        lineas.add(Component.translatable("item.yonga.ala_gargola.desc").withStyle(ChatFormatting.GRAY));
    }
}
