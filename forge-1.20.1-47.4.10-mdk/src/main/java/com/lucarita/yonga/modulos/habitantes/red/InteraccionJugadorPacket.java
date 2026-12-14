package com.lucarita.yonga.modulos.habitantes.red;

import com.lucarita.yonga.modulos.habitantes.familia.EntreJugadores;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/** Jugador -> servidor: abrir el menú con otro jugador o elegir algo de él (ver EntreJugadores). */
public record InteraccionJugadorPacket(int idOtro, int tipo) {

    public void codificar(FriendlyByteBuf b) {
        b.writeVarInt(idOtro);
        b.writeByte(tipo);
    }

    public static InteraccionJugadorPacket decodificar(FriendlyByteBuf b) {
        return new InteraccionJugadorPacket(b.readVarInt(), b.readByte());
    }

    public void manejar(Supplier<NetworkEvent.Context> contexto) {
        ServerPlayer jugador = contexto.get().getSender();
        if (jugador != null) EntreJugadores.alPaquete(jugador, idOtro, tipo);
        contexto.get().setPacketHandled(true);
    }
}
