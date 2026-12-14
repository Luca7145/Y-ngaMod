package com.lucarita.yonga.modulos.fe;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.RegistryAccess;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.CraftingContainer;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingBookCategory;
import net.minecraft.world.item.crafting.CustomRecipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.HopperBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BedPart;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraftforge.event.entity.living.LivingDestroyBlockEvent;
import net.minecraftforge.event.entity.player.ItemTooltipEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.event.level.BlockEvent;
import net.minecraftforge.event.level.ExplosionEvent;
import net.minecraftforge.event.level.PistonEvent;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * EL SELLO REAL. En la mesa de crafteo, SELLO DE ORO + un BLOQUE = ese bloque SELLADO (el sello se gasta). Quien lo coloca es su dueño: solo él puede usarlo (abrir el cofre, la puerta...) o romperlo.
 * Los jugadores en creativo pueden con todo. Además el bloque sellado:
 *  - no lo rompen las explosiones ni los jefes (Wither...), ni lo mueven los pistones;
 *  - nadie más puede ponerle una tolva debajo para robarle (se le chuparía el contenido).
 * Al romperlo su dueño, cae SELLADO todavía: se puede volver a colocar y sigue siendo de quien lo coloque.
 */
public final class Sellos {

    public static final String MARCA = "YongaSellado";

    private Sellos() {}

    public static boolean sellado(ItemStack objeto) {
        return objeto.hasTag() && objeto.getTag().getBoolean(MARCA);
    }

    // ---------------------------------------------------------------- receta

    public static class Receta extends CustomRecipe {

        public Receta(ResourceLocation id, CraftingBookCategory categoria) {
            super(id, categoria);
        }

        private static boolean esSello(ItemStack s) {
            return s.is(ModuloFe.SELLO_ORO.get());
        }

        private static boolean esBloque(ItemStack s) {
            return s.getItem() instanceof BlockItem && !sellado(s) && !esSello(s);
        }

        @Override
        public boolean matches(CraftingContainer mesa, Level nivel) {
            int sellos = 0, bloques = 0;
            for (int i = 0; i < mesa.getContainerSize(); i++) {
                ItemStack s = mesa.getItem(i);
                if (s.isEmpty()) continue;
                if (esSello(s)) sellos++;
                else if (esBloque(s)) bloques++;
                else return false;
            }
            return sellos == 1 && bloques == 1;
        }

        @Override
        public ItemStack assemble(CraftingContainer mesa, RegistryAccess registros) {
            for (int i = 0; i < mesa.getContainerSize(); i++) {
                ItemStack s = mesa.getItem(i);
                if (!s.isEmpty() && esBloque(s)) {
                    ItemStack resultado = s.copyWithCount(1);
                    resultado.getOrCreateTag().putBoolean(MARCA, true);
                    return resultado;
                }
            }
            return ItemStack.EMPTY;
        }

        @Override
        public boolean canCraftInDimensions(int ancho, int alto) {
            return ancho * alto >= 2;
        }

        @Override
        public RecipeSerializer<?> getSerializer() {
            return ModuloFe.RECETA_SELLO.get();
        }
    }

    // ---------------------------------------------------------------- quién es dueño de qué (por mundo)

    public static class Datos extends SavedData {
        private record Sello(UUID dueno, String nombre, String bloque) {}

        private final Map<Long, Sello> sellos = new HashMap<>();

        public static Datos de(ServerLevel nivel) {
            return nivel.getDataStorage().computeIfAbsent(Datos::cargar, Datos::new, "yonga_sellados");
        }

        private static Datos cargar(CompoundTag datos) {
            Datos d = new Datos();
            for (Tag t : datos.getList("Sellos", Tag.TAG_COMPOUND)) {
                CompoundTag c = (CompoundTag) t;
                d.sellos.put(c.getLong("Pos"), new Sello(c.getUUID("Dueno"), c.getString("Nombre"), c.getString("Bloque")));
            }
            return d;
        }

        @Override
        public CompoundTag save(CompoundTag datos) {
            ListTag lista = new ListTag();
            sellos.forEach((pos, s) -> {
                CompoundTag c = new CompoundTag();
                c.putLong("Pos", pos);
                c.putUUID("Dueno", s.dueno());
                c.putString("Nombre", s.nombre());
                c.putString("Bloque", s.bloque());
                lista.add(c);
            });
            datos.put("Sellos", lista);
            return datos;
        }
    }

    private static String idBloque(BlockState estado) {
        ResourceLocation id = ForgeRegistries.BLOCKS.getKey(estado.getBlock());
        return id == null ? "" : id.toString();
    }

    /** La posición "principal" del bloque (la mitad de abajo de una puerta, el pie de una cama). */
    private static BlockPos raiz(LevelAccessor nivel, BlockPos pos) {
        BlockState estado = nivel.getBlockState(pos);
        if (estado.hasProperty(BlockStateProperties.DOUBLE_BLOCK_HALF) && estado.getValue(BlockStateProperties.DOUBLE_BLOCK_HALF) == DoubleBlockHalf.UPPER) {
            return pos.below();
        }
        if (estado.getBlock() instanceof BedBlock && estado.getValue(BedBlock.PART) == BedPart.HEAD) {
            return pos.relative(BedBlock.getConnectedDirection(estado));
        }
        return pos;
    }

    /** Lo llama BlockItemMixin al colocar un bloque sellado. */
    public static void sellar(ServerLevel nivel, BlockPos pos, Player dueno) {
        Datos d = Datos.de(nivel);
        BlockPos r = raiz(nivel, pos);
        d.sellos.put(r.asLong(), new Datos.Sello(dueno.getUUID(), dueno.getGameProfile().getName(), idBloque(nivel.getBlockState(r))));
        d.setDirty();
    }

    /** El sello de ese bloque (null si no tiene o si el bloque ya no es el que se selló: el sello se pierde). */
    @org.jetbrains.annotations.Nullable
    private static Datos.Sello sello(LevelAccessor acceso, BlockPos pos) {
        if (!(acceso instanceof ServerLevel nivel)) return null;
        Datos d = Datos.de(nivel);
        if (d.sellos.isEmpty()) return null;
        BlockPos r = raiz(nivel, pos);
        Datos.Sello s = d.sellos.get(r.asLong());
        if (s == null) return null;
        if (!s.bloque().equals(idBloque(nivel.getBlockState(r)))) {
            d.sellos.remove(r.asLong());
            d.setDirty();
            return null;
        }
        return s;
    }

    private static boolean puede(Player jugador, Datos.Sello s) {
        return s == null || jugador.isCreative() || jugador.getUUID().equals(s.dueno());
    }

    // ---------------------------------------------------------------- eventos

    public static void alUsar(PlayerInteractEvent.RightClickBlock evento) {
        Datos.Sello s = sello(evento.getLevel(), evento.getPos());
        if (!puede(evento.getEntity(), s)) {
            evento.setCanceled(true);
            evento.setCancellationResult(net.minecraft.world.InteractionResult.FAIL);
            evento.getEntity().displayClientMessage(Component.translatable("yonga.sellado.ajeno", s.nombre()).withStyle(ChatFormatting.GOLD), true);
        }
    }

    public static void alRomper(BlockEvent.BreakEvent evento) {
        Datos.Sello s = sello(evento.getLevel(), evento.getPos());
        if (s == null) return;
        if (!puede(evento.getPlayer(), s)) {
            evento.setCanceled(true);
            evento.getPlayer().displayClientMessage(Component.translatable("yonga.sellado.ajeno", s.nombre()).withStyle(ChatFormatting.GOLD), true);
            return;
        }
        ServerLevel nivel = (ServerLevel) evento.getLevel();
        BlockPos r = raiz(nivel, evento.getPos());
        Datos d = Datos.de(nivel);
        d.sellos.remove(r.asLong());
        d.setDirty();
        // lo que caiga ahora mismo de este bloque (su objeto) sale sellado
        rompiendo = new Rotura(nivel, r, nivel.getBlockState(r).getBlock().asItem(), nivel.getGameTime());
    }

    private record Rotura(ServerLevel nivel, BlockPos pos, net.minecraft.world.item.Item objeto, long tick) {}

    @org.jetbrains.annotations.Nullable
    private static Rotura rompiendo;

    /** El objeto que suelta un bloque sellado al romperlo su dueño vuelve sellado. */
    public static void alAparecerEntidad(net.minecraftforge.event.entity.EntityJoinLevelEvent evento) {
        Rotura r = rompiendo;
        if (r == null || evento.getLevel() != r.nivel()) return;
        if (r.nivel().getGameTime() != r.tick()) {
            rompiendo = null;
            return;
        }
        if (evento.getEntity() instanceof net.minecraft.world.entity.item.ItemEntity caido
                && caido.getItem().is(r.objeto()) && caido.blockPosition().closerThan(r.pos(), 2.5)) {
            ItemStack objeto = caido.getItem().copy();
            objeto.getOrCreateTag().putBoolean(MARCA, true);
            caido.setItem(objeto);
            rompiendo = null;
        }
    }

    public static void alExplotar(ExplosionEvent.Detonate evento) {
        evento.getAffectedBlocks().removeIf(p -> sello(evento.getLevel(), p) != null);
    }

    public static void alDestruirMob(LivingDestroyBlockEvent evento) {
        if (sello(evento.getEntity().level(), evento.getPos()) != null) evento.setCanceled(true);
    }

    public static void alPiston(PistonEvent.Pre evento) {
        var mover = evento.getStructureHelper();
        if (mover == null || !mover.resolve()) return;
        for (BlockPos p : mover.getToPush()) {
            if (sello(evento.getLevel(), p) != null) { evento.setCanceled(true); return; }
        }
        for (BlockPos p : mover.getToDestroy()) {
            if (sello(evento.getLevel(), p) != null) { evento.setCanceled(true); return; }
        }
    }

    /** Nadie más que el dueño puede poner una tolva justo debajo de algo sellado. */
    public static void alColocar(BlockEvent.EntityPlaceEvent evento) {
        if (!(evento.getEntity() instanceof Player jugador) || !(evento.getPlacedBlock().getBlock() instanceof HopperBlock)) return;
        Datos.Sello s = sello(evento.getLevel(), evento.getPos().above());
        if (!puede(jugador, s)) {
            evento.setCanceled(true);
            jugador.displayClientMessage(Component.translatable("yonga.sellado.ajeno", s.nombre()).withStyle(ChatFormatting.GOLD), true);
        }
    }

    public static void alTooltip(ItemTooltipEvent evento) {
        if (sellado(evento.getItemStack())) {
            evento.getToolTip().add(Component.translatable("yonga.sellado.objeto").withStyle(ChatFormatting.GOLD));
        }
    }
}
