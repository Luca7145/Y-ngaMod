package com.lucarita.yonga.modulos.fe;

import com.lucarita.yonga.modulos.fe.mobs.Dardo;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.stats.Stats;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ProjectileWeaponItem;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.function.Predicate;

/**
 * La CERBATANA del duende (la suelta muy de vez en cuando). Se carga como un arco, pero en la mitad de tiempo, y
 * dispara DARDOS: poco daño (2), pero cada uno lleva su efecto (veneno, náusea o lentitud, según el dardo). Alcance
 * corto (unos 20 bloques) y no se oye. Los dardos los sueltan los duendes (de su máscara) y se pueden recoger.
 */
public class CerbatanaItem extends ProjectileWeaponItem {

    private static final int CARGA = 10;                 // ticks para soplar con toda la fuerza (el arco, 20)

    public CerbatanaItem(Properties propiedades) {
        super(propiedades);
    }

    /** El objeto del dardo de ese tipo (0 veneno, 1 náusea, 2 lentitud). */
    public static Item dardo(int tipo) {
        return switch (tipo) {
            case 1 -> ModuloFe.DARDO_NAUSEA.get();
            case 2 -> ModuloFe.DARDO_LENTITUD.get();
            default -> ModuloFe.DARDO_VENENO.get();
        };
    }

    private static int tipoDe(ItemStack dardo) {
        if (dardo.is(ModuloFe.DARDO_NAUSEA.get())) return 1;
        if (dardo.is(ModuloFe.DARDO_LENTITUD.get())) return 2;
        return 0;
    }

    @Override
    public Predicate<ItemStack> getAllSupportedProjectiles() {
        return s -> s.is(ModuloFe.DARDO_VENENO.get()) || s.is(ModuloFe.DARDO_NAUSEA.get()) || s.is(ModuloFe.DARDO_LENTITUD.get());
    }

    @Override
    public int getDefaultProjectileRange() {
        return 12;
    }

    @Override
    public int getUseDuration(ItemStack cerbatana) {
        return 72000;
    }

    @Override
    public UseAnim getUseAnimation(ItemStack cerbatana) {
        return UseAnim.TOOT_HORN;         // el brazo a la boca; el tubo, el modelo cerbatana_soplando
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level nivel, Player jugador, InteractionHand mano) {
        ItemStack cerbatana = jugador.getItemInHand(mano);
        if (!jugador.getAbilities().instabuild && jugador.getProjectile(cerbatana).isEmpty()) {
            return InteractionResultHolder.fail(cerbatana);
        }
        jugador.startUsingItem(mano);
        return InteractionResultHolder.consume(cerbatana);
    }

    @Override
    public void releaseUsing(ItemStack cerbatana, Level nivel, LivingEntity quien, int quedan) {
        if (!(quien instanceof Player jugador)) return;
        int usado = this.getUseDuration(cerbatana) - quedan;
        float fuerza = Math.min(1.0f, usado / (float) CARGA);
        if (fuerza < 0.2f) return;
        ItemStack municion = jugador.getProjectile(cerbatana);
        boolean gratis = jugador.getAbilities().instabuild;
        if (municion.isEmpty()) {
            if (!gratis) return;
            municion = new ItemStack(ModuloFe.DARDO_VENENO.get());
        }
        if (!nivel.isClientSide) {
            Dardo dardo = Dardo.deJugador(nivel, jugador, tipoDe(municion));
            dardo.shootFromRotation(jugador, jugador.getXRot(), jugador.getYRot(), 0.0f, fuerza * 2.0f, 0.5f);
            nivel.addFreshEntity(dardo);
            cerbatana.hurtAndBreak(1, jugador, j -> j.broadcastBreakEvent(jugador.getUsedItemHand()));
        }
        // solo lo oye quien sopla (muy bajito)
        nivel.playSound(jugador, jugador.getX(), jugador.getY(), jugador.getZ(), SoundEvents.ARROW_SHOOT, SoundSource.PLAYERS, 0.15f, 1.8f);
        if (!gratis) {
            municion.shrink(1);
            if (municion.isEmpty()) jugador.getInventory().removeItem(municion);
        }
        jugador.awardStat(Stats.ITEM_USED.get(this));
    }

    @Override
    public void appendHoverText(ItemStack objeto, @Nullable Level nivel, List<Component> lineas, TooltipFlag flag) {
        lineas.add(Component.translatable("item.yonga.cerbatana.desc").withStyle(ChatFormatting.GRAY));
    }
}
