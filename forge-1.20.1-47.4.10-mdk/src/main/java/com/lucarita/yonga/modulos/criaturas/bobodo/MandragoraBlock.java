package com.lucarita.yonga.modulos.criaturas.bobodo;

import com.lucarita.yonga.modulos.criaturas.ModuloCriaturas;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.util.DefaultRandomPos;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * La MANDRÁGORA plantada: se pone en tierra, hierba o tierra de cultivo y crece en tres fases. Ya crecida, espanta a
 * los monstruos que se acercan a 10 bloques (huyen de ella) y pone cara de enfado mientras lo hace.
 * Rota, da su mandrágora (madura, una o dos).
 */
public class MandragoraBlock extends CropBlock {

    public static final IntegerProperty EDAD = IntegerProperty.create("age", 0, 2);
    public static final BooleanProperty ENFADADA = BooleanProperty.create("enfadada");
    public static final double ALCANCE = 10.0;
    private static final int CADA = 20;                  // mira cada segundo
    private static final VoxelShape[] FORMAS = {Block.box(3, 0, 3, 13, 10, 13), Block.box(2, 0, 2, 14, 14, 14),
            Block.box(2, 0, 2, 14, 16, 14)};

    public MandragoraBlock(Properties propiedades) {
        super(propiedades);
        registerDefaultState(stateDefinition.any().setValue(EDAD, 0).setValue(ENFADADA, false));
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
        constructor.add(EDAD, ENFADADA);
    }

    @Override
    protected ItemLike getBaseSeedId() {
        return ModuloCriaturas.MANDRAGORA.get();
    }

    /** No hace falta tierra de cultivo: vale cualquier tierra. */
    @Override
    protected boolean mayPlaceOn(BlockState suelo, BlockGetter nivel, BlockPos pos) {
        return suelo.is(Blocks.FARMLAND) || suelo.is(BlockTags.DIRT);
    }

    @Override
    public VoxelShape getShape(BlockState estado, BlockGetter nivel, BlockPos pos, CollisionContext contexto) {
        return FORMAS[getAge(estado)];
    }

    @Override
    public void onPlace(BlockState estado, Level nivel, BlockPos pos, BlockState antes, boolean moviendo) {
        super.onPlace(estado, nivel, pos, antes, moviendo);
        if (!nivel.isClientSide && isMaxAge(estado)) nivel.scheduleTick(pos, this, CADA);
    }

    @Override
    public void tick(BlockState estado, ServerLevel nivel, BlockPos pos, RandomSource azar) {
        super.tick(estado, nivel, pos, azar);
        BlockState ahora = nivel.getBlockState(pos);
        if (!ahora.is(this) || !isMaxAge(ahora)) return;
        boolean asusta = espantar(nivel, pos);
        if (asusta != ahora.getValue(ENFADADA)) {
            nivel.setBlock(pos, ahora.setValue(ENFADADA, asusta), 2);
            if (asusta) nivel.playSound(null, pos, SoundEvents.FOX_SCREECH, SoundSource.BLOCKS, 0.9F, 1.6F);
        }
        nivel.scheduleTick(pos, this, CADA);
    }

    /** Los monstruos cerca huyen de ella. ¿Había alguno? */
    private static boolean espantar(ServerLevel nivel, BlockPos pos) {
        Vec3 centro = Vec3.atBottomCenterOf(pos);
        boolean alguno = false;
        for (PathfinderMob mob : nivel.getEntitiesOfClass(PathfinderMob.class, new AABB(pos).inflate(ALCANCE),
                m -> m instanceof Enemy && m.isAlive() && m.distanceToSqr(centro) < ALCANCE * ALCANCE)) {
            alguno = true;
            mob.setTarget(null);
            Vec3 lejos = DefaultRandomPos.getPosAway(mob, 16, 7, centro);
            if (lejos != null) mob.getNavigation().moveTo(lejos.x, lejos.y, lejos.z, 1.3);
        }
        return alguno;
    }

    /** Al crecer del todo empieza a vigilar (el crecimiento normal no pasa por onPlace con la edad máxima). */
    @Override
    public void randomTick(BlockState estado, ServerLevel nivel, BlockPos pos, RandomSource azar) {
        boolean antes = isMaxAge(estado);
        super.randomTick(estado, nivel, pos, azar);
        BlockState ahora = nivel.getBlockState(pos);
        if (!antes && ahora.is(this) && isMaxAge(ahora)) nivel.scheduleTick(pos, this, CADA);
    }

    @Override
    public void performBonemeal(ServerLevel nivel, RandomSource azar, BlockPos pos, BlockState estado) {
        super.performBonemeal(nivel, azar, pos, estado);
        BlockState ahora = nivel.getBlockState(pos);
        if (ahora.is(this) && isMaxAge(ahora)) nivel.scheduleTick(pos, this, CADA);
    }
}
