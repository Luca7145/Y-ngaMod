package com.lucarita.yonga.modulos.fe.mazmorras;

import com.lucarita.yonga.YongaMain;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.levelgen.structure.StructureType;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceType;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.RegistryObject;

/**
 * Las ruinas y mazmorras de los cuatro jefes. Se registran siempre (los JSON de generación las nombran); con el
 * módulo de fe apagado simplemente no aparecen.
 */
public final class Mazmorras {

    public static final DeferredRegister<StructureType<?>> TIPOS = DeferredRegister.create(Registries.STRUCTURE_TYPE, YongaMain.MOD_ID);
    public static final DeferredRegister<StructurePieceType> PIEZAS = DeferredRegister.create(Registries.STRUCTURE_PIECE, YongaMain.MOD_ID);

    public static final RegistryObject<StructureType<RuinasJefe>> RUINAS_JEFE = TIPOS.register("ruinas_jefe",
            () -> tipo());

    public static final RegistryObject<StructurePieceType> PIEZA_RUINAS = PIEZAS.register("ruinas",
            () -> (StructurePieceType.ContextlessType) PiezaRuinas::new);
    public static final RegistryObject<StructurePieceType> PIEZA_PISO = PIEZAS.register("piso",
            () -> (StructurePieceType.ContextlessType) PiezaPiso::new);
    public static final RegistryObject<StructurePieceType> PIEZA_ESCALERA = PIEZAS.register("escalera",
            () -> (StructurePieceType.ContextlessType) PiezaEscalera::new);

    private Mazmorras() {
    }

    private static StructureType<RuinasJefe> tipo() {
        return () -> RuinasJefe.CODEC;
    }

    public static void registrar(IEventBus bus) {
        TIPOS.register(bus);
        PIEZAS.register(bus);
    }
}
