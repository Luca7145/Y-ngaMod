package com.lucarita.yonga.modulos.habitantes.red;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/**
 * Servidor -> jugador: abre el menú con otro jugador. estado: 0 nada, 1 novios, 2 casados; romance = false si sois
 * parientes o está apagado (entonces solo se puede regalar).
 */
public record MenuJugadorPacket(int idOtro, String nombre, int estado, boolean romance) {

    public void codificar(FriendlyByteBuf b) {
        b.writeVarInt(idOtro);
        b.writeUtf(nombre, 64);
        b.writeByte(estado);
        b.writeBoolean(romance);
    }

    public static MenuJugadorPacket decodificar(FriendlyByteBuf b) {
        return new MenuJugadorPacket(b.readVarInt(), b.readUtf(64), b.readByte(), b.readBoolean());
    }

    public void manejar(Supplier<NetworkEvent.Context> contexto) {
        DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> com.lucarita.yonga.client.habitantes.JugadorScreen.abrir(this));
        contexto.get().setPacketHandled(true);
    }
}
