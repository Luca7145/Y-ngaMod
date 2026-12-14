package com.lucarita.yonga.modulos.fe.mobs;

import com.lucarita.yonga.modulos.fe.ModuloFe;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.event.level.BlockEvent;

/**
 * El ritual de Tálasa, en el FONDO DEL MAR (o de un lago grande):
 *
 *        L . L        L = linterna marina en las cuatro esquinas, sobre la prismarina oscura
 *        . C .        C = un CONDUCTO en el centro: al ponerlo, empieza el ritual
 *        L . L
 *    sobre una plataforma de 3x3 de prismarina oscura.
 *
 * Tiene que estar bajo el agua, con al menos 10 bloques de agua encima y agua abierta alrededor (es donde se pelea).
 * Al completarse, el altar se consume, el agua se oscurece y Tálasa sube desde las profundidades (Talasa.invocar).
 */
public final class RitualTalasa {

    private static final int HONDO = 10;

    private RitualTalasa() {}

    public static void alColocar(BlockEvent.EntityPlaceEvent evento) {
        if (!evento.getPlacedBlock().is(Blocks.CONDUIT) || !(evento.getLevel() instanceof ServerLevel nivel)
                || !(evento.getEntity() instanceof Player jugador)) {
            return;
        }
        BlockPos centro = evento.getPos();
        if (!altarCompleto(nivel, centro)) return;
        if (!hondo(nivel, centro)) {
            jugador.displayClientMessage(Component.translatable("yonga.ritual.talasa_hondo").withStyle(ChatFormatting.RED), true);
            return;
        }
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                nivel.setBlock(centro.offset(dx, 0, dz), Blocks.WATER.defaultBlockState(), 3);
                nivel.setBlock(centro.offset(dx, -1, dz), Blocks.WATER.defaultBlockState(), 3);
            }
        }
        nivel.playSound(null, centro, SoundEvents.CONDUIT_DEACTIVATE, SoundSource.BLOCKS, 4.0f, 0.4f);
        nivel.playSound(null, centro, SoundEvents.ELDER_GUARDIAN_CURSE, SoundSource.BLOCKS, 4.0f, 0.6f);
        nivel.sendParticles(ParticleTypes.SQUID_INK, centro.getX() + 0.5, centro.getY() + 0.5, centro.getZ() + 0.5, 200, 2, 1, 2, 0.1);
        nivel.sendParticles(ParticleTypes.NAUTILUS, centro.getX() + 0.5, centro.getY() + 1.5, centro.getZ() + 0.5, 120, 2, 2, 2, 0.5);

        Talasa talasa = ModuloFe.TALASA.get().create(nivel);
        if (talasa == null) return;
        BlockPos altar = centro.below();
        talasa.moveTo(altar.getX() + 0.5, altar.getY() - 6.0, altar.getZ() + 0.5, 0.0f, 0.0f);
        talasa.invocar(altar);
        nivel.addFreshEntity(talasa);
    }

    private static boolean altarCompleto(Level nivel, BlockPos centro) {
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                if (!nivel.getBlockState(centro.offset(dx, -1, dz)).is(Blocks.DARK_PRISMARINE)) return false;
                BlockState encima = nivel.getBlockState(centro.offset(dx, 0, dz));
                boolean esquina = dx != 0 && dz != 0;
                if (esquina && !encima.is(Blocks.SEA_LANTERN)) return false;
                if (!esquina && (dx != 0 || dz != 0) && !nivel.getFluidState(centro.offset(dx, 0, dz)).is(FluidTags.WATER)) return false;
            }
        }
        return true;
    }

    /** Al menos HONDO bloques de agua encima del conducto y agua abierta alrededor a media altura. */
    private static boolean hondo(Level nivel, BlockPos centro) {
        for (int y = 1; y <= HONDO; y++) {
            if (!nivel.getFluidState(centro.above(y)).is(FluidTags.WATER)) return false;
        }
        int agua = 0, total = 0;
        BlockPos medio = centro.above(HONDO / 2);
        for (int dx = -8; dx <= 8; dx += 4) {
            for (int dz = -8; dz <= 8; dz += 4) {
                total++;
                if (nivel.getFluidState(medio.offset(dx, 0, dz)).is(FluidTags.WATER)) agua++;
            }
        }
        return agua >= total * 0.8;
    }
}
