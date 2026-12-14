package com.lucarita.yonga.modulos.criaturas.bobodo;

import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/**
 * PUM-PIÑÓN COCINADO: la bomba. Se lanza como una bola de nieve y explota al chocar (hace daño, pero no rompe nada).
 * El crudo solo sirve para plantar la pumplanta.
 */
public class PinonItem extends net.minecraft.world.item.Item {

    public PinonItem(Properties propiedades) {
        super(propiedades);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level nivel, Player jugador, InteractionHand mano) {
        ItemStack objeto = jugador.getItemInHand(mano);
        nivel.playSound(null, jugador.getX(), jugador.getY(), jugador.getZ(), SoundEvents.SNOWBALL_THROW, SoundSource.NEUTRAL,
                0.5F, 0.4F / (nivel.getRandom().nextFloat() * 0.4F + 0.8F));
        if (!nivel.isClientSide) {
            PinonBomba bomba = new PinonBomba(nivel, jugador);
            bomba.setItem(objeto);
            bomba.shootFromRotation(jugador, jugador.getXRot(), jugador.getYRot(), 0.0F, 1.3F, 1.0F);
            nivel.addFreshEntity(bomba);
        }
        jugador.getCooldowns().addCooldown(this, 10);
        if (!jugador.getAbilities().instabuild) objeto.shrink(1);
        return InteractionResultHolder.sidedSuccess(objeto, nivel.isClientSide());
    }
}
