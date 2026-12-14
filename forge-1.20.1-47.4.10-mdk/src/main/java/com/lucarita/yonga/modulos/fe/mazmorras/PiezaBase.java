package com.lucarita.yonga.modulos.fe.mazmorras;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.WallBlock;
import net.minecraft.world.level.block.entity.DispenserBlockEntity;
import net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity;
import net.minecraft.world.level.block.entity.SpawnerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceType;
import net.minecraft.world.level.material.FluidState;

/**
 * Lo común a las piezas de las ruinas y mazmorras: todas trabajan con coordenadas del mundo (sin giros) y solo
 * escriben dentro del trozo que se está generando en ese momento.
 */
abstract class PiezaBase extends StructurePiece {

    protected final Estilo estilo;

    protected PiezaBase(StructurePieceType tipo, Estilo estilo, BoundingBox caja) {
        super(tipo, 0, caja);
        this.estilo = estilo;
    }

    protected PiezaBase(StructurePieceType tipo, CompoundTag tag) {
        super(tipo, tag);
        this.estilo = Estilo.porId(tag.getString("Estilo"));
    }

    protected void guardarEstilo(CompoundTag tag) {
        tag.putString("Estilo", estilo.id);
    }

    protected boolean dentro(BoundingBox trozo, BlockPos p) {
        return trozo.isInside(p) && boundingBox.isInside(p);
    }

    protected void poner(WorldGenLevel nivel, BoundingBox trozo, int x, int y, int z, BlockState estado) {
        BlockPos p = new BlockPos(x, y, z);
        if (!dentro(trozo, p)) return;
        nivel.setBlock(p, estado, 2);
        FluidState fluido = estado.getFluidState();
        if (!fluido.isEmpty()) nivel.scheduleTick(p, fluido.getType(), 0);
        // los bloques que se unen a sus vecinos (muros, vallas, barrotes, escaleras) se ajustan al terminar el trozo
        net.minecraft.world.level.block.Block b = estado.getBlock();
        if (b instanceof WallBlock || b instanceof net.minecraft.world.level.block.FenceBlock
                || b instanceof net.minecraft.world.level.block.IronBarsBlock || b instanceof net.minecraft.world.level.block.StairBlock) {
            nivel.getChunk(p).markPosForPostprocessing(p);
        }
    }

    protected void aire(WorldGenLevel nivel, BoundingBox trozo, int x, int y, int z) {
        poner(nivel, trozo, x, y, z, Blocks.AIR.defaultBlockState());
    }

    protected BlockState leer(WorldGenLevel nivel, BoundingBox trozo, int x, int y, int z) {
        BlockPos p = new BlockPos(x, y, z);
        return dentro(trozo, p) ? nivel.getBlockState(p) : Blocks.STONE.defaultBlockState();
    }

    protected void cofre(WorldGenLevel nivel, BoundingBox trozo, RandomSource azar, int x, int y, int z,
                         Direction mira, String botin) {
        BlockPos p = new BlockPos(x, y, z);
        if (!dentro(trozo, p)) return;
        nivel.setBlock(p, Blocks.CHEST.defaultBlockState().setValue(ChestBlock.FACING, mira), 2);
        RandomizableContainerBlockEntity.setLootTable(nivel, azar, p, new ResourceLocation(botin));
    }

    /** Un generador de monstruos; cuanto más hondo (dificultad 1..4), más saca y más deprisa. */
    protected void jaula(WorldGenLevel nivel, BoundingBox trozo, RandomSource azar, int x, int y, int z, EntityType<?> tipo,
                         int dificultad) {
        BlockPos p = new BlockPos(x, y, z);
        if (!dentro(trozo, p)) return;
        nivel.setBlock(p, Blocks.SPAWNER.defaultBlockState(), 2);
        if (nivel.getBlockEntity(p) instanceof SpawnerBlockEntity jaula) {
            jaula.setEntityId(tipo, azar);
            CompoundTag datos = jaula.getSpawner().save(new CompoundTag());
            datos.putShort("SpawnCount", (short) (3 + dificultad / 2));
            datos.putShort("MaxNearbyEntities", (short) (6 + dificultad));
            datos.putShort("MinSpawnDelay", (short) (200 - 25 * dificultad));
            datos.putShort("MaxSpawnDelay", (short) (700 - 90 * dificultad));
            datos.putShort("RequiredPlayerRange", (short) 16);
            jaula.getSpawner().load(null, p, datos);
        }
    }

    /** Monstruos ya puestos (no salen de ninguna jaula): se quedan en la mazmorra esperando. */
    protected void bichos(WorldGenLevel nivel, BoundingBox trozo, RandomSource azar, int x, int y, int z, int cuantos,
                          int dificultad) {
        for (int i = 0; i < cuantos; i++) {
            int bx = x + azar.nextInt(3) - 1, bz = z + azar.nextInt(3) - 1;
            EntityType<?> tipo = estilo.monstruo(azar, dificultad);
            BlockPos p = new BlockPos(bx, y, bz);
            if (!dentro(trozo, p) || !nivel.getBlockState(p).isAir()) {
                bx = x;
                bz = z;
                p = new BlockPos(x, y, z);
                if (!dentro(trozo, p) || !nivel.getBlockState(p).isAir()) continue;
            }
            if (!(tipo.create(nivel.getLevel()) instanceof net.minecraft.world.entity.Mob bicho)) continue;
            bicho.moveTo(bx + 0.5, y, bz + 0.5, azar.nextFloat() * 360F, 0F);
            bicho.finalizeSpawn(nivel, nivel.getCurrentDifficultyAt(p), net.minecraft.world.entity.MobSpawnType.STRUCTURE, null, null);
            bicho.setPersistenceRequired();
            nivel.addFreshEntityWithPassengers(bicho);
        }
    }

    protected void dispensador(WorldGenLevel nivel, BoundingBox trozo, int x, int y, int z, Direction mira, ItemStack carga) {
        BlockPos p = new BlockPos(x, y, z);
        if (!dentro(trozo, p)) return;
        nivel.setBlock(p, Blocks.DISPENSER.defaultBlockState()
                .setValue(net.minecraft.world.level.block.DispenserBlock.FACING, mira), 2);
        if (nivel.getBlockEntity(p) instanceof DispenserBlockEntity d) {
            for (int i = 0; i < 3; i++) d.setItem(i, carga.copy());
        }
    }

    /** La luz del estilo colgada del techo (y = el bloque de aire justo bajo el techo). */
    protected void luzColgada(WorldGenLevel nivel, BoundingBox trozo, int x, int y, int z) {
        BlockState luz = estilo.luz.defaultBlockState();
        if (luz.hasProperty(net.minecraft.world.level.block.LanternBlock.HANGING)) {
            luz = luz.setValue(net.minecraft.world.level.block.LanternBlock.HANGING, true);
        } else if (luz.hasProperty(net.minecraft.world.level.block.EndRodBlock.FACING)) {
            luz = luz.setValue(net.minecraft.world.level.block.EndRodBlock.FACING, Direction.DOWN);
        } else {
            y++;   // la linterna marina va metida en el techo
        }
        poner(nivel, trozo, x, y, z, luz);
    }

    /** Un bloque que da luz y es sólido, para meterlo en pilares y muros. */
    protected BlockState luzSolida() {
        return switch (estilo) {
            case PEZ -> Blocks.PEARLESCENT_FROGLIGHT.defaultBlockState();
            case ZOR -> Blocks.SHROOMLIGHT.defaultBlockState();
            case REY -> Blocks.OCHRE_FROGLIGHT.defaultBlockState();
            case TALASA -> Blocks.SEA_LANTERN.defaultBlockState();
        };
    }
}
