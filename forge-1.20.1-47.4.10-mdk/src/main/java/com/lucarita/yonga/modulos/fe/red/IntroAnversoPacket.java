package com.lucarita.yonga.modulos.fe.red;

import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/** Servidor -> jugadores cercanos: ha empezado la invocación del Anverso aquí, en este tick del mundo. */
public record IntroAnversoPacket(BlockPos centro, long inicio) {

    public void codificar(FriendlyByteBuf buffer) {
        buffer.writeBlockPos(centro);
        buffer.writeLong(inicio);
    }

    public static IntroAnversoPacket decodificar(FriendlyByteBuf buffer) {
        return new IntroAnversoPacket(buffer.readBlockPos(), buffer.readLong());
    }

    public void manejar(Supplier<NetworkEvent.Context> contexto) {
        DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> com.lucarita.yonga.client.fe.ClienteAnverso.recibir(this));
    }
}
