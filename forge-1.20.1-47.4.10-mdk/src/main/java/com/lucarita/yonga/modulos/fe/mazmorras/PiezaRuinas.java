package com.lucarita.yonga.modulos.fe.mazmorras;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CampfireBlock;
import net.minecraft.world.level.block.CandleBlock;
import net.minecraft.world.level.block.SkullBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.SlabType;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceSerializationContext;

/**
 * Las ruinas en la superficie: una explanada con su muro roto, pilares caídos y tumbas, todo del estilo del jefe.
 *   - Cementerio (mazmorra = false): un obelisco en el centro y una tumba grande; bajo ella, a 5 bloques, una
 *     cripta pequeña con el cofre escondido.
 *   - Cripta (mazmorra = true): un mausoleo de 11 x 11 sobre el pozo de la escalera que baja a la mazmorra.
 */
public class PiezaRuinas extends PiezaBase {

    static final int RADIO = 11;

    private final int cx, y, cz, puerta;
    private final boolean mazmorra;
    private final long semilla;

    public PiezaRuinas(Estilo estilo, int cx, int y, int cz, boolean mazmorra, long semilla, int puerta) {
        super(Mazmorras.PIEZA_RUINAS.get(), estilo,
                new BoundingBox(cx - RADIO - 1, y - 9, cz - RADIO - 1, cx + RADIO + 1, y + 12, cz + RADIO + 1));
        this.cx = cx;
        this.y = y;
        this.cz = cz;
        this.mazmorra = mazmorra;
        this.semilla = semilla;
        this.puerta = puerta;
    }

    public PiezaRuinas(CompoundTag tag) {
        super(Mazmorras.PIEZA_RUINAS.get(), tag);
        this.cx = tag.getInt("CX");
        this.y = tag.getInt("Y");
        this.cz = tag.getInt("CZ");
        this.mazmorra = tag.getBoolean("Mazmorra");
        this.semilla = tag.getLong("Semilla");
        this.puerta = tag.getInt("Puerta");
    }

    @Override
    protected void addAdditionalSaveData(StructurePieceSerializationContext ctx, CompoundTag tag) {
        guardarEstilo(tag);
        tag.putInt("CX", cx);
        tag.putInt("Y", y);
        tag.putInt("CZ", cz);
        tag.putBoolean("Mazmorra", mazmorra);
        tag.putLong("Semilla", semilla);
        tag.putInt("Puerta", puerta);
    }

    /** 0 = N, 1 = E, 2 = S, 3 = O. */
    static Direction lado(int puerta) {
        return switch (puerta & 3) {
            case 1 -> Direction.EAST;
            case 2 -> Direction.SOUTH;
            case 3 -> Direction.WEST;
            default -> Direction.NORTH;
        };
    }

    private BlockState tierra() {
        return switch (estilo) {
            case PEZ -> Blocks.GRAVEL.defaultBlockState();
            case ZOR -> Blocks.COARSE_DIRT.defaultBlockState();
            case REY -> Blocks.SAND.defaultBlockState();
            case TALASA -> Blocks.MUD.defaultBlockState();
        };
    }

    private static int ruido(int x, int z, int sal) {
        long h = x * 73428767L ^ z * 912931L ^ sal * 1299709L;
        h = (h ^ (h >>> 13)) * 0x5DEECE66DL;
        return (int) ((h >>> 20) & 1023);
    }

    /** ¿Está (dx, dz) en el camino de la entrada? */
    private boolean enCamino(int dx, int dz) {
        Direction d = lado(puerta);
        int a = dx * d.getStepX() + dz * d.getStepZ();          // a lo largo del camino
        int b = dx * d.getStepZ() - dz * d.getStepX();          // de lado
        return a > 0 && Math.abs(b) <= 1;
    }

    @Override
    public void postProcess(WorldGenLevel nivel, StructureManager estructuras, ChunkGenerator generador, RandomSource azar,
                            BoundingBox trozo, ChunkPos chunk, BlockPos pivote) {
        // 1. la explanada: cimientos hacia abajo, suelo y aire por encima
        for (int dx = -RADIO; dx <= RADIO; dx++) {
            for (int dz = -RADIO; dz <= RADIO; dz++) {
                int d2 = dx * dx + dz * dz;
                if (d2 > RADIO * RADIO + 4) continue;
                int x = cx + dx, z = cz + dz;
                if (!trozo.isInside(new BlockPos(x, y, z))) continue;
                for (int yy = y - 1; yy >= y - 7; yy--) {
                    BlockState abajo = leer(nivel, trozo, x, yy, z);
                    if (!abajo.isAir() && abajo.getFluidState().isEmpty() && abajo.isSolid()) break;
                    poner(nivel, trozo, x, yy, z, estilo.pared(x, yy, z));
                }
                boolean borde = d2 > (RADIO - 2) * (RADIO - 2);
                int n = ruido(x, z, 1);
                poner(nivel, trozo, x, y, z, (borde ? n < 400 : n < 700) ? estilo.suelo(x, y, z) : tierra());
                for (int yy = y + 1; yy <= y + 11; yy++) aire(nivel, trozo, x, yy, z);
            }
        }

        RandomSource r = RandomSource.create(semilla);

        // 2. el muro roto alrededor
        for (int dx = -RADIO; dx <= RADIO; dx++) {
            for (int dz = -RADIO; dz <= RADIO; dz++) {
                int d2 = dx * dx + dz * dz;
                if (d2 < (RADIO - 1) * (RADIO - 1) || d2 > RADIO * RADIO || enCamino(dx, dz)) continue;
                int x = cx + dx, z = cz + dz;
                int alto = new int[]{0, 0, 1, 1, 2, 2, 3, 4}[ruido(x, z, 2) & 7];
                for (int h = 1; h <= alto; h++) poner(nivel, trozo, x, y + h, z, estilo.pared(x, y + h, z));
                if (alto > 0 && ruido(x, z, 3) < 300) {
                    poner(nivel, trozo, x, y + alto + 1, z, estilo.muro.defaultBlockState());
                }
            }
        }

        // 3. pilares caídos
        int pilares = 5 + r.nextInt(3);
        for (int i = 0; i < pilares; i++) {
            double a = (i + r.nextDouble() * 0.4) * Math.PI * 2 / pilares;
            int px = cx + (int) Math.round(Math.cos(a) * 8), pz = cz + (int) Math.round(Math.sin(a) * 8);
            if (enCamino(px - cx, pz - cz)) continue;
            int alto = 1 + r.nextInt(5);
            for (int h = 1; h <= alto; h++) poner(nivel, trozo, px, y + h, pz, estilo.pilar.defaultBlockState());
            if (alto >= 4 && r.nextBoolean()) poner(nivel, trozo, px, y + alto + 1, pz, estilo.luz.defaultBlockState());
            else if (r.nextBoolean()) poner(nivel, trozo, px, y + alto + 1, pz, estilo.losa.defaultBlockState());
            // el trozo caído al lado
            if (alto <= 2) {
                Direction d = Direction.Plane.HORIZONTAL.getRandomDirection(r);
                for (int k = 1; k <= 2 + r.nextInt(2); k++) {
                    poner(nivel, trozo, px + d.getStepX() * k, y + 1, pz + d.getStepZ() * k, estilo.pilar.defaultBlockState());
                }
            }
        }

        // 4. el centro: obelisco y tumba con cofre, o el mausoleo
        Direction tumbaDir = lado(puerta + 2);
        int tx = cx + tumbaDir.getStepX() * 7, tz = cz + tumbaDir.getStepZ() * 7;
        if (mazmorra) mausoleo(nivel, trozo, r);
        else {
            obelisco(nivel, trozo);
            tumbaGrande(nivel, trozo, r, tx, tz, tumbaDir);
        }

        // 5. tumbas
        int tumbas = 10 + r.nextInt(6);
        for (int i = 0; i < tumbas; i++) {
            double a = r.nextDouble() * Math.PI * 2;
            double dist = 6.5 + r.nextDouble() * 3;
            int gx = cx + (int) Math.round(Math.cos(a) * dist), gz = cz + (int) Math.round(Math.sin(a) * dist);
            if (enCamino(gx - cx, gz - cz) || (!mazmorra && Math.abs(gx - tx) <= 2 && Math.abs(gz - tz) <= 2)) continue;
            tumba(nivel, trozo, r, gx, gz);
        }

        // 6. lo propio de cada jefe
        for (int i = 0; i < 12; i++) {
            int dx = r.nextInt(RADIO * 2 - 3) - RADIO + 2, dz = r.nextInt(RADIO * 2 - 3) - RADIO + 2;
            if (Math.abs(dx) <= 5 && Math.abs(dz) <= 5) continue;
            adornoJefe(nivel, trozo, r, cx + dx, cz + dz);
        }
    }

    private void tumba(WorldGenLevel nivel, BoundingBox trozo, RandomSource r, int gx, int gz) {
        Direction mira = r.nextBoolean() ? Direction.SOUTH : Direction.EAST;
        // la lápida
        int tipo = r.nextInt(4);
        if (tipo == 0) {
            poner(nivel, trozo, gx, y + 1, gz, estilo.muro.defaultBlockState());
            poner(nivel, trozo, gx, y + 2, gz, estilo.muro.defaultBlockState());
        } else if (tipo == 1) {
            poner(nivel, trozo, gx, y + 1, gz, estilo.pared(gx, y + 1, gz));
            poner(nivel, trozo, gx, y + 2, gz, estilo.losa.defaultBlockState());
        } else if (tipo == 2) {
            poner(nivel, trozo, gx, y + 1, gz, estilo.escalera.defaultBlockState().setValue(StairBlock.FACING, mira.getOpposite()));
        } else {
            poner(nivel, trozo, gx, y + 1, gz, estilo.pilar.defaultBlockState());
            poner(nivel, trozo, gx, y + 2, gz, Blocks.SKELETON_SKULL.defaultBlockState()
                    .setValue(SkullBlock.ROTATION, mira == Direction.SOUTH ? 0 : 12));
        }
        // la tierra removida y algo encima
        for (int k = 1; k <= 2; k++) {
            int x = gx + mira.getStepX() * k, z = gz + mira.getStepZ() * k;
            poner(nivel, trozo, x, y, z, tierra());
            if (k == 2 && r.nextFloat() < 0.6F) poner(nivel, trozo, x, y + 1, z, flor(r));
        }
    }

    private BlockState flor(RandomSource r) {
        if (r.nextInt(3) == 0) {
            return Blocks.CANDLE.defaultBlockState().setValue(CandleBlock.CANDLES, 1 + r.nextInt(3))
                    .setValue(CandleBlock.LIT, r.nextBoolean());
        }
        return switch (estilo) {
            case PEZ -> Blocks.LILY_OF_THE_VALLEY.defaultBlockState();
            case ZOR -> Blocks.WITHER_ROSE.defaultBlockState();
            case REY -> Blocks.DEAD_BUSH.defaultBlockState();
            case TALASA -> Blocks.BLUE_ORCHID.defaultBlockState();
        };
    }

    private void obelisco(WorldGenLevel nivel, BoundingBox trozo) {
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                boolean centro = dx == 0 && dz == 0;
                poner(nivel, trozo, cx + dx, y + 1, cz + dz, centro ? estilo.pared(cx, y + 1, cz)
                        : estilo.losa.defaultBlockState().setValue(SlabBlock.TYPE, SlabType.TOP));
                poner(nivel, trozo, cx + dx, y, cz + dz, estilo.acento.defaultBlockState());
            }
        }
        for (int h = 2; h <= 6; h++) poner(nivel, trozo, cx, y + h, cz, estilo.pilar.defaultBlockState());
        poner(nivel, trozo, cx, y + 7, cz, estilo.acento.defaultBlockState());
        poner(nivel, trozo, cx, y + 8, cz, estilo.luz == Blocks.SEA_LANTERN ? Blocks.SEA_LANTERN.defaultBlockState()
                : estilo.luz.defaultBlockState());
    }

    /** La tumba grande (la que esconde el cofre) y, cinco bloques por debajo, su cripta. */
    private void tumbaGrande(WorldGenLevel nivel, BoundingBox trozo, RandomSource r, int tx, int tz, Direction hacia) {
        // la losa de 3 x 2 sobre el suelo, con la lápida grande detrás
        Direction lado = hacia.getClockWise();
        for (int a = -1; a <= 1; a++) {
            for (int b = 0; b <= 1; b++) {
                int x = tx + lado.getStepX() * a + hacia.getStepX() * b;
                int z = tz + lado.getStepZ() * a + hacia.getStepZ() * b;
                poner(nivel, trozo, x, y + 1, z, estilo.losa.defaultBlockState());
            }
        }
        int lx = tx + hacia.getStepX() * 2, lz = tz + hacia.getStepZ() * 2;
        for (int a = -1; a <= 1; a++) {
            int x = lx + lado.getStepX() * a, z = lz + lado.getStepZ() * a;
            poner(nivel, trozo, x, y + 1, z, estilo.pared(x, y + 1, z));
            poner(nivel, trozo, x, y + 2, z, a == 0 ? estilo.acento.defaultBlockState() : estilo.pared(x, y + 2, z));
        }
        poner(nivel, trozo, lx, y + 3, lz, Blocks.SKELETON_SKULL.defaultBlockState()
                .setValue(SkullBlock.ROTATION, rotacionCalavera(hacia.getOpposite())));
        poner(nivel, trozo, tx - hacia.getStepX(), y + 1, tz - hacia.getStepZ(), flor(r));

        // la cripta enterrada: 3 x 3 x 2 de aire dentro de una caja de 5 x 5 x 4
        int fondo = y - 6;
        for (int dx = -2; dx <= 2; dx++) {
            for (int dz = -2; dz <= 2; dz++) {
                for (int dy = 0; dy <= 3; dy++) {
                    boolean caja = Math.abs(dx) == 2 || Math.abs(dz) == 2 || dy == 0 || dy == 3;
                    int x = tx + dx, z = tz + dz;
                    if (caja) poner(nivel, trozo, x, fondo + dy, z, estilo.pared(x, fondo + dy, z));
                    else aire(nivel, trozo, x, fondo + dy, z);
                }
            }
        }
        cofre(nivel, trozo, r, tx, fondo + 1, tz, hacia.getOpposite(), estilo.botinRuinas());
        poner(nivel, trozo, tx + lado.getStepX(), fondo + 1, tz + lado.getStepZ(), Blocks.SKELETON_SKULL.defaultBlockState());
        poner(nivel, trozo, tx - lado.getStepX(), fondo + 1, tz - lado.getStepZ(),
                Blocks.CANDLE.defaultBlockState().setValue(CandleBlock.CANDLES, 3));
        poner(nivel, trozo, tx, fondo + 2, tz + 1, Blocks.COBWEB.defaultBlockState());
    }

    private static int rotacionCalavera(Direction d) {
        return switch (d) {
            case SOUTH -> 0;
            case WEST -> 4;
            case NORTH -> 8;
            default -> 12;
        };
    }

    /** El mausoleo de 11 x 11 sobre el pozo (el pozo y su escalera los pone PiezaEscalera). */
    private void mausoleo(WorldGenLevel nivel, BoundingBox trozo, RandomSource r) {
        Direction d = lado(puerta);
        for (int dx = -5; dx <= 5; dx++) {
            for (int dz = -5; dz <= 5; dz++) {
                int x = cx + dx, z = cz + dz;
                boolean muro = Math.abs(dx) == 5 || Math.abs(dz) == 5;
                boolean esquina = Math.abs(dx) == 5 && Math.abs(dz) == 5;
                poner(nivel, trozo, x, y, z, estilo.suelo(x, y, z));
                for (int h = 1; h <= 5; h++) {
                    if (esquina) poner(nivel, trozo, x, y + h, z, estilo.pilar.defaultBlockState());
                    else if (muro) poner(nivel, trozo, x, y + h, z, estilo.pared(x, y + h, z));
                }
                poner(nivel, trozo, x, y + 6, z, esquina ? estilo.acento.defaultBlockState() : estilo.pared(x, y + 6, z));
                if (muro && !esquina && (dx + dz & 1) == 0) poner(nivel, trozo, x, y + 7, z, estilo.muro.defaultBlockState());
                // la barandilla alrededor del pozo (con un hueco delante de la escalera)
                boolean barandilla = Math.max(Math.abs(dx), Math.abs(dz)) == 3;
                int a = dx * d.getStepX() + dz * d.getStepZ(), b = dx * d.getStepZ() - dz * d.getStepX();
                if (barandilla && !(a == 3 && Math.abs(b) <= 1)) poner(nivel, trozo, x, y + 1, z, estilo.muro.defaultBlockState());
            }
        }
        // la puerta (3 de ancho, 3 de alto) y su arco
        for (int b = -1; b <= 1; b++) {
            int x = cx + d.getStepX() * 5 + d.getStepZ() * b, z = cz + d.getStepZ() * 5 - d.getStepX() * b;
            for (int h = 1; h <= 3; h++) aire(nivel, trozo, x, y + h, z);
            poner(nivel, trozo, x, y + 4, z, estilo.escalera.defaultBlockState()
                    .setValue(StairBlock.FACING, b == 0 ? d : d.getOpposite())
                    .setValue(StairBlock.HALF, net.minecraft.world.level.block.state.properties.Half.TOP));
        }
        // luces dentro y un par de calaveras
        luzColgada(nivel, trozo, cx + 4, y + 5, cz + 4);
        luzColgada(nivel, trozo, cx - 4, y + 5, cz + 4);
        luzColgada(nivel, trozo, cx + 4, y + 5, cz - 4);
        luzColgada(nivel, trozo, cx - 4, y + 5, cz - 4);
        poner(nivel, trozo, cx + 4, y + 1, cz - 4, Blocks.SKELETON_SKULL.defaultBlockState().setValue(SkullBlock.ROTATION, r.nextInt(16)));
        poner(nivel, trozo, cx - 4, y + 1, cz + 4, Blocks.DECORATED_POT.defaultBlockState());
        // dos braseros/estatuas a los lados de la puerta, por fuera
        for (int b = -2; b <= 2; b += 4) {
            int x = cx + d.getStepX() * 6 + d.getStepZ() * b, z = cz + d.getStepZ() * 6 - d.getStepX() * b;
            poner(nivel, trozo, x, y + 1, z, estilo.pilar.defaultBlockState());
            poner(nivel, trozo, x, y + 2, z, estilo == Estilo.ZOR ? Blocks.CAMPFIRE.defaultBlockState()
                    : estilo.luz.defaultBlockState());
        }
    }

    private void adornoJefe(WorldGenLevel nivel, BoundingBox trozo, RandomSource r, int x, int z) {
        switch (estilo) {
            case PEZ -> {
                if (r.nextBoolean()) poner(nivel, trozo, x, y + 1, z, Blocks.LIGHT_BLUE_STAINED_GLASS.defaultBlockState());
                else poner(nivel, trozo, x, y + 1, z, Blocks.SNOW.defaultBlockState());
            }
            case ZOR -> {
                if (r.nextInt(3) == 0) poner(nivel, trozo, x, y + 1, z, Blocks.CAMPFIRE.defaultBlockState()
                        .setValue(CampfireBlock.LIT, r.nextBoolean()));
                else poner(nivel, trozo, x, y, z, Blocks.MAGMA_BLOCK.defaultBlockState());
            }
            case REY -> {
                if (r.nextBoolean()) poner(nivel, trozo, x, y + 1, z, Blocks.DECORATED_POT.defaultBlockState());
                else poner(nivel, trozo, x, y + 1, z, Blocks.CHISELED_SANDSTONE.defaultBlockState());
            }
            case TALASA -> {
                if (r.nextBoolean()) poner(nivel, trozo, x, y, z, Blocks.WATER.defaultBlockState());
                else poner(nivel, trozo, x, y + 1, z, Blocks.PRISMARINE_WALL.defaultBlockState());
            }
        }
    }
}
