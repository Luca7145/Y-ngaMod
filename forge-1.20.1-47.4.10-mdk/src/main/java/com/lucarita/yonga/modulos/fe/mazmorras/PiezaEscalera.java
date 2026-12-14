package com.lucarita.yonga.modulos.fe.mazmorras;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceSerializationContext;

/**
 * Una escalera de caracol en un hueco de 5x5: un pilar de 3x3 en el centro y un escalón por cada paso del anillo
 * que lo rodea (16 pasos por vuelta), bajando un bloque por paso desde el suelo de arriba (y = arriba) hasta el
 * suelo de abajo (y = abajo). Lo que sobra de la primera vuelta queda como rellano a la altura de arriba.
 * El anillo empieza en el paso "giro" (0 = la esquina noroeste, y luego en el sentido de las agujas del reloj).
 */
public class PiezaEscalera extends PiezaBase {

    // el anillo de 5x5, desde la esquina noroeste en el sentido de las agujas del reloj
    static final int[][] ANILLO = {
            {0, 0}, {1, 0}, {2, 0}, {3, 0}, {4, 0}, {4, 1}, {4, 2}, {4, 3},
            {4, 4}, {3, 4}, {2, 4}, {1, 4}, {0, 4}, {0, 3}, {0, 2}, {0, 1}};

    /** El paso del anillo que queda en el centro de cada lado (N, E, S, O). */
    static int medio(int puerta) {
        return switch (puerta) {
            case Laberinto.E -> 6;
            case Laberinto.S -> 10;
            case Laberinto.O -> 14;
            default -> 2;
        };
    }

    private final int x0, z0, arriba, abajo, giro;

    public PiezaEscalera(Estilo estilo, int x0, int z0, int arriba, int abajo, int giro) {
        super(Mazmorras.PIEZA_ESCALERA.get(), estilo, new BoundingBox(x0 - 1, abajo, z0 - 1, x0 + 5, arriba + 4, z0 + 5));
        this.x0 = x0;
        this.z0 = z0;
        this.arriba = arriba;
        this.abajo = abajo;
        this.giro = giro;
    }

    public PiezaEscalera(CompoundTag tag) {
        super(Mazmorras.PIEZA_ESCALERA.get(), tag);
        this.x0 = tag.getInt("X0");
        this.z0 = tag.getInt("Z0");
        this.arriba = tag.getInt("Arriba");
        this.abajo = tag.getInt("Abajo");
        this.giro = tag.getInt("Giro");
    }

    @Override
    protected void addAdditionalSaveData(StructurePieceSerializationContext ctx, CompoundTag tag) {
        guardarEstilo(tag);
        tag.putInt("X0", x0);
        tag.putInt("Z0", z0);
        tag.putInt("Arriba", arriba);
        tag.putInt("Abajo", abajo);
        tag.putInt("Giro", giro);
    }

    @Override
    public void postProcess(WorldGenLevel nivel, StructureManager estructuras, ChunkGenerator generador, RandomSource azar,
                            BoundingBox trozo, ChunkPos chunk, BlockPos pivote) {
        int caida = arriba - abajo;
        // la funda: el contorno de 7x7 entre el techo del piso de abajo y el suelo de arriba (por si hay cuevas)
        for (int y = abajo + 5; y <= arriba; y++) {
            for (int i = -1; i <= 5; i++) {
                poner(nivel, trozo, x0 + i, y, z0 - 1, estilo.pared(x0 + i, y, z0 - 1));
                poner(nivel, trozo, x0 + i, y, z0 + 5, estilo.pared(x0 + i, y, z0 + 5));
                poner(nivel, trozo, x0 - 1, y, z0 + i, estilo.pared(x0 - 1, y, z0 + i));
                poner(nivel, trozo, x0 + 5, y, z0 + i, estilo.pared(x0 + 5, y, z0 + i));
            }
        }
        // el hueco del anillo y el pilar del centro (con alguna luz metida)
        for (int y = abajo + 1; y <= arriba + 4; y++) {
            for (int[] a : ANILLO) aire(nivel, trozo, x0 + a[0], y, z0 + a[1]);
            for (int dx = 1; dx <= 3; dx++) {
                for (int dz = 1; dz <= 3; dz++) {
                    boolean centro = dx == 2 && dz == 2;
                    boolean luz = !centro && (dx == 2 || dz == 2) && Math.floorMod(y - abajo, 6) == 3;
                    poner(nivel, trozo, x0 + dx, y, z0 + dz, luz ? luzSolida() : estilo.pilar.defaultBlockState());
                }
            }
        }
        // el rellano de arriba (lo que no llega a ser escalón en la primera vuelta)
        for (int i = caida + 1; i <= 16; i++) {
            int[] a = ANILLO[Math.floorMod(giro + i, 16)];
            poner(nivel, trozo, x0 + a[0], arriba, z0 + a[1], estilo.suelo(x0 + a[0], arriba, z0 + a[1]));
        }
        // los escalones
        for (int i = 1; i <= caida; i++) {
            int[] a = ANILLO[Math.floorMod(giro + i, 16)];
            int[] antes = ANILLO[Math.floorMod(giro + i - 1, 16)];
            int dx = antes[0] - a[0], dz = antes[1] - a[1];
            Direction sube = dx > 0 ? Direction.EAST : dx < 0 ? Direction.WEST : dz > 0 ? Direction.SOUTH : Direction.NORTH;
            int y = arriba - i;
            if (i == caida) {
                poner(nivel, trozo, x0 + a[0], y, z0 + a[1], estilo.suelo(x0 + a[0], y, z0 + a[1]));
            } else {
                poner(nivel, trozo, x0 + a[0], y, z0 + a[1], estilo.escalera.defaultBlockState().setValue(StairBlock.FACING, sube));
            }
        }
    }
}
