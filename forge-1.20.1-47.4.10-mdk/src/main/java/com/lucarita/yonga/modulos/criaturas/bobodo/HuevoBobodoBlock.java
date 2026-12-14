package com.lucarita.yonga.modulos.criaturas.bobodo;

import com.lucarita.yonga.modulos.criaturas.ModuloCriaturas;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * El HUEVO DE BOBODO puesto en el suelo (como el del sniffer): a los 10 minutos se agrieta y a los 20 eclosiona y
 * sale un bobolluelo. Se puede volver a recoger rompiéndolo (vuelve a contar desde el principio).
 */
public class HuevoBobodoBlock extends Block {

    public static final IntegerProperty GRIETAS = IntegerProperty.create("grietas", 0, 2);
    private static final int FASE = 10 * 60 * 20;        // 10 minutos por fase (2 fases = 20 minutos)
    private static final VoxelShape FORMA = Block.box(1, 0, 0, 8, 11, 7);

    public HuevoBobodoBlock(Properties propiedades) {
        super(propiedades);
        registerDefaultState(stateDefinition.any().setValue(GRIETAS, 0));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> constructor) {
        constructor.add(GRIETAS);
    }

    @Override
    public VoxelShape getShape(BlockState estado, BlockGetter nivel, BlockPos pos, CollisionContext contexto) {
        return FORMA;
    }

    @Override
    public void onPlace(BlockState estado, Level nivel, BlockPos pos, BlockState antes, boolean moviendo) {
        if (!nivel.isClientSide && !antes.is(this)) nivel.scheduleTick(pos, this, FASE);
    }

    @Override
    public void tick(BlockState estado, ServerLevel nivel, BlockPos pos, RandomSource azar) {
        int grietas = estado.getValue(GRIETAS);
        if (grietas < 2) {
            nivel.playSound(null, pos, SoundEvents.SNIFFER_EGG_CRACK, SoundSource.BLOCKS, 0.7F, 0.9F + azar.nextFloat() * 0.2F);
            nivel.setBlock(pos, estado.setValue(GRIETAS, grietas + 1), 2);
            nivel.scheduleTick(pos, this, FASE);
            return;
        }
        nivel.playSound(null, pos, SoundEvents.SNIFFER_EGG_HATCH, SoundSource.BLOCKS, 0.7F, 1.0F);
        nivel.destroyBlock(pos, false);
        Bobolluelo cria = ModuloCriaturas.BOBOLLUELO.get().create(nivel);
        if (cria != null) {
            cria.moveTo(pos.getX() + 0.5, pos.getY() + 0.01, pos.getZ() + 0.5, azar.nextFloat() * 360F, 0F);
            cria.finalizeSpawn(nivel, nivel.getCurrentDifficultyAt(pos), MobSpawnType.BREEDING, null, null);
            nivel.addFreshEntity(cria);
        }
    }
}
