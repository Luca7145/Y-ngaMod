package com.lucarita.yonga;

import com.lucarita.yonga.client.ClientSetup;
import com.lucarita.yonga.core.GolpeCargado;
import com.lucarita.yonga.core.ModBlocks;
import com.lucarita.yonga.core.ModCreativeTabs;
import com.lucarita.yonga.core.DiscosEnCofres;
import com.lucarita.yonga.core.ModItems;
import com.lucarita.yonga.core.estante.Estantes;
import com.lucarita.yonga.modulos.Modulo;
import com.lucarita.yonga.modulos.ModuloActivoCondition;
import com.lucarita.yonga.modulos.ModulosConfig;
import com.lucarita.yonga.modulos.armas.ModuloArmas;
import com.lucarita.yonga.modulos.fe.ModuloFe;
import com.lucarita.yonga.modulos.habitantes.ModuloHabitantes;
import com.lucarita.yonga.modulos.fe.mobs.AparicionMobsFe;
import com.lucarita.yonga.modulos.fe.mobs.EstatuaCentinela;
import com.lucarita.yonga.modulos.roles.ModuloRoles;
import com.lucarita.yonga.modulos.sangrado.ModuloSangrado;
import com.lucarita.yonga.modulos.tabaco.ModuloTabaco;
import com.lucarita.yonga.modulos.tabaco.SemillasTabacoModifier;
import com.mojang.logging.LogUtils;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.common.crafting.CraftingHelper;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.fml.loading.FMLEnvironment;
import org.slf4j.Logger;

@Mod(YongaMain.MOD_ID)
public class YongaMain
{
    public static final String MOD_ID = "yonga";
    private static final Logger LOGGER = LogUtils.getLogger();

    public YongaMain(FMLJavaModLoadingContext context)
    {
        IEventBus modEventBus = context.getModEventBus();

        // 1. Lo primero: leer qué módulos están activados (config/yonga-modulos.toml)
        ModulosConfig.cargar();

        // 2. Núcleo: siempre se carga
        Estantes.registrar(modEventBus);        // los estantes (de la 1.21.9): bloques, objetos, entidad y sonidos
        // El procesador de Create de las aldeas: siempre (las listas de procesadores de los datos lo nombran aunque
        // el módulo de habitantes esté apagado, y sin él no cargaría el mundo)
        com.lucarita.yonga.modulos.habitantes.compat.Compat.PROCESADORES.register(modEventBus);
        ModBlocks.register(modEventBus);
        ModItems.register(modEventBus);
        DiscosEnCofres.registrar(modEventBus);   // nuestros discos en los cofres de mazmorras, mansiones y ciudades antiguas
        ModCreativeTabs.register(modEventBus);
        MinecraftForge.EVENT_BUS.addListener(GolpeCargado::alAtacar);
        MinecraftForge.EVENT_BUS.addListener(GolpeCargado::alSalir);

        // Condición "yonga:modulo_activo" para que las recetas de un módulo desactivado no se carguen
        CraftingHelper.register(ModuloActivoCondition.Serializer.INSTANCE);
        // Dónde aparecen los mobs de fe (se registra siempre: el JSON que lo usa siempre está)
        AparicionMobsFe.registrar(modEventBus);
        com.lucarita.yonga.modulos.criaturas.AparicionCriaturas.registrar(modEventBus);
        com.lucarita.yonga.modulos.criaturas.bobodo.HallazgoModifier.registrar(modEventBus);
        // Las estatuas del desierto (el centinela de arenisca): también siempre, por su JSON de generación
        EstatuaCentinela.registrar(modEventBus);
        // Las semillas de tabaco al romper hierba: también siempre (su JSON siempre está); solo actúa con el módulo
        SemillasTabacoModifier.registrar(modEventBus);
        // Las ruinas y mazmorras de los jefes: también siempre (sus JSON de generación las nombran)
        com.lucarita.yonga.modulos.fe.mazmorras.Mazmorras.registrar(modEventBus);

        // 3. Módulos: solo se registran si están activados
        if (Modulo.ARMAS.activo()) {
            ModuloArmas.registrar(modEventBus);
        }
        if (Modulo.SANGRADO.activo()) {
            ModuloSangrado.registrar(modEventBus);
        }
        if (Modulo.FE.activo()) {
            ModuloFe.registrar(modEventBus);
        }
        if (Modulo.ROLES.activo()) {
            ModuloRoles.registrar(modEventBus);
        }
        if (Modulo.TABACO.activo()) {
            ModuloTabaco.registrar(modEventBus);
        }
        if (Modulo.CRIATURAS.activo()) {
            com.lucarita.yonga.modulos.criaturas.ModuloCriaturas.registrar(modEventBus);
        }
        if (Modulo.HABITANTES.activo()) {
            ModuloHabitantes.registrar(modEventBus);
        }
        // Futuros módulos aquí, siguiendo el mismo patrón

        for (Modulo modulo : Modulo.values()) {
            LOGGER.info("Yonga - modulo '{}': {}", modulo.id(), modulo.activo() ? "ACTIVADO" : "desactivado");
        }

        // 4. Cosas solo de cliente (pantalla de configuración en el menú de Mods)
        if (FMLEnvironment.dist.isClient()) {
            ClientSetup.registrarPantallaConfig();
        }
    }
}
