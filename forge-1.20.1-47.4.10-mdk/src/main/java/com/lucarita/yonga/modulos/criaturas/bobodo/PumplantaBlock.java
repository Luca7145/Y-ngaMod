package com.lucarita.yonga.modulos.criaturas.bobodo;

import com.lucarita.yonga.modulos.criaturas.ModuloCriaturas;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * La PUMPLANTA: el cultivo del pum-piñón (se planta el propio piñón en tierra de cultivo). Tres fases; madura da
 * pum-piñones.
 */
public class PumplantaBlock extends CropBlock {

    public static final IntegerProperty EDAD = IntegerProperty.create("age", 0, 2);
    private static final VoxelShape[] FORMAS = {Block.box(3, 0, 3, 13, 12, 13), Block.box(2, 0, 2, 14, 15, 14),
            Block.box(2, 0, 2, 14, 16, 14)};

    public PumplantaBlock(Properties propiedades) {
        super(propiedades);
    }

    @Override
    public IntegerProperty getAgeProperty() {
        return EDAD;
    }

    @Override
    public int getMaxAge() {
        return 2;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> constructor) {
        constructor.add(EDAD);
    }

    @Override
    protected ItemLike getBaseSeedId() {
        return ModuloCriaturas.PUM_PINON.get();
    }

    @Override
    public VoxelShape getShape(BlockState estado, BlockGetter nivel, BlockPos pos, CollisionContext contexto) {
        return FORMAS[getAge(estado)];
    }
}
