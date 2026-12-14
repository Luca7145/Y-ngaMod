package com.lucarita.yonga.modulos.fe.anverso;

import com.lucarita.yonga.modulos.fe.ModuloFe;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

/**
 * EL EXHIBIDOR: un pedestal de lucarita (se craftea con las piezas de los seis jefes, un asta, el núcleo de arenisca
 * y un bloque de lucarita). Con click derecho le pones encima cualquier objeto y se queda flotando y girando (con la
 * mano vacía lo recuperas). En el centro del altar del Anverso, el HUEVO DE DRAGÓN empieza la invocación (RitualAnverso).
 */
public class Exhibidor extends BaseEntityBlock {

    private static final VoxelShape FORMA = Shapes.or(
            Block.box(1, 0, 1, 15, 3, 15),
            Block.box(4, 3, 4, 12, 11, 12),
            Block.box(2, 11, 2, 14, 14, 14));

    public Exhibidor() {
        super(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_ORANGE).strength(5.0f, 1200.0f)
                .requiresCorrectToolForDrops().sound(SoundType.METAL).lightLevel(e -> 7).noOcclusion());
    }

    @Override
    public VoxelShape getShape(BlockState estado, BlockGetter nivel, BlockPos pos, CollisionContext contexto) {
        return FORMA;
    }

    @Override
    public RenderShape getRenderShape(BlockState estado) {
        return RenderShape.MODEL;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState estado) {
        return new Entidad(pos, estado);
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level nivel, BlockState estado, BlockEntityType<T> tipo) {
        return nivel.isClientSide ? null : createTickerHelper(tipo, ModuloFe.EXHIBIDOR_ENTIDAD.get(), RitualAnverso::tick);
    }

    @Override
    public InteractionResult use(BlockState estado, Level nivel, BlockPos pos, Player jugador, InteractionHand mano, BlockHitResult golpe) {
        if (!(nivel.getBlockEntity(pos) instanceof Entidad ex)) return InteractionResult.PASS;
        if (nivel.isClientSide) return InteractionResult.SUCCESS;
        if (ex.enRitual()) return InteractionResult.CONSUME;
        ItemStack enMano = jugador.getItemInHand(mano);
        if (ex.objeto().isEmpty() && enMano.is(Items.DRAGON_EGG) && RitualAnverso.intentar((net.minecraft.server.level.ServerLevel) nivel, pos, jugador)) {
            if (!jugador.getAbilities().instabuild) enMano.shrink(1);
            return InteractionResult.CONSUME;
        }
        if (ex.objeto().isEmpty()) {
            if (enMano.isEmpty()) return InteractionResult.PASS;
            ex.poner(enMano.copyWithCount(1));
            if (!jugador.getAbilities().instabuild) enMano.shrink(1);
            nivel.playSound(null, pos, SoundEvents.ITEM_FRAME_ADD_ITEM, SoundSource.BLOCKS, 1.0f, 0.8f);
        } else {
            ItemStack quitado = ex.objeto();
            ex.poner(ItemStack.EMPTY);
            if (!jugador.addItem(quitado)) jugador.drop(quitado, false);
            nivel.playSound(null, pos, SoundEvents.ITEM_FRAME_REMOVE_ITEM, SoundSource.BLOCKS, 1.0f, 0.8f);
        }
        return InteractionResult.CONSUME;
    }

    @Override
    public void onRemove(BlockState estado, Level nivel, BlockPos pos, BlockState nuevo, boolean moviendo) {
        if (!estado.is(nuevo.getBlock()) && nivel.getBlockEntity(pos) instanceof Entidad ex && !ex.enRitual()) {
            Containers.dropItemStack(nivel, pos.getX() + 0.5, pos.getY() + 1.0, pos.getZ() + 0.5, ex.objeto());
        }
        super.onRemove(estado, nivel, pos, nuevo, moviendo);
    }

    // ------------------------------------------------------------------ lo que guarda

    public static class Entidad extends BlockEntity {
        private ItemStack objeto = ItemStack.EMPTY;
        private long inicio = -1;                // tick del mundo en que empezó la invocación (-1 = no hay)

        public Entidad(BlockPos pos, BlockState estado) {
            super(ModuloFe.EXHIBIDOR_ENTIDAD.get(), pos, estado);
        }

        public ItemStack objeto() {
            return objeto;
        }

        public boolean enRitual() {
            return inicio >= 0;
        }

        public long inicio() {
            return inicio;
        }

        public void poner(ItemStack nuevo) {
            this.objeto = nuevo;
            avisar();
        }

        void empezarRitual(long tick) {
            this.objeto = new ItemStack(Items.DRAGON_EGG);
            this.inicio = tick;
            avisar();
        }

        private void avisar() {
            setChanged();
            if (level != null) level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_ALL);
        }

        @Override
        protected void saveAdditional(CompoundTag datos) {
            super.saveAdditional(datos);
            if (!objeto.isEmpty()) datos.put("Objeto", objeto.save(new CompoundTag()));
            datos.putLong("Inicio", inicio);
        }

        @Override
        public void load(CompoundTag datos) {
            super.load(datos);
            objeto = datos.contains("Objeto") ? ItemStack.of(datos.getCompound("Objeto")) : ItemStack.EMPTY;
            inicio = datos.contains("Inicio") ? datos.getLong("Inicio") : -1;
        }

        @Override
        public CompoundTag getUpdateTag() {
            return saveWithoutMetadata();
        }

        @Override
        public Packet<ClientGamePacketListener> getUpdatePacket() {
            return ClientboundBlockEntityDataPacket.create(this);
        }

        @Override
        public AABB getRenderBoundingBox() {
            return new AABB(worldPosition).inflate(1.0).expandTowards(0, 12, 0);
        }
    }
}
