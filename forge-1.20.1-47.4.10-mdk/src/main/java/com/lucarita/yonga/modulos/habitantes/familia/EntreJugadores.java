package com.lucarita.yonga.modulos.habitantes.familia;

import com.lucarita.yonga.modulos.habitantes.Habitante;
import com.lucarita.yonga.modulos.habitantes.ModuloHabitantes;
import com.lucarita.yonga.modulos.habitantes.aldea.Aldeas;
import com.lucarita.yonga.modulos.habitantes.red.HabitantesRed;
import com.lucarita.yonga.modulos.habitantes.red.MenuJugadorPacket;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.HoverEvent;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.network.PacketDistributor;
import org.jetbrains.annotations.Nullable;

import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * ENTRE JUGADORES (tecla de hablar, G, mirando a otro jugador): un menú como el de los habitantes.
 *   · Regalar: le das lo que llevas en la mano (los objetos de rol, nunca). Si es el ANILLO y sois novios, le estás
 *     pidiendo matrimonio.
 *   · Pedir salir · Pasar la noche · Adoptar (casados) → le llega la petición con [Aceptar] [Rechazar] en el chat.
 *   · Romper / divorciarse: no hace falta que el otro acepte.
 * Las reglas de siempre: nunca entre parientes y nada de romance con romance = false. Los vecinos se enteran (rumores):
 * parejas nuevas, bodas, rupturas y, si alguno tenía ya pareja, los cuernos.
 */
public final class EntreJugadores {

    public static final int ABRIR = 0, REGALAR = 1, SALIR = 2, NOCHE = 3, ADOPTAR = 4, ROMPER = 5;
    private static final int BODA = 6;
    private static final double DISTANCIA = 6.0;
    private static final long CADUCA = 20 * 60;

    private record Peticion(UUID de, int tipo, long hasta) {}

    /** Petición pendiente de cada jugador (la última que le han hecho). */
    private static final Map<UUID, Peticion> PENDIENTES = new HashMap<>();

    private EntreJugadores() {}

    // ------------------------------------------------------------------ desde el menú

    public static void alPaquete(ServerPlayer yo, int idOtro, int tipo) {
        if (!(yo.level().getEntity(idOtro) instanceof ServerPlayer otro) || otro == yo || !otro.isAlive()
                || otro.distanceToSqr(yo) > DISTANCIA * DISTANCIA * 4) return;
        ServerLevel nivel = yo.serverLevel();
        Familias f = Familias.de(nivel.getServer());
        f.apuntar(yo.getUUID(), yo.getGameProfile().getName(), f.persona(yo.getUUID()).mujer, true);
        f.apuntar(otro.getUUID(), otro.getGameProfile().getName(), f.persona(otro.getUUID()).mujer, true);
        int estado = f.estado(yo.getUUID(), otro.getUUID());
        boolean romance = Amor.activo() && !f.parientes(yo.getUUID(), otro.getUUID());
        switch (tipo) {
            case ABRIR -> HabitantesRed.CANAL.send(PacketDistributor.PLAYER.with(() -> yo),
                    new MenuJugadorPacket(otro.getId(), otro.getDisplayName().getString(), estado, romance));
            case REGALAR -> regalar(yo, otro, estado, romance);
            case SALIR -> {
                if (!romance || estado != 0) return;
                pedir(yo, otro, SALIR);
            }
            case NOCHE -> {
                if (!romance) return;
                pedir(yo, otro, NOCHE);
            }
            case ADOPTAR -> {
                if (!romance || estado != Familias.CASADOS) return;
                pedir(yo, otro, ADOPTAR);
            }
            case ROMPER -> {
                if (estado == 0) return;
                f.romper(yo.getUUID(), otro.getUUID());
                yo.sendSystemMessage(Component.translatable("yonga.jugadores.ruptura", otro.getDisplayName()));
                otro.sendSystemMessage(Component.translatable(estado == Familias.CASADOS ? "yonga.jugadores.divorcio_te"
                        : "yonga.jugadores.ruptura_te", yo.getDisplayName()).withStyle(ChatFormatting.GRAY));
                rumor(nivel, yo, nombre(nivel, yo) + (estado == Familias.CASADOS ? " se ha divorciado de " : " ha dejado a ")
                        + nombre(nivel, otro), null, null);
            }
            default -> { }
        }
    }

    private static void regalar(ServerPlayer yo, ServerPlayer otro, int estado, boolean romance) {
        ItemStack mano = yo.getMainHandItem();
        if (mano.isEmpty()) {
            yo.displayClientMessage(Component.translatable("yonga.jugadores.mano_vacia"), true);
            return;
        }
        if (com.lucarita.yonga.modulos.roles.ModuloRoles.ITEMS.getEntries().stream().anyMatch(r -> mano.is(r.get()))) {
            yo.displayClientMessage(Component.translatable("yonga.regalo.rol"), true);
            return;
        }
        // El anillo, a tu pareja: le pides matrimonio (el anillo se lo queda si dice que sí)
        if (mano.is(ModuloHabitantes.ANILLO.get()) && romance && estado == Familias.NOVIOS) {
            pedir(yo, otro, BODA);
            return;
        }
        ItemStack regalo = mano.copy();
        mano.setCount(0);
        if (!otro.getInventory().add(regalo)) otro.drop(regalo, false);
        yo.sendSystemMessage(Component.translatable("yonga.jugadores.regalas", regalo.getHoverName(), otro.getDisplayName()));
        otro.sendSystemMessage(Component.translatable("yonga.jugadores.te_regala", yo.getDisplayName(), regalo.getHoverName())
                .withStyle(ChatFormatting.GOLD));
        otro.level().playSound(null, otro.blockPosition(), SoundEvents.ITEM_PICKUP, SoundSource.PLAYERS, 0.6f, 1.2f);
    }

    // ------------------------------------------------------------------ peticiones

    private static void pedir(ServerPlayer yo, ServerPlayer otro, int tipo) {
        long ahora = yo.level().getGameTime();
        PENDIENTES.put(otro.getUUID(), new Peticion(yo.getUUID(), tipo, ahora + CADUCA));
        String que = switch (tipo) {
            case SALIR -> "salir";
            case NOCHE -> "noche";
            case ADOPTAR -> "adoptar";
            default -> "boda";
        };
        MutableComponent si = Component.translatable("yonga.jugadores.aceptar").withStyle(s -> s.withColor(ChatFormatting.GREEN)
                .withBold(true).withClickEvent(new ClickEvent(ClickEvent.Action.RUN_COMMAND, "/yonga responder si"))
                .withHoverEvent(new HoverEvent(HoverEvent.Action.SHOW_TEXT, Component.translatable("yonga.jugadores.aceptar"))));
        MutableComponent no = Component.translatable("yonga.jugadores.rechazar").withStyle(s -> s.withColor(ChatFormatting.RED)
                .withBold(true).withClickEvent(new ClickEvent(ClickEvent.Action.RUN_COMMAND, "/yonga responder no"))
                .withHoverEvent(new HoverEvent(HoverEvent.Action.SHOW_TEXT, Component.translatable("yonga.jugadores.rechazar"))));
        otro.sendSystemMessage(Component.translatable("yonga.jugadores.pide." + que, yo.getDisplayName())
                .withStyle(ChatFormatting.LIGHT_PURPLE).append(" ").append(si).append(" ").append(no));
        yo.displayClientMessage(Component.translatable("yonga.jugadores.pedido", otro.getDisplayName()), true);
    }

    /** /yonga responder si|no */
    public static int responder(ServerPlayer yo, boolean acepta) {
        Peticion p = PENDIENTES.remove(yo.getUUID());
        ServerLevel nivel = yo.serverLevel();
        if (p == null || p.hasta() < nivel.getGameTime()) {
            yo.displayClientMessage(Component.translatable("yonga.jugadores.nada"), true);
            return 0;
        }
        ServerPlayer otro = nivel.getServer().getPlayerList().getPlayer(p.de());
        if (otro == null) {
            yo.displayClientMessage(Component.translatable("yonga.jugadores.se_fue"), true);
            return 0;
        }
        if (!acepta) {
            otro.sendSystemMessage(Component.translatable("yonga.jugadores.rechaza", yo.getDisplayName()).withStyle(ChatFormatting.GRAY));
            yo.displayClientMessage(Component.translatable("yonga.jugadores.rechazado"), true);
            return 1;
        }
        Familias f = Familias.de(nivel.getServer());
        if (!Amor.activo() || f.parientes(yo.getUUID(), otro.getUUID())) return 0;
        long ahora = nivel.getGameTime();
        int estado = f.estado(yo.getUUID(), otro.getUUID());
        switch (p.tipo()) {
            case SALIR -> {
                if (estado != 0) return 0;
                boolean infielYo = !f.parejas(yo.getUUID()).isEmpty(), infielOtro = !f.parejas(otro.getUUID()).isEmpty();
                f.emparejar(yo.getUUID(), otro.getUUID(), Familias.NOVIOS, ahora);
                ambos(yo, otro, "yonga.jugadores.novios");
                corazones(nivel, yo, otro);
                rumor(nivel, yo, nombre(nivel, yo) + " y " + nombre(nivel, otro) + " andan juntos", null, null);
                if (infielYo) cuernos(nivel, yo, otro);
                if (infielOtro) cuernos(nivel, otro, yo);
            }
            case BODA -> {
                if (estado != Familias.NOVIOS) return 0;
                for (ServerPlayer x : new ServerPlayer[]{yo, otro}) {
                    for (UUID u : f.parejas(x.getUUID())) {
                        if (f.estado(x.getUUID(), u) == Familias.CASADOS) {
                            otro.sendSystemMessage(Component.translatable("yonga.jugadores.ya_casado", x.getDisplayName()));
                            return 0;
                        }
                    }
                }
                if (!quitarAnillo(otro)) {
                    otro.sendSystemMessage(Component.translatable("yonga.jugadores.sin_anillo"));
                    return 0;
                }
                ItemStack anillo = new ItemStack(ModuloHabitantes.ANILLO.get());
                if (!yo.getInventory().add(anillo)) yo.drop(anillo, false);
                f.emparejar(yo.getUUID(), otro.getUUID(), Familias.CASADOS, ahora);
                ambos(yo, otro, "yonga.jugadores.casados");
                corazones(nivel, yo, otro);
                nivel.playSound(null, yo.blockPosition(), SoundEvents.BELL_BLOCK, SoundSource.PLAYERS, 1.0f, 1.0f);
                rumor(nivel, yo, nombre(nivel, yo) + " y " + nombre(nivel, otro) + " se han casado", null, null);
            }
            case NOCHE -> Encuentro.entreJugadores(nivel, otro, yo);
            case ADOPTAR -> {
                if (estado != Familias.CASADOS) return 0;
                Habitante nino = huerfano(nivel, f, yo);
                if (nino == null) {
                    ambos(yo, otro, "yonga.amor.sin_huerfanos");
                    return 0;
                }
                f.ponerPadres(nino.getUUID(), List.of(yo.getUUID(), otro.getUUID()));
                for (ServerPlayer x : new ServerPlayer[]{yo, otro}) {
                    var r = nino.recuerdo(x);
                    r.cambiarOpinion(50);
                    r.sabeNombre = true;
                }
                nivel.sendParticles(ParticleTypes.HEART, nino.getX(), nino.getY() + nino.getBbHeight() + 0.3, nino.getZ(), 6, 0.3, 0.2, 0.3, 0);
                yo.sendSystemMessage(Component.translatable("yonga.amor.adopcion", nino.nombre()));
                otro.sendSystemMessage(Component.translatable("yonga.amor.adopcion", nino.nombre()));
                rumor(nivel, yo, nombre(nivel, yo) + " y " + nombre(nivel, otro) + " han adoptado a " + nino.nombre(), null, null);
            }
            default -> { }
        }
        return 1;
    }

    // ------------------------------------------------------------------ rumores entre jugadores

    /** Un jugador con pareja se lía con otro jugador: si un vecino lo ve, corre el rumor (y crece su fama de infiel). */
    static void cuernos(ServerLevel nivel, ServerPlayer infiel, ServerPlayer amante) {
        Habitante testigo = testigo(nivel, infiel);
        if (testigo == null || testigo.aldea() == null) return;
        Aldeas datos = Aldeas.de(nivel);
        datos.nuevoRumor(testigo.aldea(), nombre(nivel, infiel), infiel.getUUID(),
                nombre(nivel, infiel) + " anda con " + nombre(nivel, amante) + " a escondidas, aunque tiene pareja",
                testigo.getUUID(), nivel.getGameTime(), amante.getUUID(), infiel.getUUID());
        datos.sumarInfidelidad(testigo.aldea(), infiel.getUUID());
    }

    /** Un rumor sobre un jugador en la aldea de al lado (si hay algún vecino cerca que se entere). */
    private static void rumor(ServerLevel nivel, ServerPlayer sobre, String texto, @Nullable UUID amante, @Nullable UUID infiel) {
        Habitante testigo = testigo(nivel, sobre);
        if (testigo == null || testigo.aldea() == null) return;
        Aldeas.de(nivel).nuevoRumor(testigo.aldea(), nombre(nivel, sobre), sobre.getUUID(), texto, testigo.getUUID(),
                nivel.getGameTime(), amante, infiel);
    }

    /** Un vecino despierto de una aldea a menos de 32 bloques (el que se entera), o null. */
    @Nullable
    private static Habitante testigo(ServerLevel nivel, Entity cerca) {
        List<Habitante> vecinos = nivel.getEntitiesOfClass(Habitante.class, cerca.getBoundingBox().inflate(32),
                h -> h.etapa() >= 1 && h.aldea() != null && !h.isSleeping());
        return vecinos.isEmpty() ? null : vecinos.get(nivel.random.nextInt(vecinos.size()));
    }

    private static String nombre(ServerLevel nivel, ServerPlayer j) {
        return Amor.nombreDe(nivel, j);
    }

    private static void ambos(ServerPlayer a, ServerPlayer b, String clave) {
        a.sendSystemMessage(Component.translatable(clave, b.getDisplayName()).withStyle(ChatFormatting.LIGHT_PURPLE));
        b.sendSystemMessage(Component.translatable(clave, a.getDisplayName()).withStyle(ChatFormatting.LIGHT_PURPLE));
    }

    private static void corazones(ServerLevel nivel, Entity... quienes) {
        for (Entity e : quienes) {
            nivel.sendParticles(ParticleTypes.HEART, e.getX(), e.getY() + e.getBbHeight() + 0.3, e.getZ(), 6, 0.35, 0.25, 0.35, 0.0);
        }
    }

    private static boolean quitarAnillo(ServerPlayer j) {
        if (j.getAbilities().instabuild) return true;
        var inv = j.getInventory();
        for (int i = 0; i < inv.getContainerSize(); i++) {
            ItemStack s = inv.getItem(i);
            if (s.is(ModuloHabitantes.ANILLO.get())) {
                s.shrink(1);
                return true;
            }
        }
        return false;
    }

    /** Un niño sin familia de la aldea más cercana. */
    @Nullable
    private static Habitante huerfano(ServerLevel nivel, Familias f, ServerPlayer cerca) {
        List<Habitante> ninos = nivel.getEntitiesOfClass(Habitante.class, new AABB(cerca.blockPosition()).inflate(Aldeas.RADIO),
                n -> n.isAlive() && n.etapa() <= 1 && f.padres(n.getUUID()).isEmpty());
        ninos.sort(Comparator.comparingDouble(n -> n.distanceToSqr(cerca)));
        return ninos.isEmpty() ? null : ninos.get(0);
    }
}
