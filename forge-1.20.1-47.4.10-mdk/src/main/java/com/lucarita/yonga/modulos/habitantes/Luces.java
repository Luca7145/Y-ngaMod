package com.lucarita.yonga.modulos.habitantes;

import com.lucarita.yonga.modulos.habitantes.muebles.MuebleBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.block.AbstractCandleBlock;
import net.minecraft.world.level.block.CampfireBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

/**
 * Las luces de una casa (alrededor de la cama): velas, tartas con vela, los muebles que se encienden (lámparas,
 * candelabros, braseros, la estufa, la tele…) y la hoguera. Al llegar por la noche se encienden; al acostarse se apagan
 * (la hoguera no: se queda encendida toda la noche).
 */
public final class Luces {

    private Luces() {}

    private static final int RADIO = 7, ABAJO = 2, ARRIBA = 4;

    public static void encender(ServerLevel nivel, BlockPos cama) {
        cambiar(nivel, cama, true);
    }

    public static void apagar(ServerLevel nivel, BlockPos cama) {
        cambiar(nivel, cama, false);
    }

    private static void cambiar(ServerLevel nivel, BlockPos cama, boolean encender) {
        boolean alguna = false;
        for (BlockPos p : BlockPos.betweenClosed(cama.offset(-RADIO, -ABAJO, -RADIO), cama.offset(RADIO, ARRIBA, RADIO))) {
            if (!nivel.isLoaded(p)) continue;
            BlockState e = nivel.getBlockState(p);
            if (!e.hasProperty(BlockStateProperties.LIT) || e.getValue(BlockStateProperties.LIT) == encender) continue;
            boolean vale = e.getBlock() instanceof MuebleBlock || e.getBlock() instanceof AbstractCandleBlock
                    || (encender && e.getBlock() instanceof CampfireBlock);
            if (!vale) continue;
            if (e.hasProperty(BlockStateProperties.WATERLOGGED) && e.getValue(BlockStateProperties.WATERLOGGED)) continue;
            if (e.getBlock() instanceof MuebleBlock) {
                MuebleBlock.encender(nivel, p.immutable(), e, encender);
            } else {
                nivel.setBlock(p, e.setValue(BlockStateProperties.LIT, encender), 3);
            }
            alguna = true;
        }
        if (alguna) {
            nivel.playSound(null, cama, encender ? SoundEvents.FLINTANDSTEEL_USE : SoundEvents.CANDLE_EXTINGUISH,
                    SoundSource.NEUTRAL, 0.5f, 1.0f);
        }
    }
}
