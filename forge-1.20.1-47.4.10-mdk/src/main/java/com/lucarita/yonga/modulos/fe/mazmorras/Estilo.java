package com.lucarita.yonga.modulos.fe.mazmorras;

import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/**
 * El estilo de las ruinas y de la mazmorra de cada jefe: de qué están hechas, qué las ilumina, qué monstruos salen
 * de sus jaulas y qué trampas esconden.
 *   PEZ (Pez del viento): blanco de cuarzo y calcita, varas del End; cielo y viento. Montañas.
 *   ZOR (Zor el quemado): piedra negra y basalto, magma, fogatas; fuego. Mesetas y sabanas.
 *   REY (Rey de arenisca): arenisca, terracota y algo de oro; tumbas del desierto. Desiertos.
 *   TALASA (Tálasa): pizarra profunda y prismarina oscura, linternas marinas, charcos; la marea negra. Costas.
 */
public enum Estilo {

    PEZ("pez",
            new Block[]{Blocks.CALCITE, Blocks.SMOOTH_QUARTZ, Blocks.QUARTZ_BRICKS, Blocks.DIORITE},
            new Block[]{Blocks.QUARTZ_BRICKS, Blocks.CALCITE, Blocks.POLISHED_DIORITE, Blocks.CALCITE},
            Blocks.QUARTZ_PILLAR, Blocks.QUARTZ_STAIRS, Blocks.QUARTZ_SLAB, Blocks.DIORITE_WALL,
            Blocks.END_ROD, Blocks.LIGHT_BLUE_STAINED_GLASS,
            new EntityType<?>[]{EntityType.STRAY, EntityType.STRAY, EntityType.SKELETON, EntityType.SPIDER, EntityType.SILVERFISH, EntityType.ZOMBIE},
            new EntityType<?>[]{EntityType.STRAY, EntityType.PHANTOM, EntityType.VEX, EntityType.WITCH, EntityType.CAVE_SPIDER}),
    ZOR("zor",
            new Block[]{Blocks.POLISHED_BLACKSTONE_BRICKS, Blocks.CRACKED_POLISHED_BLACKSTONE_BRICKS, Blocks.BLACKSTONE, Blocks.BASALT},
            new Block[]{Blocks.POLISHED_BLACKSTONE_BRICKS, Blocks.CRACKED_POLISHED_BLACKSTONE_BRICKS, Blocks.NETHER_BRICKS, Blocks.BLACKSTONE},
            Blocks.POLISHED_BASALT, Blocks.POLISHED_BLACKSTONE_BRICK_STAIRS, Blocks.POLISHED_BLACKSTONE_BRICK_SLAB,
            Blocks.POLISHED_BLACKSTONE_BRICK_WALL,
            Blocks.LANTERN, Blocks.MAGMA_BLOCK,
            new EntityType<?>[]{EntityType.MAGMA_CUBE, EntityType.ZOMBIE, EntityType.SKELETON, EntityType.CAVE_SPIDER, EntityType.BLAZE, EntityType.SPIDER},
            new EntityType<?>[]{EntityType.BLAZE, EntityType.WITHER_SKELETON, EntityType.WITHER_SKELETON, EntityType.MAGMA_CUBE, EntityType.PIGLIN_BRUTE}),
    REY("rey",
            new Block[]{Blocks.SMOOTH_SANDSTONE, Blocks.CUT_SANDSTONE, Blocks.SANDSTONE, Blocks.SMOOTH_SANDSTONE},
            new Block[]{Blocks.CUT_SANDSTONE, Blocks.SANDSTONE, Blocks.SMOOTH_SANDSTONE, Blocks.SANDSTONE},
            Blocks.CHISELED_SANDSTONE, Blocks.SANDSTONE_STAIRS, Blocks.SANDSTONE_SLAB, Blocks.SANDSTONE_WALL,
            Blocks.LANTERN, Blocks.ORANGE_TERRACOTTA,
            new EntityType<?>[]{EntityType.HUSK, EntityType.HUSK, EntityType.SKELETON, EntityType.CAVE_SPIDER, EntityType.SILVERFISH, EntityType.SPIDER},
            new EntityType<?>[]{EntityType.HUSK, EntityType.WITCH, EntityType.VINDICATOR, EntityType.CAVE_SPIDER, EntityType.SKELETON}),
    TALASA("talasa",
            new Block[]{Blocks.DEEPSLATE_TILES, Blocks.CRACKED_DEEPSLATE_TILES, Blocks.DARK_PRISMARINE, Blocks.POLISHED_DEEPSLATE},
            new Block[]{Blocks.DEEPSLATE_BRICKS, Blocks.CRACKED_DEEPSLATE_BRICKS, Blocks.DARK_PRISMARINE, Blocks.DEEPSLATE_BRICKS},
            Blocks.POLISHED_DEEPSLATE, Blocks.DARK_PRISMARINE_STAIRS, Blocks.DARK_PRISMARINE_SLAB, Blocks.DEEPSLATE_BRICK_WALL,
            Blocks.SEA_LANTERN, Blocks.PRISMARINE_BRICKS,
            new EntityType<?>[]{EntityType.DROWNED, EntityType.DROWNED, EntityType.ZOMBIE, EntityType.SKELETON, EntityType.SLIME, EntityType.CAVE_SPIDER},
            new EntityType<?>[]{EntityType.DROWNED, EntityType.WITCH, EntityType.SLIME, EntityType.SPIDER, EntityType.PILLAGER});

    public final String id;
    final Block[] suelo, pared;
    final Block pilar, escalera, losa, muro, luz, acento;
    final EntityType<?>[] monstruos, profundos;

    Estilo(String id, Block[] suelo, Block[] pared, Block pilar, Block escalera, Block losa, Block muro, Block luz,
           Block acento, EntityType<?>[] monstruos, EntityType<?>[] profundos) {
        this.id = id;
        this.suelo = suelo;
        this.pared = pared;
        this.pilar = pilar;
        this.escalera = escalera;
        this.losa = losa;
        this.muro = muro;
        this.luz = luz;
        this.acento = acento;
        this.monstruos = monstruos;
        this.profundos = profundos;
    }

    public static Estilo porId(String id) {
        for (Estilo e : values()) if (e.id.equals(id)) return e;
        return PEZ;
    }

    /** Un bloque de la lista según la posición (siempre el mismo en el mismo sitio), con el primero más frecuente. */
    static BlockState elegir(Block[] lista, int x, int y, int z) {
        long h = (x * 3129871L) ^ (z * 116129781L) ^ (y * 42317861L);
        h = h * h * 42317861L + h * 11L;
        int r = (int) ((h >>> 16) & 15);
        int i = r < 8 ? 0 : r < 12 ? 1 : r < 14 ? 2 : 3;
        return lista[Math.min(i, lista.length - 1)].defaultBlockState();
    }

    BlockState suelo(int x, int y, int z) {
        return elegir(suelo, x, y, z);
    }

    BlockState pared(int x, int y, int z) {
        return elegir(pared, x, y, z);
    }

    /** Un monstruo para este nivel (1 arriba ... 4 al fondo): cuanto más abajo, más de los peligrosos. */
    EntityType<?> monstruo(net.minecraft.util.RandomSource r, int nivel) {
        if (r.nextFloat() < 0.12F * nivel) return profundos[r.nextInt(profundos.length)];
        return monstruos[r.nextInt(monstruos.length)];
    }

    /** El nivel del botín según el piso (0 = el primero): 1 en los dos primeros, 2 hasta el 4.º, 3 hasta el 7.º, 4 más abajo. */
    static int nivel(int piso) {
        return piso <= 1 ? 1 : piso <= 3 ? 2 : piso <= 6 ? 3 : 4;
    }

    // las tablas de botín: cofre enterrado de las ruinas, cofres de la mazmorra (por nivel) y el tesoro del fondo
    String botinRuinas() {
        return "yonga:chests/ruinas_" + id;
    }

    String botinMazmorra(int nivel) {
        return "yonga:chests/mazmorra_" + id + "_" + nivel;
    }

    String botinTesoro(int nivel) {
        return "yonga:chests/tesoro_" + id + "_" + nivel;
    }
}
