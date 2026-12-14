package com.lucarita.yonga.modulos.fe.mazmorras;

import com.lucarita.yonga.modulos.Modulo;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.LevelHeightAccessor;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureType;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePiecesBuilder;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Random;

/**
 * Las ruinas de un jefe (yonga:ruinas_jefe). En los JSON de data/yonga/worldgen/structure:
 *   "jefe": "pez" | "zor" | "rey" | "talasa"
 *   "mazmorra": false → cementerio con un cofre enterrado; true → cripta con la mazmorra de 2 a 10 pisos debajo.
 * Con el módulo de fe apagado no aparecen (el tipo se registra siempre porque los JSON lo nombran).
 */
public class RuinasJefe extends Structure {

    public static final Codec<RuinasJefe> CODEC = RecordCodecBuilder.create(i -> i.group(
            settingsCodec(i),
            Codec.STRING.fieldOf("jefe").forGetter(s -> s.estilo.id),
            Codec.BOOL.fieldOf("mazmorra").forGetter(s -> s.mazmorra)
    ).apply(i, RuinasJefe::new));

    static final int PRIMER_PISO = 14;   // bloques bajo la superficie hasta el suelo del primer piso
    static final int ENTRE_PISOS = 7;

    private final Estilo estilo;
    private final boolean mazmorra;

    public RuinasJefe(StructureSettings ajustes, String jefe, boolean mazmorra) {
        super(ajustes);
        this.estilo = Estilo.porId(jefe);
        this.mazmorra = mazmorra;
    }

    @Override
    public StructureType<?> type() {
        return Mazmorras.RUINAS_JEFE.get();
    }

    @Override
    protected Optional<GenerationStub> findGenerationPoint(GenerationContext ctx) {
        if (!Modulo.FE.activo()) return Optional.empty();
        ChunkPos chunk = ctx.chunkPos();
        int x = chunk.getMiddleBlockX(), z = chunk.getMiddleBlockZ();
        ChunkGenerator gen = ctx.chunkGenerator();
        LevelHeightAccessor alturas = ctx.heightAccessor();
        RandomState rs = ctx.randomState();

        // ni bajo el agua ni en una ladera demasiado empinada
        int y = gen.getFirstOccupiedHeight(x, z, Heightmap.Types.WORLD_SURFACE_WG, alturas, rs);
        int fondo = gen.getFirstOccupiedHeight(x, z, Heightmap.Types.OCEAN_FLOOR_WG, alturas, rs);
        if (y - fondo > 1) return Optional.empty();
        int min = y, max = y;
        int[][] muestras = {{-9, -9}, {9, -9}, {-9, 9}, {9, 9}, {0, -10}, {0, 10}, {-10, 0}, {10, 0}};
        for (int[] m : muestras) {
            int h = gen.getFirstOccupiedHeight(x + m[0], z + m[1], Heightmap.Types.WORLD_SURFACE_WG, alturas, rs);
            min = Math.min(min, h);
            max = Math.max(max, h);
        }
        if (max - min > 10) return Optional.empty();
        if (y <= alturas.getMinBuildHeight() + PRIMER_PISO + ENTRE_PISOS * 2 + 8) return Optional.empty();

        long semilla = ctx.random().nextLong();
        BlockPos centro = new BlockPos(x, y, z);
        int minimo = alturas.getMinBuildHeight();
        return Optional.of(new GenerationStub(centro, b -> generar(b, centro, semilla, minimo)));
    }

    private void generar(StructurePiecesBuilder b, BlockPos c, long semilla, int minimo) {
        Random r = new Random(semilla);
        int puerta = r.nextInt(4);
        b.addPiece(new PiezaRuinas(estilo, c.getX(), c.getY(), c.getZ(), mazmorra, semilla, puerta));
        if (!mazmorra) return;

        int pisos = 2 + r.nextInt(9);
        int y0 = c.getY() - PRIMER_PISO;
        while (pisos > 2 && y0 - ENTRE_PISOS * (pisos - 1) - 3 <= minimo + 4) pisos--;

        // el pozo de entrada, desde el suelo del mausoleo hasta el primer piso. Las escaleras se añaden al final:
        // las piezas se dibujan en orden y tienen que abrir su hueco después de los suelos y techos de los pisos
        List<PiezaEscalera> escaleras = new ArrayList<>();
        escaleras.add(new PiezaEscalera(estilo, c.getX() - 2, c.getZ() - 2, c.getY(), y0, 1 + 4 * puerta));

        // cada piso es más grande que el anterior (de 5x5 a 9x9 celdas) y su cuadrícula se coloca de forma que la
        // celda de llegada quede justo bajo la escalera del piso de arriba, sin alejarse más de 64 bloques del centro
        int llegaX = c.getX() - 2, llegaZ = c.getZ() - 2;   // esquina de la celda de llegada (5x5 por dentro)
        for (int k = 0; k < pisos; k++) {
            int ancho = Math.min(9, 5 + k / 2 + r.nextInt(2));
            int ax = colocar(r, llegaX, c.getX(), ancho), az = colocar(r, llegaZ, c.getZ(), ancho);
            int x0 = llegaX - 1 - 6 * ax, z0 = llegaZ - 1 - 6 * az;
            int yk = y0 - ENTRE_PISOS * k;
            boolean ultimo = k == pisos - 1;
            long semillaPiso = semilla * 31L + k * 1000003L;
            PiezaPiso piso = new PiezaPiso(estilo, x0, yk, z0, ancho, semillaPiso, az * ancho + ax, ultimo, k);
            b.addPiece(piso);
            if (!ultimo) {
                Laberinto l = piso.plano();
                llegaX = x0 + 1 + 6 * l.x(l.salida);
                llegaZ = z0 + 1 + 6 * l.z(l.salida);
                int giro = Math.floorMod(PiezaEscalera.medio(l.puertaSalida()) - 12, 16);
                escaleras.add(new PiezaEscalera(estilo, llegaX, llegaZ, yk, yk - ENTRE_PISOS, giro));
            }
        }
        escaleras.forEach(b::addPiece);
    }

    /** En qué columna (o fila) de la cuadrícula cae la celda de llegada para no salirse de ±64 bloques del centro. */
    private static int colocar(Random r, int llega, int centro, int ancho) {
        int desde = 0, hasta = ancho - 1;
        // x0 = llega - 1 - 6a  tiene que cumplir  x0 >= centro - 64  y  x0 + 6 * ancho <= centro + 64
        hasta = Math.min(hasta, Math.floorDiv(llega - 1 - (centro - 64), 6));
        desde = Math.max(desde, Math.floorDiv(llega - 1 + 6 * ancho - (centro + 64) + 5, 6));
        if (hasta < desde) return Math.max(0, Math.min(ancho - 1, desde));
        return desde + r.nextInt(hasta - desde + 1);
    }
}
