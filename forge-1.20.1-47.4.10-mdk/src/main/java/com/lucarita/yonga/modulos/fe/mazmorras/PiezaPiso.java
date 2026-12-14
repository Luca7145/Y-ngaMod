package com.lucarita.yonga.modulos.fe.mazmorras;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.PotionUtils;
import net.minecraft.world.item.alchemy.Potions;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.BubbleColumnBlock;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CandleBlock;
import net.minecraft.world.level.block.SkullBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceSerializationContext;

/**
 * Un piso de la mazmorra: el laberinto de celdas de 5x5 (paredes de 1, 4 de alto), sus trampas, jaulas de
 * monstruos, cofres y luces. Bajo el suelo queda una capa de 1 (las trampas de foso la usan) y el piso de abajo.
 *   y = suelo:      el suelo del piso
 *   y + 1 .. + 4:   el aire (las puertas son de 3 x 3)
 *   y + 5:          el techo
 */
public class PiezaPiso extends PiezaBase {

    private final int x0, y, z0, ancho, llegada, piso, dificultad;
    private final long semilla;
    private final boolean ultimo;
    private Laberinto plano;

    public PiezaPiso(Estilo estilo, int x0, int y, int z0, int ancho, long semilla, int llegada, boolean ultimo, int piso) {
        super(Mazmorras.PIEZA_PISO.get(), estilo, new BoundingBox(x0, y - 2, z0, x0 + 6 * ancho, y + 5, z0 + 6 * ancho));
        this.x0 = x0;
        this.y = y;
        this.z0 = z0;
        this.ancho = ancho;
        this.semilla = semilla;
        this.llegada = llegada;
        this.ultimo = ultimo;
        this.piso = piso;
        this.dificultad = Estilo.nivel(piso);
    }

    public PiezaPiso(CompoundTag tag) {
        super(Mazmorras.PIEZA_PISO.get(), tag);
        this.x0 = tag.getInt("X0");
        this.y = tag.getInt("Y");
        this.z0 = tag.getInt("Z0");
        this.ancho = tag.getInt("Ancho");
        this.semilla = tag.getLong("Semilla");
        this.llegada = tag.getInt("Llegada");
        this.ultimo = tag.getBoolean("Ultimo");
        this.piso = tag.getInt("Piso");
        this.dificultad = Estilo.nivel(piso);
    }

    @Override
    protected void addAdditionalSaveData(StructurePieceSerializationContext ctx, CompoundTag tag) {
        guardarEstilo(tag);
        tag.putInt("X0", x0);
        tag.putInt("Y", y);
        tag.putInt("Z0", z0);
        tag.putInt("Ancho", ancho);
        tag.putLong("Semilla", semilla);
        tag.putInt("Llegada", llegada);
        tag.putBoolean("Ultimo", ultimo);
        tag.putInt("Piso", piso);
    }

    Laberinto plano() {
        if (plano == null) plano = new Laberinto(semilla, ancho, llegada, ultimo);
        return plano;
    }

    @Override
    public void postProcess(WorldGenLevel nivel, StructureManager estructuras, ChunkGenerator generador, RandomSource azar,
                            BoundingBox trozo, ChunkPos chunk, BlockPos pivote) {
        Laberinto l = plano();
        int maxX = x0 + 6 * ancho, maxZ = z0 + 6 * ancho;
        int desdeX = Math.max(x0, trozo.minX()), hastaX = Math.min(maxX, trozo.maxX());
        int desdeZ = Math.max(z0, trozo.minZ()), hastaZ = Math.min(maxZ, trozo.maxZ());

        // 1. suelo, techo, paredes, túneles y puertas
        for (int x = desdeX; x <= hastaX; x++) {
            for (int z = desdeZ; z <= hastaZ; z++) {
                poner(nivel, trozo, x, y, z, estilo.suelo(x, y, z));
                poner(nivel, trozo, x, y + 5, z, estilo.pared(x, y + 5, z));
                int lx = x - x0, lz = z - z0;
                int alto = altoEn(l, x, z);
                boolean nudo = lx % 6 == 0 && lz % 6 == 0;
                for (int dy = 1; dy <= 4; dy++) {
                    if (dy <= alto) aire(nivel, trozo, x, y + dy, z);
                    else if (nudo) poner(nivel, trozo, x, y + dy, z, estilo.pilar.defaultBlockState());
                    else poner(nivel, trozo, x, y + dy, z, estilo.pared(x, y + dy, z));
                }
            }
        }

        // 2. lo de dentro de cada celda y de cada sala
        for (int c = 0; c < ancho * ancho; c++) {
            if (l.sala[c] >= 0 || c == l.llegada || c == l.salida) continue;
            int ix = x0 + 1 + 6 * l.x(c), iz = z0 + 1 + 6 * l.z(c);
            if (!toca(trozo, ix - 1, iz - 1, ix + 5, iz + 5)) continue;
            RandomSource r = RandomSource.create(semilla ^ (c * 341873128712L + 132897987541L));
            if (l.camara[c]) camara(nivel, trozo, ix, iz, r);
            else tunel(nivel, trozo, l, c, ix, iz, r);
        }
        for (int s = 0; s < l.salas.size(); s++) {
            int[] sala = l.salas.get(s);
            int ix = x0 + 1 + 6 * sala[0], iz = z0 + 1 + 6 * sala[1];
            if (!toca(trozo, ix - 1, iz - 1, ix + 11, iz + 11)) continue;
            RandomSource r = RandomSource.create(semilla ^ (s * 9188273451L + 77161L));
            switch (sala[2]) {
                case Laberinto.SALA_SELLO -> salaSello(nivel, trozo, ix, iz, r);
                case Laberinto.BIBLIOTECA -> biblioteca(nivel, trozo, l, ix, iz, r);
                case Laberinto.ALMACEN -> almacen(nivel, trozo, l, ix, iz, r);
                case Laberinto.OSARIO -> osario(nivel, trozo, ix, iz, r);
                case Laberinto.ARENA -> arena(nivel, trozo, ix, iz, r);
                case Laberinto.PRISION -> prision(nivel, trozo, ix, iz, r);
                default -> salaJaula(nivel, trozo, ix, iz, r);
            }
        }
    }

    private static boolean toca(BoundingBox trozo, int ax, int az, int bx, int bz) {
        return bx >= trozo.minX() && ax <= trozo.maxX() && bz >= trozo.minZ() && az <= trozo.maxZ();
    }

    /**
     * Cuántos bloques de aire hay desde el suelo en esta columna (0 = macizo, 3 = túnel o puerta, 4 = sala o cámara).
     */
    private int altoEn(Laberinto l, int x, int z) {
        int lx = x - x0, lz = z - z0;
        if (lx < 0 || lz < 0 || lx > 6 * ancho || lz > 6 * ancho) return 0;
        boolean paredX = lx % 6 == 0, paredZ = lz % 6 == 0;
        if (paredX && paredZ) return nudoAbierto(l, lx / 6, lz / 6) ? 4 : 0;
        if (paredX) return abertura(l, lx / 6 - 1, lz / 6, lx / 6, lz / 6, Laberinto.E, lz % 6);
        if (paredZ) return abertura(l, lx / 6, lz / 6 - 1, lx / 6, lz / 6, Laberinto.S, lx % 6);
        int c = l.celda(lx / 6, lz / 6);
        if (l.abierta(c)) return 4;
        // un túnel de 3 de ancho y 3 de alto: el centro de la celda y un brazo hacia cada puerta
        int ox = lx % 6 - 1, oz = lz % 6 - 1, p = l.puertas[c];
        boolean enX = ox >= 1 && ox <= 3, enZ = oz >= 1 && oz <= 3;
        if (enX && enZ) return 3;
        if (enX && ((oz == 0 && (p & Laberinto.N) != 0) || (oz == 4 && (p & Laberinto.S) != 0))) return 3;
        if (enZ && ((ox == 0 && (p & Laberinto.O) != 0) || (ox == 4 && (p & Laberinto.E) != 0))) return 3;
        return 0;
    }

    /** El pilar de una esquina desaparece solo si está en medio de una sala. */
    private boolean nudoAbierto(Laberinto l, int nx, int nz) {
        if (nx <= 0 || nz <= 0 || nx >= ancho || nz >= ancho) return false;
        int s = l.sala[l.celda(nx - 1, nz - 1)];
        return s >= 0 && s == l.sala[l.celda(nx, nz - 1)] && s == l.sala[l.celda(nx - 1, nz)] && s == l.sala[l.celda(nx, nz)];
    }

    /** El aire de un trozo de pared entre la celda a y la b (la b está al E o al S de la a). */
    private int abertura(Laberinto l, int ax, int az, int bx, int bz, int dir, int desplazamiento) {
        if (ax < 0 || az < 0 || bx >= ancho || bz >= ancho) return 0;   // el borde del laberinto
        int a = l.celda(ax, az), b = l.celda(bx, bz);
        if ((l.puertas[a] & dir) == 0) return 0;
        if (l.sala[a] >= 0 && l.sala[a] == l.sala[b]) return 4;           // dentro de una sala no hay pared
        return desplazamiento >= 2 && desplazamiento <= 4 ? 3 : 0;          // puerta de 3 x 3
    }

    /** En una sala de 11x11 (esquina ix, iz): ¿hay una puerta justo al lado de este borde? (para no taparla) */
    private boolean juntoPuerta(Laberinto l, int ix, int iz, int x, int z) {
        if (x == ix && altoEn(l, x - 1, z) > 0) return true;
        if (x == ix + 10 && altoEn(l, x + 1, z) > 0) return true;
        if (z == iz && altoEn(l, x, z - 1) > 0) return true;
        return z == iz + 10 && altoEn(l, x, z + 1) > 0;
    }

    // ---------------------------------------------------------------------------------------------------------------
    // celdas sueltas

    private void tunel(WorldGenLevel nivel, BoundingBox trozo, Laberinto l, int c, int ix, int iz, RandomSource r) {
        int cx = ix + 2, cz = iz + 2;
        boolean callejon = l.aberturas(c) == 1;
        boolean ocupada = false;

        if (callejon && r.nextFloat() < 0.3F) {
            // un cofre al fondo del callejón, mirando a la puerta
            Direction puerta = direccion(l.puertas[c]);
            cofre(nivel, trozo, r, cx - puerta.getStepX(), y + 1, cz - puerta.getStepZ(), puerta, estilo.botinMazmorra(dificultad));
            ocupada = true;
        } else if (r.nextFloat() < (callejon ? 0.3F : 0.05F + 0.03F * dificultad)) {
            jaula(nivel, trozo, r, cx, y + 1, cz, monstruo(r), dificultad);
            ocupada = true;
        }
        if (!ocupada && r.nextFloat() < 0.22F + 0.05F * dificultad) {
            trampa(nivel, trozo, cx, cz, r);
            ocupada = true;
        }
        if (r.nextFloat() < 0.35F) luzColgada(nivel, trozo, cx, y + 3, cz);
        int[][] esquinas = {{ix + 1, iz + 1}, {ix + 3, iz + 1}, {ix + 1, iz + 3}, {ix + 3, iz + 3}};
        for (int[] e : esquinas) {
            if (r.nextFloat() < 0.15F) poner(nivel, trozo, e[0], y + 3, e[1], Blocks.COBWEB.defaultBlockState());
        }
        if (!ocupada && r.nextFloat() < 0.15F + 0.05F * dificultad) {
            bichos(nivel, trozo, r, cx, y + 1, cz, 1 + r.nextInt(2), dificultad);
        }
    }

    /** Una cámara de 5x5: almacén, osario o taller, a veces con su jaula. */
    private void camara(WorldGenLevel nivel, BoundingBox trozo, int ix, int iz, RandomSource r) {
        int[][] esquinas = {{ix, iz}, {ix + 4, iz}, {ix, iz + 4}, {ix + 4, iz + 4}};
        switch (r.nextInt(3)) {
            case 0 -> {   // almacén
                boolean lleno = false;
                for (int[] e : esquinas) {
                    if (!lleno && r.nextFloat() < 0.4F) {
                        barril(nivel, trozo, r, e[0], y + 1, e[1], true);
                        lleno = true;
                    } else if (r.nextBoolean()) {
                        barril(nivel, trozo, r, e[0], y + 1, e[1], false);
                        if (r.nextBoolean()) barril(nivel, trozo, r, e[0], y + 2, e[1], false);
                    } else {
                        poner(nivel, trozo, e[0], y + 1, e[1], Blocks.HAY_BLOCK.defaultBlockState());
                    }
                }
            }
            case 1 -> {   // osario
                for (int[] e : esquinas) {
                    poner(nivel, trozo, e[0], y + 1, e[1], hueso(r));
                    if (r.nextBoolean()) poner(nivel, trozo, e[0], y + 2, e[1], Blocks.SKELETON_SKULL.defaultBlockState()
                            .setValue(SkullBlock.ROTATION, r.nextInt(16)));
                }
                for (int i = 0; i < 4; i++) {
                    poner(nivel, trozo, ix + r.nextInt(5), y + 4, iz + r.nextInt(5), Blocks.COBWEB.defaultBlockState());
                }
            }
            default -> {  // taller abandonado
                poner(nivel, trozo, esquinas[0][0], y + 1, esquinas[0][1], Blocks.DAMAGED_ANVIL.defaultBlockState());
                poner(nivel, trozo, esquinas[1][0], y + 1, esquinas[1][1], Blocks.CAULDRON.defaultBlockState());
                poner(nivel, trozo, esquinas[2][0], y + 1, esquinas[2][1], Blocks.GRINDSTONE.defaultBlockState());
                poner(nivel, trozo, esquinas[3][0], y + 1, esquinas[3][1], Blocks.CAMPFIRE.defaultBlockState()
                        .setValue(net.minecraft.world.level.block.CampfireBlock.LIT, false));
            }
        }
        luzColgada(nivel, trozo, ix + 2, y + 4, iz + 2);
        if (r.nextFloat() < 0.3F) jaula(nivel, trozo, r, ix + 2, y + 1, iz + 2, monstruo(r), dificultad);
        else if (r.nextFloat() < 0.4F) bichos(nivel, trozo, r, ix + 2, y + 1, iz + 2, 1 + r.nextInt(2), dificultad);
    }

    private void barril(WorldGenLevel nivel, BoundingBox trozo, RandomSource r, int x, int y, int z, boolean conBotin) {
        BlockPos p = new BlockPos(x, y, z);
        if (!dentro(trozo, p)) return;
        nivel.setBlock(p, Blocks.BARREL.defaultBlockState()
                .setValue(net.minecraft.world.level.block.BarrelBlock.FACING, Direction.UP), 2);
        if (conBotin) {
            net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity.setLootTable(nivel, r, p,
                    new net.minecraft.resources.ResourceLocation(estilo.botinMazmorra(dificultad)));
        }
    }

    private static BlockState hueso(RandomSource r) {
        return Blocks.BONE_BLOCK.defaultBlockState().setValue(net.minecraft.world.level.block.RotatedPillarBlock.AXIS,
                Direction.Axis.values()[r.nextInt(3)]);
    }

    private static Direction direccion(int puertas) {
        if ((puertas & Laberinto.N) != 0) return Direction.NORTH;
        if ((puertas & Laberinto.E) != 0) return Direction.EAST;
        if ((puertas & Laberinto.S) != 0) return Direction.SOUTH;
        return Direction.WEST;
    }

    private EntityType<?> monstruo(RandomSource r) {
        return estilo.monstruo(r, dificultad);
    }

    private BlockState adorno(RandomSource r) {
        return switch (r.nextInt(4)) {
            case 0 -> Blocks.SKELETON_SKULL.defaultBlockState().setValue(SkullBlock.ROTATION, r.nextInt(16));
            case 1 -> Blocks.DECORATED_POT.defaultBlockState();
            case 2 -> Blocks.CANDLE.defaultBlockState().setValue(CandleBlock.CANDLES, 1 + r.nextInt(4));
            default -> estilo == Estilo.REY ? Blocks.DEAD_BUSH.defaultBlockState() : Blocks.COBWEB.defaultBlockState();
        };
    }
    // ---------------------------------------------------------------------------------------------------------------
    // trampas

    private void trampa(WorldGenLevel nivel, BoundingBox trozo, int cx, int cz, RandomSource r) {
        if (r.nextBoolean()) {
            // una placa con un dispensador escondido debajo, disparando hacia arriba
            dispensador(nivel, trozo, cx, y, cz, Direction.UP, carga());
            poner(nivel, trozo, cx, y + 1, cz, placa());
            return;
        }
        switch (estilo) {
            case PEZ -> {      // un hoyo de nieve polvo: te hundes y te congelas
                for (int dx = -1; dx <= 1; dx++) {
                    for (int dz = -1; dz <= 1; dz++) {
                        poner(nivel, trozo, cx + dx, y, cz + dz, Blocks.POWDER_SNOW.defaultBlockState());
                        poner(nivel, trozo, cx + dx, y - 1, cz + dz, estilo.pared(cx + dx, y - 1, cz + dz));
                    }
                }
            }
            case ZOR -> {      // un foso de lava con un borde para pasar
                for (int dx = -1; dx <= 1; dx++) {
                    for (int dz = -1; dz <= 1; dz++) {
                        poner(nivel, trozo, cx + dx, y, cz + dz, Blocks.LAVA.defaultBlockState());
                        poner(nivel, trozo, cx + dx, y - 1, cz + dz, Blocks.BLACKSTONE.defaultBlockState());
                    }
                }
            }
            case REY -> {      // la placa de las tumbas del desierto: dinamita bajo el suelo
                poner(nivel, trozo, cx, y, cz, Blocks.SMOOTH_SANDSTONE.defaultBlockState());
                poner(nivel, trozo, cx, y + 1, cz, placa());
                for (int dx = -1; dx <= 1; dx++) poner(nivel, trozo, cx + dx, y - 1, cz, Blocks.TNT.defaultBlockState());
            }
            case TALASA -> {   // un pozo inundado que te arrastra hacia el fondo por el centro
                for (int dx = -1; dx <= 1; dx++) {
                    for (int dz = -1; dz <= 1; dz++) {
                        boolean centro = dx == 0 && dz == 0;
                        BlockState agua = centro
                                ? Blocks.BUBBLE_COLUMN.defaultBlockState().setValue(BubbleColumnBlock.DRAG_DOWN, true)
                                : Blocks.WATER.defaultBlockState();
                        poner(nivel, trozo, cx + dx, y, cz + dz, agua);
                        poner(nivel, trozo, cx + dx, y - 1, cz + dz, agua);
                        poner(nivel, trozo, cx + dx, y - 2, cz + dz,
                                centro ? Blocks.MAGMA_BLOCK.defaultBlockState() : estilo.pared(cx + dx, y - 2, cz + dz));
                    }
                }
            }
        }
    }

    private BlockState placa() {
        return switch (estilo) {
            case ZOR -> Blocks.POLISHED_BLACKSTONE_PRESSURE_PLATE.defaultBlockState();
            default -> Blocks.STONE_PRESSURE_PLATE.defaultBlockState();
        };
    }

    private ItemStack carga() {
        return switch (estilo) {
            case ZOR -> new ItemStack(Items.FIRE_CHARGE, 8);
            case PEZ -> {
                ItemStack lenta = PotionUtils.setPotion(new ItemStack(Items.TIPPED_ARROW, 8), Potions.SLOWNESS);
                yield lenta;
            }
            case TALASA -> PotionUtils.setPotion(new ItemStack(Items.TIPPED_ARROW, 8), Potions.POISON);
            default -> new ItemStack(Items.ARROW, 16);
        };
    }

    // ---------------------------------------------------------------------------------------------------------------
    // salas de 2x2 celdas (11 x 11 por dentro; el centro es ix + 5, iz + 5)

    private void telaranas(WorldGenLevel nivel, BoundingBox trozo, int ix, int iz, RandomSource r, int cuantas) {
        for (int i = 0; i < cuantas; i++) {
            poner(nivel, trozo, ix + r.nextInt(11), y + 3 + r.nextInt(2), iz + r.nextInt(11), Blocks.COBWEB.defaultBlockState());
        }
    }

    private void salaJaula(WorldGenLevel nivel, BoundingBox trozo, int ix, int iz, RandomSource r) {
        int cx = ix + 5, cz = iz + 5;
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) poner(nivel, trozo, cx + dx, y, cz + dz, estilo.acento.defaultBlockState());
        }
        cofre(nivel, trozo, r, ix, y + 1, iz, Direction.SOUTH, estilo.botinMazmorra(dificultad));
        if (r.nextBoolean()) cofre(nivel, trozo, r, ix + 10, y + 1, iz + 10, Direction.NORTH, estilo.botinMazmorra(dificultad));
        luzColgada(nivel, trozo, ix + 2, y + 4, iz + 2);
        luzColgada(nivel, trozo, ix + 8, y + 4, iz + 8);
        telaranas(nivel, trozo, ix, iz, r, 6);
        for (int i = 0; i < 3; i++) poner(nivel, trozo, ix + r.nextInt(11), y + 1, iz + r.nextInt(11), adorno(r));
        jaula(nivel, trozo, r, cx, y + 1, cz, monstruo(r), dificultad);
        if (dificultad >= 3) jaula(nivel, trozo, r, ix + 8, y + 1, iz + 2, monstruo(r), dificultad);
        bichos(nivel, trozo, r, cx + 3, y + 1, cz, 1 + dificultad / 2, dificultad);
    }

    private void biblioteca(WorldGenLevel nivel, BoundingBox trozo, Laberinto l, int ix, int iz, RandomSource r) {
        // estanterías por las paredes (sin tapar las puertas) y dos filas en medio
        for (int a = 0; a <= 10; a++) {
            int[][] borde = {{ix + a, iz}, {ix + a, iz + 10}, {ix, iz + a}, {ix + 10, iz + a}};
            for (int[] b : borde) {
                if (juntoPuerta(l, ix, iz, b[0], b[1]) || r.nextFloat() < 0.15F) continue;
                for (int h = 1; h <= 3; h++) poner(nivel, trozo, b[0], y + h, b[1], Blocks.BOOKSHELF.defaultBlockState());
            }
        }
        for (int dz = 2; dz <= 8; dz++) {
            if (dz == 5) continue;
            for (int h = 1; h <= 2; h++) {
                poner(nivel, trozo, ix + 2, y + h, iz + dz, Blocks.BOOKSHELF.defaultBlockState());
                poner(nivel, trozo, ix + 8, y + h, iz + dz, Blocks.BOOKSHELF.defaultBlockState());
            }
            if (r.nextInt(3) == 0) poner(nivel, trozo, ix + 2, y + 3, iz + dz, Blocks.CANDLE.defaultBlockState()
                    .setValue(CandleBlock.CANDLES, 1 + r.nextInt(3)).setValue(CandleBlock.LIT, true));
        }
        poner(nivel, trozo, ix + 5, y + 1, iz + 5, Blocks.LECTERN.defaultBlockState());
        cofre(nivel, trozo, r, ix + 5, y + 1, iz + 8, Direction.NORTH, estilo.botinMazmorra(dificultad));
        luzColgada(nivel, trozo, ix + 5, y + 4, iz + 2);
        luzColgada(nivel, trozo, ix + 5, y + 4, iz + 8);
        telaranas(nivel, trozo, ix, iz, r, 8);
        bichos(nivel, trozo, r, ix + 5, y + 1, iz + 3, 1 + r.nextInt(2), dificultad);
    }

    private void almacen(WorldGenLevel nivel, BoundingBox trozo, Laberinto l, int ix, int iz, RandomSource r) {
        int conBotin = 2;
        for (int a = 0; a <= 10; a++) {
            int[][] borde = {{ix + a, iz}, {ix + a, iz + 10}, {ix, iz + a}, {ix + 10, iz + a}};
            for (int[] b : borde) {
                if (juntoPuerta(l, ix, iz, b[0], b[1]) || r.nextFloat() < 0.45F) continue;
                int que = r.nextInt(6);
                if (que < 3) {
                    boolean lleno = conBotin > 0 && r.nextFloat() < 0.1F;
                    if (lleno) conBotin--;
                    barril(nivel, trozo, r, b[0], y + 1, b[1], lleno);
                    if (r.nextBoolean()) barril(nivel, trozo, r, b[0], y + 2, b[1], false);
                } else if (que == 3) {
                    poner(nivel, trozo, b[0], y + 1, b[1], Blocks.HAY_BLOCK.defaultBlockState());
                } else if (que == 4) {
                    poner(nivel, trozo, b[0], y + 1, b[1], Blocks.DECORATED_POT.defaultBlockState());
                } else {
                    poner(nivel, trozo, b[0], y + 1, b[1], Blocks.COMPOSTER.defaultBlockState());
                }
            }
        }
        // un montón de cajas en medio
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                if (r.nextFloat() < 0.7F) barril(nivel, trozo, r, ix + 5 + dx, y + 1, iz + 5 + dz, conBotin-- > 0 && r.nextBoolean());
            }
        }
        luzColgada(nivel, trozo, ix + 2, y + 4, iz + 8);
        luzColgada(nivel, trozo, ix + 8, y + 4, iz + 2);
        telaranas(nivel, trozo, ix, iz, r, 5);
        bichos(nivel, trozo, r, ix + 3, y + 1, iz + 3, 1 + r.nextInt(2), dificultad);
    }

    private void osario(WorldGenLevel nivel, BoundingBox trozo, int ix, int iz, RandomSource r) {
        for (int i = 0; i < 18; i++) {
            int x = ix + r.nextInt(11), z = iz + r.nextInt(11);
            if (Math.abs(x - ix - 5) <= 1 && Math.abs(z - iz - 5) <= 1) continue;
            poner(nivel, trozo, x, y + 1, z, hueso(r));
            if (r.nextInt(3) == 0) poner(nivel, trozo, x, y + 2, z, r.nextBoolean() ? hueso(r)
                    : Blocks.SKELETON_SKULL.defaultBlockState().setValue(SkullBlock.ROTATION, r.nextInt(16)));
        }
        for (int i = 0; i < 6; i++) {
            poner(nivel, trozo, ix + r.nextInt(11), y + 1, iz + r.nextInt(11), Blocks.CANDLE.defaultBlockState()
                    .setValue(CandleBlock.CANDLES, 1 + r.nextInt(4)).setValue(CandleBlock.LIT, r.nextBoolean()));
        }
        jaula(nivel, trozo, r, ix + 5, y + 1, iz + 5, r.nextBoolean() ? EntityType.SKELETON : monstruo(r), dificultad);
        luzColgada(nivel, trozo, ix + 5, y + 4, iz + 1);
        telaranas(nivel, trozo, ix, iz, r, 14);
        bichos(nivel, trozo, r, ix + 5, y + 1, iz + 8, 1 + dificultad / 2, dificultad);
    }

    /** Una sala de columnas llena de monstruos esperando, con un cofre en medio. */
    private void arena(WorldGenLevel nivel, BoundingBox trozo, int ix, int iz, RandomSource r) {
        int[][] columnas = {{ix + 2, iz + 2}, {ix + 8, iz + 2}, {ix + 2, iz + 8}, {ix + 8, iz + 8}};
        for (int[] c : columnas) {
            for (int h = 1; h <= 4; h++) {
                poner(nivel, trozo, c[0], y + h, c[1], h == 2 ? luzSolida() : estilo.pilar.defaultBlockState());
            }
        }
        for (int dx = -2; dx <= 2; dx++) {
            for (int dz = -2; dz <= 2; dz++) {
                if (Math.abs(dx) == 2 || Math.abs(dz) == 2) poner(nivel, trozo, ix + 5 + dx, y, iz + 5 + dz, estilo.acento.defaultBlockState());
            }
        }
        cofre(nivel, trozo, r, ix + 5, y + 1, iz + 5, Direction.Plane.HORIZONTAL.getRandomDirection(r), estilo.botinMazmorra(dificultad));
        telaranas(nivel, trozo, ix, iz, r, 4);
        bichos(nivel, trozo, r, ix + 3, y + 1, iz + 5, 2 + dificultad / 2, dificultad);
        bichos(nivel, trozo, r, ix + 7, y + 1, iz + 5, 1 + dificultad / 2, dificultad);
    }

    /** Dos jaulas de barrotes con un monstruo dentro de cada una. */
    private void prision(WorldGenLevel nivel, BoundingBox trozo, int ix, int iz, RandomSource r) {
        for (int jaulaX : new int[]{ix + 3, ix + 7}) {
            int cz = iz + 5;
            for (int dx = -1; dx <= 1; dx++) {
                for (int dz = -1; dz <= 1; dz++) {
                    boolean centro = dx == 0 && dz == 0;
                    for (int h = 1; h <= 3; h++) {
                        if (!centro) poner(nivel, trozo, jaulaX + dx, y + h, cz + dz, Blocks.IRON_BARS.defaultBlockState());
                    }
                    poner(nivel, trozo, jaulaX + dx, y + 4, cz + dz, estilo.losa.defaultBlockState());
                }
            }
            poner(nivel, trozo, jaulaX, y, cz, Blocks.SOUL_SAND.defaultBlockState());
        }
        cofre(nivel, trozo, r, ix + 5, y + 1, iz, Direction.SOUTH, estilo.botinMazmorra(dificultad));
        for (int i = 0; i < 3; i++) poner(nivel, trozo, ix + r.nextInt(11), y + 1, iz + 1 + r.nextInt(2), adorno(r));
        luzColgada(nivel, trozo, ix + 5, y + 4, iz + 2);
        luzColgada(nivel, trozo, ix + 5, y + 4, iz + 8);
        telaranas(nivel, trozo, ix, iz, r, 6);
        bichos(nivel, trozo, r, ix + 3, y + 1, iz + 5, 1, dificultad);
        bichos(nivel, trozo, r, ix + 7, y + 1, iz + 5, 1, dificultad);
        bichos(nivel, trozo, r, ix + 5, y + 1, iz + 9, 1 + dificultad / 2, dificultad);
    }

    /** La sala del fondo: el altar del jefe, el tesoro y las jaulas que lo guardan. */
    private void salaSello(WorldGenLevel nivel, BoundingBox trozo, int ix, int iz, RandomSource r) {
        int cx = ix + 5, cz = iz + 5;
        for (int dx = -2; dx <= 2; dx++) {
            for (int dz = -2; dz <= 2; dz++) {
                boolean borde = Math.abs(dx) == 2 || Math.abs(dz) == 2;
                poner(nivel, trozo, cx + dx, y, cz + dz, borde ? estilo.acento.defaultBlockState() : estilo.pilar.defaultBlockState());
            }
        }
        // el altar
        poner(nivel, trozo, cx, y + 1, cz, estilo.pilar.defaultBlockState());
        poner(nivel, trozo, cx, y + 2, cz, estilo.luz.defaultBlockState());
        for (Direction d : Direction.Plane.HORIZONTAL) {
            poner(nivel, trozo, cx + d.getStepX(), y + 1, cz + d.getStepZ(),
                    estilo.escalera.defaultBlockState().setValue(net.minecraft.world.level.block.StairBlock.FACING, d.getOpposite()));
        }
        // el tesoro, a los lados del altar (lo bueno que sea depende de lo hondo que esté)
        cofre(nivel, trozo, r, cx - 3, y + 1, cz, Direction.EAST, estilo.botinTesoro(dificultad));
        cofre(nivel, trozo, r, cx + 3, y + 1, cz, Direction.WEST, estilo.botinMazmorra(dificultad));
        // la decoración del jefe
        int[][] esquinas = {{ix + 1, iz + 9}, {ix + 9, iz + 1}, {ix + 3, iz + 3}, {ix + 7, iz + 7}, {ix + 3, iz + 7}, {ix + 7, iz + 3}};
        for (int[] e : esquinas) {
            BlockState cosa = switch (estilo) {
                case PEZ -> Blocks.LIGHT_BLUE_STAINED_GLASS.defaultBlockState();
                case ZOR -> Blocks.CAMPFIRE.defaultBlockState();
                case REY -> Blocks.GOLD_BLOCK.defaultBlockState();
                case TALASA -> Blocks.PRISMARINE_BRICKS.defaultBlockState();
            };
            poner(nivel, trozo, e[0], y + 1, e[1], cosa);
        }
        luzColgada(nivel, trozo, ix + 2, y + 4, iz + 5);
        luzColgada(nivel, trozo, ix + 8, y + 4, iz + 5);
        luzColgada(nivel, trozo, ix + 5, y + 4, iz + 2);
        luzColgada(nivel, trozo, ix + 5, y + 4, iz + 8);
        // los guardianes
        jaula(nivel, trozo, r, ix + 1, y + 1, iz + 1, monstruo(r), dificultad + 1);
        jaula(nivel, trozo, r, ix + 9, y + 1, iz + 9, monstruo(r), dificultad + 1);
        bichos(nivel, trozo, r, cx, y + 1, cz + 3, 2 + dificultad, dificultad + 1);
    }
}
