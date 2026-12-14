package com.lucarita.yonga.modulos.roles.oficios;

import com.lucarita.yonga.modulos.roles.ModuloRoles;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.entity.projectile.Arrow;
import net.minecraft.world.entity.projectile.SmallFireball;
import net.minecraft.world.entity.projectile.SpectralArrow;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.DispenserMenu;
import net.minecraft.world.item.ArrowItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BaseContainerBlockEntity;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

import java.util.Comparator;
import java.util.List;
import java.util.UUID;

/**
 * TORRETA (Ingeniero, Maestro). Un pedestal con un cabezal que gira y dispara lo que tenga dentro (9 huecos, como un
 * dispensador): flechas (normales, con efecto o espectrales) y cargas de fuego. Se rellena a mano o con tolvas.
 *
 *  - Tres modos (el dueño los cambia con Mayús + clic derecho): DESACTIVADA, contra MOBS (los hostiles) y contra
 *    JUGADORES (todos menos el dueño; ni en creativo ni espectador).
 *  - Nunca dispara a animales, aldeanos, habitantes ni compañeros domados.
 *  - Alcance 16 bloques, tiene que verlos (no dispara a través de paredes). Un disparo por segundo.
 *  - Con señal de redstone se apaga (como las tolvas).
 *  - Solo el dueño abre su inventario y cambia el modo. Las flechas que dispara no se pueden recoger y las cargas de
 *    fuego queman a quien tocan, pero no prenden los bloques.
 */
public class TorretaBlock extends BaseEntityBlock {

    public static final int ALCANCE = 16;
    private static final int RECARGA = 20;               // ticks entre disparos
    private static final double ALTURA_CANON = 12.5 / 16.0;
    private static final VoxelShape FORMA = Block.box(1, 0, 1, 15, 15, 15);

    public enum Modo {
        DESACTIVADA, MOBS, JUGADORES;

        Modo siguiente() {
            return values()[(ordinal() + 1) % values().length];
        }

        Component nombre() {
            return Component.translatable("yonga.torreta.modo." + name().toLowerCase());
        }
    }

    public TorretaBlock(Properties propiedades) {
        super(propiedades);
    }

    @Override
    public RenderShape getRenderShape(BlockState estado) {
        return RenderShape.MODEL;
    }

    @Override
    public VoxelShape getShape(BlockState estado, BlockGetter nivel, BlockPos pos, CollisionContext contexto) {
        return FORMA;
    }

    @Nullable
    @Override
    public BlockState getStateForPlacement(BlockPlaceContext contexto) {
        return defaultBlockState();
    }

    @Override
    public void setPlacedBy(Level nivel, BlockPos pos, BlockState estado, @Nullable LivingEntity quien, ItemStack objeto) {
        super.setPlacedBy(nivel, pos, estado, quien, objeto);
        if (quien instanceof Player jugador && nivel.getBlockEntity(pos) instanceof Entidad torreta) {
            torreta.dueno = jugador.getUUID();
            torreta.setChanged();
        }
    }

    @Override
    public InteractionResult use(BlockState estado, Level nivel, BlockPos pos, Player jugador, InteractionHand mano, BlockHitResult golpe) {
        if (nivel.isClientSide) return InteractionResult.SUCCESS;
        if (!(nivel.getBlockEntity(pos) instanceof Entidad torreta)) return InteractionResult.PASS;
        if (!torreta.esDueno(jugador)) {
            jugador.displayClientMessage(Component.translatable("yonga.torreta.ajena").withStyle(ChatFormatting.RED), true);
            return InteractionResult.CONSUME;
        }
        if (jugador.isShiftKeyDown()) {
            torreta.modo = torreta.modo.siguiente();
            torreta.objetivo = null;
            torreta.actualizar();
            jugador.displayClientMessage(Component.translatable("yonga.torreta.modo", torreta.modo.nombre())
                    .withStyle(torreta.modo == Modo.DESACTIVADA ? ChatFormatting.GRAY : ChatFormatting.GOLD), true);
            nivel.playSound(null, pos, SoundEvents.LEVER_CLICK, SoundSource.BLOCKS, 0.6F, torreta.modo == Modo.DESACTIVADA ? 0.5F : 0.8F);
        } else {
            jugador.openMenu(torreta);
        }
        return InteractionResult.CONSUME;
    }

    @Override
    public void onRemove(BlockState estado, Level nivel, BlockPos pos, BlockState nuevo, boolean moviendo) {
        if (!estado.is(nuevo.getBlock())) {
            if (nivel.getBlockEntity(pos) instanceof Entidad torreta) Containers.dropContents(nivel, pos, torreta);
            nivel.updateNeighbourForOutputSignal(pos, this);
        }
        super.onRemove(estado, nivel, pos, nuevo, moviendo);
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState estado) {
        return new Entidad(pos, estado);
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level nivel, BlockState estado, BlockEntityType<T> tipo) {
        return createTickerHelper(tipo, ModuloRoles.ENTIDAD_TORRETA.get(),
                nivel.isClientSide ? Entidad::tickCliente : Entidad::tickServidor);
    }

    /** ¿Se puede disparar esto? */
    public static boolean esMunicion(ItemStack objeto) {
        return objeto.getItem() instanceof ArrowItem || objeto.is(Items.FIRE_CHARGE);
    }

    // =================================================================================================================

    public static class Entidad extends BaseContainerBlockEntity {

        private NonNullList<ItemStack> municion = NonNullList.withSize(9, ItemStack.EMPTY);
        @Nullable
        UUID dueno;
        Modo modo = Modo.MOBS;
        @Nullable
        private LivingEntity objetivo;
        private int recarga;
        // hacia dónde apunta el cabezal (grados): lo que manda el servidor y lo que se dibuja (el cliente lo suaviza)
        public float giro, inclinacion;
        public float giroVisto, inclinacionVista, giroVistoAntes, inclinacionVistaAntes;

        public Entidad(BlockPos pos, BlockState estado) {
            super(ModuloRoles.ENTIDAD_TORRETA.get(), pos, estado);
        }

        boolean esDueno(Player jugador) {
            return dueno == null || dueno.equals(jugador.getUUID()) || jugador.hasPermissions(2);
        }

        public Modo modo() {
            return modo;
        }

        void actualizar() {
            setChanged();
            if (level != null) level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);
        }

        // ---------------------------------------------------------------------------------------------------------

        static void tickCliente(Level nivel, BlockPos pos, BlockState estado, Entidad t) {
            t.giroVistoAntes = t.giroVisto;
            t.inclinacionVistaAntes = t.inclinacionVista;
            float objetivoGiro = t.giro, objetivoInclinacion = t.inclinacion;
            if (t.modo == Modo.DESACTIVADA) {
                objetivoInclinacion = 25F;   // apagada: el cañón mira al suelo
            }
            float diferencia = net.minecraft.util.Mth.wrapDegrees(objetivoGiro - t.giroVisto);
            t.giroVisto += net.minecraft.util.Mth.clamp(diferencia, -12F, 12F);
            t.inclinacionVista += net.minecraft.util.Mth.clamp(objetivoInclinacion - t.inclinacionVista, -6F, 6F);
        }

        static void tickServidor(Level nivel, BlockPos pos, BlockState estado, Entidad t) {
            if (!(nivel instanceof ServerLevel servidor)) return;
            if (t.recarga > 0) t.recarga--;
            if (t.modo == Modo.DESACTIVADA || nivel.hasNeighborSignal(pos)) {
                t.objetivo = null;
                return;
            }
            if (nivel.getGameTime() % 10 == 0 && (t.objetivo == null || !t.valido(t.objetivo))) {
                t.objetivo = t.buscar(servidor);
            }
            if (t.objetivo == null) return;
            if (!t.valido(t.objetivo)) {
                t.objetivo = null;
                return;
            }
            // apuntar
            Vec3 canon = t.canon();
            Vec3 hacia = t.objetivo.getEyePosition().subtract(0, t.objetivo.getEyeHeight() * 0.35, 0).subtract(canon);
            float giro = (float) (Math.toDegrees(Math.atan2(-hacia.x, hacia.z)));
            float inclinacion = (float) -Math.toDegrees(Math.atan2(hacia.y, hacia.horizontalDistance()));
            if (Math.abs(net.minecraft.util.Mth.wrapDegrees(giro - t.giro)) > 4 || Math.abs(inclinacion - t.inclinacion) > 4) {
                t.giro = giro;
                t.inclinacion = inclinacion;
                t.actualizar();
            }
            if (t.recarga <= 0 && t.disparar(servidor, canon, hacia)) {
                t.recarga = RECARGA;
            }
        }

        private Vec3 canon() {
            return Vec3.atLowerCornerOf(worldPosition).add(0.5, ALTURA_CANON, 0.5);
        }

        private boolean valido(LivingEntity e) {
            if (!e.isAlive() || e.isRemoved() || e.level() != level) return false;
            if (e.distanceToSqr(canon()) > ALCANCE * ALCANCE) return false;
            if (!sirve(e)) return false;
            return seVe(e);
        }

        private boolean sirve(LivingEntity e) {
            if (Companeros.esCompanero(e)) return false;
            if (e instanceof TamableAnimal domado && domado.isTame()) return false;
            if (modo == Modo.MOBS) return e instanceof Enemy && !(e instanceof Player);
            if (modo == Modo.JUGADORES) {
                return e instanceof Player p && !p.isCreative() && !p.isSpectator() && !p.getUUID().equals(dueno);
            }
            return false;
        }

        private boolean seVe(Entity e) {
            Vec3 desde = canon();
            Vec3 hasta = e.getEyePosition();
            // desde un poco fuera del propio bloque para no chocar con él
            Vec3 dir = hasta.subtract(desde).normalize();
            HitResult choque = level.clip(new ClipContext(desde.add(dir.scale(0.6)), hasta, ClipContext.Block.COLLIDER,
                    ClipContext.Fluid.NONE, e));
            return choque.getType() == HitResult.Type.MISS;
        }

        @Nullable
        private LivingEntity buscar(ServerLevel nivel) {
            AABB zona = new AABB(worldPosition).inflate(ALCANCE);
            List<LivingEntity> candidatos = nivel.getEntitiesOfClass(LivingEntity.class, zona, this::valido);
            Vec3 c = canon();
            return candidatos.stream().min(Comparator.comparingDouble(e -> e.distanceToSqr(c))).orElse(null);
        }

        private boolean disparar(ServerLevel nivel, Vec3 canon, Vec3 hacia) {
            int hueco = -1;
            for (int i = 0; i < municion.size(); i++) {
                if (esMunicion(municion.get(i))) {
                    hueco = i;
                    break;
                }
            }
            if (hueco < 0) return false;
            ItemStack bala = municion.get(hueco);
            Vec3 dir = hacia.normalize();
            Vec3 boca = canon.add(dir.scale(0.8));
            if (bala.is(Items.FIRE_CHARGE)) {
                SmallFireball bola = new SmallFireball(nivel, boca.x, boca.y, boca.z, dir.x, dir.y, dir.z) {
                    @Override
                    protected void onHitBlock(BlockHitResult resultado) {
                        // quema a quien toca, pero no prende los bloques
                    }
                };
                nivel.addFreshEntity(bola);
                nivel.playSound(null, worldPosition, SoundEvents.BLAZE_SHOOT, SoundSource.BLOCKS, 1.0F, 1.2F);
            } else {
                AbstractArrow flecha;
                if (bala.is(Items.SPECTRAL_ARROW)) {
                    flecha = new SpectralArrow(nivel, boca.x, boca.y, boca.z);
                } else {
                    Arrow normal = new Arrow(nivel, boca.x, boca.y, boca.z);
                    normal.setEffectsFromItem(bala);
                    flecha = normal;
                }
                flecha.pickup = AbstractArrow.Pickup.DISALLOWED;
                flecha.setCritArrow(true);
                double distancia = hacia.horizontalDistance();
                flecha.shoot(hacia.x, hacia.y + distancia * 0.06, hacia.z, 3.0F, 1.0F);
                nivel.addFreshEntity(flecha);
                nivel.playSound(null, worldPosition, SoundEvents.CROSSBOW_SHOOT, SoundSource.BLOCKS, 1.0F, 1.1F);
            }
            bala.shrink(1);
            setChanged();
            return true;
        }

        // --------------------------------------------------------------------------------------------------------
        // guardado y sincronización

        @Override
        protected void saveAdditional(CompoundTag tag) {
            super.saveAdditional(tag);
            ContainerHelper.saveAllItems(tag, municion);
            guardarVisible(tag);
            if (dueno != null) tag.putUUID("Dueno", dueno);
        }

        private void guardarVisible(CompoundTag tag) {
            tag.putInt("Modo", modo.ordinal());
            tag.putFloat("Giro", giro);
            tag.putFloat("Inclinacion", inclinacion);
        }

        @Override
        public void load(CompoundTag tag) {
            super.load(tag);
            municion = NonNullList.withSize(getContainerSize(), ItemStack.EMPTY);
            ContainerHelper.loadAllItems(tag, municion);
            modo = Modo.values()[Math.floorMod(tag.getInt("Modo"), Modo.values().length)];
            giro = tag.getFloat("Giro");
            inclinacion = tag.getFloat("Inclinacion");
            dueno = tag.hasUUID("Dueno") ? tag.getUUID("Dueno") : null;
        }

        @Override
        public CompoundTag getUpdateTag() {
            CompoundTag tag = new CompoundTag();
            guardarVisible(tag);
            return tag;
        }

        @Override
        public void handleUpdateTag(CompoundTag tag) {
            modo = Modo.values()[Math.floorMod(tag.getInt("Modo"), Modo.values().length)];
            giro = tag.getFloat("Giro");
            inclinacion = tag.getFloat("Inclinacion");
        }

        @Nullable
        @Override
        public Packet<ClientGamePacketListener> getUpdatePacket() {
            return ClientboundBlockEntityDataPacket.create(this);
        }

        @Override
        public void onDataPacket(net.minecraft.network.Connection red, ClientboundBlockEntityDataPacket paquete) {
            if (paquete.getTag() != null) handleUpdateTag(paquete.getTag());
        }

        // --------------------------------------------------------------------------------------------------------
        // inventario (9 huecos, como un dispensador)

        @Override
        protected Component getDefaultName() {
            return Component.translatable("block.yonga.torreta");
        }

        @Override
        protected AbstractContainerMenu createMenu(int id, Inventory inventario) {
            return new DispenserMenu(id, inventario, this);
        }

        @Override
        public int getContainerSize() {
            return 9;
        }

        @Override
        public boolean isEmpty() {
            return municion.stream().allMatch(ItemStack::isEmpty);
        }

        @Override
        public ItemStack getItem(int hueco) {
            return municion.get(hueco);
        }

        @Override
        public ItemStack removeItem(int hueco, int cantidad) {
            ItemStack sacado = ContainerHelper.removeItem(municion, hueco, cantidad);
            if (!sacado.isEmpty()) setChanged();
            return sacado;
        }

        @Override
        public ItemStack removeItemNoUpdate(int hueco) {
            return ContainerHelper.takeItem(municion, hueco);
        }

        @Override
        public void setItem(int hueco, ItemStack objeto) {
            municion.set(hueco, objeto);
            if (objeto.getCount() > getMaxStackSize()) objeto.setCount(getMaxStackSize());
            setChanged();
        }

        @Override
        public boolean canPlaceItem(int hueco, ItemStack objeto) {
            return esMunicion(objeto);   // las tolvas solo meten munición
        }

        @Override
        public boolean stillValid(Player jugador) {
            return net.minecraft.world.Container.stillValidBlockEntity(this, jugador) && esDueno(jugador);
        }

        @Override
        public void clearContent() {
            municion.clear();
        }
    }
}
