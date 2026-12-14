package com.lucarita.yonga.modulos.fe;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.stats.Stats;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.FurnaceMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.AbstractFurnaceBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.AbstractFurnaceBlockEntity;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.MapColor;
import org.jetbrains.annotations.Nullable;

/**
 * HORNO DE BRASAS (alto horno + corazón de brasas de Zor). Funde todo lo que funde un horno normal, pero NO NECESITA
 * COMBUSTIBLE (el corazón arde siempre) y va el DOBLE DE RÁPIDO. La casilla del combustible no se usa.
 */
public class HornoBrasas extends AbstractFurnaceBlock {

    public HornoBrasas() {
        super(BlockBehaviour.Properties.of().mapColor(MapColor.NETHER).requiresCorrectToolForDrops().strength(3.5f)
                .sound(SoundType.NETHER_BRICKS).lightLevel(estado -> estado.getValue(LIT) ? 13 : 0));
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos posicion, BlockState estado) {
        return new Entidad(posicion, estado);
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level nivel, BlockState estado, BlockEntityType<T> tipo) {
        return nivel.isClientSide ? null : createTickerHelper(tipo, ModuloFe.HORNO_BRASAS_ENTIDAD.get(), Entidad::tick);
    }

    @Override
    protected void openContainer(Level nivel, BlockPos posicion, Player jugador) {
        if (nivel.getBlockEntity(posicion) instanceof Entidad horno) {
            jugador.openMenu(horno);
            jugador.awardStat(Stats.INTERACT_WITH_FURNACE);
        }
    }

    @Override
    public void animateTick(BlockState estado, Level nivel, BlockPos posicion, RandomSource azar) {
        if (!estado.getValue(LIT)) return;
        double x = posicion.getX() + 0.5, y = posicion.getY(), z = posicion.getZ() + 0.5;
        if (azar.nextDouble() < 0.1) {
            nivel.playLocalSound(x, y, z, SoundEvents.BLASTFURNACE_FIRE_CRACKLE, SoundSource.BLOCKS, 1.0f, 0.8f, false);
        }
        var cara = estado.getValue(FACING);
        double lado = azar.nextDouble() * 0.6 - 0.3;
        double dx = cara.getAxis() == net.minecraft.core.Direction.Axis.X ? cara.getStepX() * 0.52 : lado;
        double dz = cara.getAxis() == net.minecraft.core.Direction.Axis.Z ? cara.getStepZ() * 0.52 : lado;
        nivel.addParticle(ParticleTypes.FLAME, x + dx, y + azar.nextDouble() * 9.0 / 16.0, z + dz, 0, 0, 0);
        if (azar.nextInt(4) == 0) {
            nivel.addParticle(ParticleTypes.LAVA, x, y + 1.0, z, 0, 0, 0);
        }
    }

    public static class Entidad extends AbstractFurnaceBlockEntity {

        public Entidad(BlockPos posicion, BlockState estado) {
            super(ModuloFe.HORNO_BRASAS_ENTIDAD.get(), posicion, estado, RecipeType.SMELTING);
        }

        @Override
        protected Component getDefaultName() {
            return Component.translatable("container.yonga.horno_brasas");
        }

        @Override
        protected AbstractContainerMenu createMenu(int id, Inventory inventario) {
            return new FurnaceMenu(id, inventario, this, this.dataAccess);
        }

        /** Nunca quema combustible: lo que pongas ahí se queda ahí. */
        @Override
        protected int getBurnDuration(ItemStack combustible) {
            return 0;
        }

        public static void tick(Level nivel, BlockPos posicion, BlockState estado, Entidad horno) {
            // 0 = tiempo encendido, 1 = duración del combustible, 2 = progreso, 3 = tiempo total
            horno.dataAccess.set(0, 200);          // el corazón arde siempre
            horno.dataAccess.set(1, 200);
            AbstractFurnaceBlockEntity.serverTick(nivel, posicion, estado, horno);
            int progreso = horno.dataAccess.get(2), total = horno.dataAccess.get(3);
            if (progreso > 0 && progreso < total - 1) {
                horno.dataAccess.set(2, progreso + 1);   // el doble de rápido
            }
        }
    }
}
