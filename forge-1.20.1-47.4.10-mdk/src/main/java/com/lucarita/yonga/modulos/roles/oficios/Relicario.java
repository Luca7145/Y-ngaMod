package com.lucarita.yonga.modulos.roles.oficios;

import com.lucarita.yonga.modulos.roles.ModuloRoles;
import com.lucarita.yonga.modulos.roles.cara.AccesoCara;
import com.lucarita.yonga.modulos.roles.cara.Cara;
import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.Level;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingExperienceDropEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * RELICARIO (lo fabrica el Sacerdote Maestro; lo puede llevar cualquiera, en el hueco de cara).
 * Si mueres con él puesto, mueres igual (pantalla de muerte, vuelves a tu cama), pero vuelves con TODO tu inventario
 * y tu experiencia. El relicario se rompe al usarse. Un tótem en la mano salta antes (no llegas a morir) y entonces el
 * relicario no se gasta.
 *
 * Cómo: al morir (LivingDeathEvent, lo último, por si otro mod lo cancela) se guarda el inventario y la experiencia
 * en los datos del jugador y se vacía, así no se suelta nada; al reaparecer (PlayerEvent.Clone) se devuelve todo.
 */
public final class Relicario {

    private static final String DATOS = "yonga_relicario";

    private Relicario() {}

    public static class Objeto extends Item {
        public Objeto(Properties propiedades) {
            super(propiedades.stacksTo(1).rarity(Rarity.EPIC).fireResistant());
        }

        @Override
        public boolean isFoil(ItemStack objeto) {
            return true;
        }

        @Override
        public void appendHoverText(ItemStack objeto, @Nullable Level nivel, List<Component> texto, TooltipFlag avanzado) {
            texto.add(Component.translatable("item.yonga.relicario.desc").withStyle(ChatFormatting.GRAY));
        }
    }

    public static void alMorir(LivingDeathEvent evento) {
        if (evento.isCanceled() || !(evento.getEntity() instanceof ServerPlayer jugador)) return;
        if (jugador.level().getGameRules().getBoolean(GameRules.RULE_KEEPINVENTORY)) return;   // no hace falta
        if (!Cara.obtener(jugador).is(ModuloRoles.RELICARIO.get())) return;

        // el relicario se rompe
        ((AccesoCara) jugador).yonga$cara().setItem(0, ItemStack.EMPTY);
        CompoundTag guardado = new CompoundTag();
        guardado.put("Inventario", jugador.getInventory().save(new ListTag()));
        guardado.putInt("Nivel", jugador.experienceLevel);
        guardado.putFloat("Progreso", jugador.experienceProgress);
        guardado.putInt("Total", jugador.totalExperience);
        jugador.getPersistentData().put(DATOS, guardado);
        jugador.getInventory().clearContent();

        jugador.level().playSound(null, jugador.blockPosition(), SoundEvents.TOTEM_USE, SoundSource.PLAYERS, 0.8F, 1.4F);
        jugador.displayClientMessage(Component.translatable("yonga.relicario.roto").withStyle(ChatFormatting.GOLD), false);
    }

    /** Que no suelte las bolitas de experiencia: se la devolvemos entera. */
    public static void alSoltarExperiencia(LivingExperienceDropEvent evento) {
        if (evento.getEntity() instanceof ServerPlayer jugador && jugador.getPersistentData().contains(DATOS)) {
            evento.setDroppedExperience(0);
        }
    }

    public static void alReaparecer(PlayerEvent.Clone evento) {
        if (!evento.isWasDeath()) return;
        CompoundTag datos = evento.getOriginal().getPersistentData();
        if (!datos.contains(DATOS)) return;
        CompoundTag guardado = datos.getCompound(DATOS);
        datos.remove(DATOS);
        var nuevo = evento.getEntity();
        nuevo.getInventory().load(guardado.getList("Inventario", 10));
        nuevo.experienceLevel = guardado.getInt("Nivel");
        nuevo.experienceProgress = guardado.getFloat("Progreso");
        nuevo.totalExperience = guardado.getInt("Total");
        nuevo.getPersistentData().remove(DATOS);
    }
}
