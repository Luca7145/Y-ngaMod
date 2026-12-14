package com.lucarita.yonga.modulos.criaturas.red;

import com.lucarita.yonga.YongaMain;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.simple.SimpleChannel;

/**
 * Canal de red del módulo de criaturas. Si algún día cambias el formato de un paquete, sube VERSION.
 */
public final class CriaturasRed {

    private static final String VERSION = "1";

    public static final SimpleChannel CANAL = NetworkRegistry.newSimpleChannel(
            new ResourceLocation(YongaMain.MOD_ID, "criaturas"),
            () -> VERSION,
            VERSION::equals,
            VERSION::equals);

    private CriaturasRed() {}

    public static void registrar() {
        int id = 0;
        CANAL.messageBuilder(CargandoSaltoPacket.class, id++, NetworkDirection.PLAY_TO_SERVER)
                .encoder(CargandoSaltoPacket::codificar)
                .decoder(CargandoSaltoPacket::decodificar)
                .consumerMainThread(CargandoSaltoPacket::manejar)
                .add();
    }
}
