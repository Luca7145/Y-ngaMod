package com.lucarita.yonga.modulos.fe;

import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.DustParticleOptions;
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
import org.jetbrains.annotations.Nullable;
import org.joml.Vector3f;

import java.util.List;

/**
 * POLVO DE HADA (lo sueltan las hadas). Clic derecho: te lo echas por encima.
 *  - El de hada luminosa: caída lenta 10 s (planeas como una pluma).
 *  - El de hada oscura: invisible 8 s.
 */
public class PolvoHadaItem extends Item {

    private final boolean oscuro;

    public PolvoHadaItem(boolean oscuro, Properties propiedades) {
        super(propiedades);
        this.oscuro = oscuro;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level nivel, Player jugador, InteractionHand mano) {
        ItemStack polvo = jugador.getItemInHand(mano);
        if (!nivel.isClientSide) {
            jugador.addEffect(oscuro ? new MobEffectInstance(MobEffects.INVISIBILITY, 160, 0)
                    : new MobEffectInstance(MobEffects.SLOW_FALLING, 200, 0));
            nivel.playSound(null, jugador.blockPosition(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 1.0f, oscuro ? 0.6f : 1.5f);
            if (nivel instanceof ServerLevel servidor) {
                Vector3f color = oscuro ? new Vector3f(0.70f, 0.30f, 1.0f) : new Vector3f(0.55f, 0.85f, 1.0f);
                servidor.sendParticles(new DustParticleOptions(color, 1.0f), jugador.getX(), jugador.getY() + 1.2, jugador.getZ(),
                        30, 0.4, 0.6, 0.4, 0.0);
            }
            if (!jugador.getAbilities().instabuild) polvo.shrink(1);
            jugador.getCooldowns().addCooldown(this, 20);
        }
        return InteractionResultHolder.sidedSuccess(polvo, nivel.isClientSide);
    }

    @Override
    public void appendHoverText(ItemStack objeto, @Nullable Level nivel, List<Component> lineas, TooltipFlag flag) {
        lineas.add(Component.translatable(oscuro ? "item.yonga.polvo_hada_oscura.desc" : "item.yonga.polvo_hada.desc")
                .withStyle(ChatFormatting.GRAY));
    }
}
