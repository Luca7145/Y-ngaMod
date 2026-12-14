package com.lucarita.yonga.modulos.criaturas.red;

import com.lucarita.yonga.modulos.criaturas.Saltarina;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/**
 * Cliente -> servidor: "estoy cargando (o ya no) el salto de la saltarina en la que voy montado". Vanilla no avisa de
 * la carga (solo del salto al soltar), y así la animación de cargar la ven todos.
 */
public record CargandoSaltoPacket(boolean cargando) {

    public void codificar(FriendlyByteBuf buffer) {
        buffer.writeBoolean(cargando);
    }

    public static CargandoSaltoPacket decodificar(FriendlyByteBuf buffer) {
        return new CargandoSaltoPacket(buffer.readBoolean());
    }

    public void manejar(Supplier<NetworkEvent.Context> contexto) {
        ServerPlayer jugador = contexto.get().getSender();
        if (jugador != null && jugador.getVehicle() instanceof Saltarina s && s.getControllingPassenger() == jugador) {
            s.fijarCargando(cargando);
        }
    }
}
