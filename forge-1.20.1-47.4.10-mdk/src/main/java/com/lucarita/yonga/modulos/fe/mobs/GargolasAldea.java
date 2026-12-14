package com.lucarita.yonga.modulos.fe.mobs;

import com.lucarita.yonga.modulos.fe.ModuloFe;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.StructureTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.level.Level;
import net.minecraftforge.event.TickEvent;

/**
 * Gárgolas en los tejados de las ALDEAS NATURALES (las que genera el mundo; las que levanta un jugador no cuentan,
 * porque no son una estructura). De noche, cerca de un jugador que esté dentro de una aldea, de vez en cuando
 * aparece una gárgola ya colgada boca abajo de un alero, para que se vean. Como mucho unas pocas por aldea.
 */
public final class GargolasAldea {

    private static final int CADA = 300;            // ticks entre intentos (15 s)
    private static final float PROBABILIDAD = 0.35f;
    private static final int MAXIMO_CERCA = 3;      // gárgolas como mucho a menos de 64 bloques
    private static final int DISTANCIA_MIN = 12, DISTANCIA_MAX = 40;

    private GargolasAldea() {}

    public static void alTickNivel(TickEvent.LevelTickEvent evento) {
        if (evento.phase != TickEvent.Phase.END || !(evento.level instanceof ServerLevel nivel)) return;
        if (nivel.dimension() != Level.OVERWORLD || nivel.getGameTime() % CADA != 0) return;
        if (!nivel.isNight() || nivel.getDifficulty() == Difficulty.PEACEFUL
                || !nivel.getGameRules().getBoolean(net.minecraft.world.level.GameRules.RULE_DOMOBSPAWNING)) return;
        RandomSource azar = nivel.random;
        for (ServerPlayer jugador : nivel.players()) {
            if (jugador.isSpectator() || azar.nextFloat() > PROBABILIDAD) continue;
            if (!enAldea(nivel, jugador.blockPosition())) continue;
            int cerca = nivel.getEntitiesOfClass(Gargola.class, jugador.getBoundingBox().inflate(64)).size();
            if (cerca >= MAXIMO_CERCA) continue;
            BlockPos sitio = buscarAlero(nivel, jugador.blockPosition(), azar);
            if (sitio == null) continue;
            Gargola gargola = ModuloFe.GARGOLA.get().create(nivel);
            if (gargola == null) continue;
            gargola.moveTo(sitio.getX() + 0.5, sitio.getY(), sitio.getZ() + 0.5, azar.nextFloat() * 360f, 0f);
            gargola.finalizeSpawn(nivel, nivel.getCurrentDifficultyAt(sitio), MobSpawnType.NATURAL, null, null);
            gargola.colgarDe(sitio);
            nivel.addFreshEntity(gargola);
        }
    }

    private static boolean enAldea(ServerLevel nivel, BlockPos p) {
        return nivel.structureManager().getStructureWithPieceAt(p, StructureTags.VILLAGE).isValid();
    }

    /** Que sea un alero y no el techo de dentro de una casa: al lado tiene que verse el cielo. */
    private static boolean alAireLibre(ServerLevel nivel, BlockPos p) {
        for (net.minecraft.core.Direction lado : net.minecraft.core.Direction.Plane.HORIZONTAL) {
            if (nivel.canSeeSky(p.relative(lado))) return true;
        }
        return false;
    }

    /** Un hueco debajo de un tejado o alero de la aldea (bloque firme encima, aire debajo y cielo al lado). */
    private static BlockPos buscarAlero(ServerLevel nivel, BlockPos centro, RandomSource azar) {
        for (int i = 0; i < 40; i++) {
            double angulo = azar.nextDouble() * Math.PI * 2;
            int distancia = DISTANCIA_MIN + azar.nextInt(DISTANCIA_MAX - DISTANCIA_MIN);
            int x = centro.getX() + (int) (Math.cos(angulo) * distancia);
            int z = centro.getZ() + (int) (Math.sin(angulo) * distancia);
            // de arriba abajo: el primer bloque firme bajo el cielo es el tejado; buscamos aire justo debajo de su borde
            int arriba = nivel.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
            for (int y = arriba - 1; y > arriba - 6; y--) {
                BlockPos p = new BlockPos(x, y, z);
                if (Gargola.sitioParaColgarse(nivel, p) && p.getY() > centro.getY() - 2
                        && nivel.getBlockState(p.below(2)).isAir() && alAireLibre(nivel, p) && enAldea(nivel, p)) {
                    return p;
                }
            }
        }
        return null;
    }
}
