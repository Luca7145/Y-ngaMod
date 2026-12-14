package com.lucarita.yonga.client;

import com.lucarita.yonga.YongaMain;
import com.lucarita.yonga.client.fe.BarraFe;
import com.lucarita.yonga.client.fe.BarraMana;
import com.lucarita.yonga.client.fe.AstadoRenderer;
import com.lucarita.yonga.client.habitantes.HabitanteRenderer;
import com.lucarita.yonga.client.habitantes.ModeloHabitante;
import com.lucarita.yonga.client.habitantes.TiendaScreen;
import com.lucarita.yonga.modulos.habitantes.ModuloHabitantes;
import com.lucarita.yonga.client.fe.EnanoRenderer;
import com.lucarita.yonga.client.fe.CentinelaRenderer;
import com.lucarita.yonga.client.fe.DardoRenderer;
import com.lucarita.yonga.client.fe.ModeloPez;
import com.lucarita.yonga.client.fe.PezRenderer;
import com.lucarita.yonga.client.fe.ModeloZor;
import com.lucarita.yonga.client.fe.ModeloZorTramo;
import com.lucarita.yonga.client.fe.ZorRenderer;
import com.lucarita.yonga.core.estante.Estantes;
import com.lucarita.yonga.client.tabaco.CajetillaScreen;
import com.lucarita.yonga.modulos.tabaco.CajetillaItem;
import com.lucarita.yonga.modulos.tabaco.FumableItem;
import com.lucarita.yonga.modulos.tabaco.ModuloTabaco;
import com.lucarita.yonga.client.fe.ModeloRey;
import com.lucarita.yonga.client.fe.ReyRenderer;
import com.lucarita.yonga.client.fe.GargolaRenderer;
import com.lucarita.yonga.client.fe.ModeloGargola;
import com.lucarita.yonga.client.fe.GnomoRenderer;
import com.lucarita.yonga.client.fe.ModeloGnomo;
import com.lucarita.yonga.client.fe.ModeloCentinela;
import com.lucarita.yonga.client.fe.DuendeRenderer;
import com.lucarita.yonga.client.fe.LeonRenderer;
import com.lucarita.yonga.client.fe.ModeloDuende;
import com.lucarita.yonga.client.fe.ModeloAstado;
import com.lucarita.yonga.client.fe.ModeloLeon;
import com.lucarita.yonga.client.fe.SustoAstado;
import com.lucarita.yonga.client.fe.HadaRenderer;
import com.lucarita.yonga.client.fe.ModeloEnano;
import com.lucarita.yonga.client.fe.OrbeFeRenderer;
import com.lucarita.yonga.client.roles.CapaParapente;
import com.lucarita.yonga.client.roles.CapaAntifaz;
import com.lucarita.yonga.client.roles.CapaSagrada;
import com.lucarita.yonga.client.roles.CapaArmonica;
import com.lucarita.yonga.client.roles.IncensarioRenderer;
import com.lucarita.yonga.client.roles.GarfioRenderer;
import com.lucarita.yonga.client.armas.LanzaRenderer;
import com.lucarita.yonga.client.roles.TaladroScreen;
import com.lucarita.yonga.client.roles.BancoScreen;
import com.lucarita.yonga.modulos.roles.oficios.BotafumeiroItem;
import com.lucarita.yonga.modulos.roles.oficios.TaladroItem;
import com.lucarita.yonga.client.roles.CapaMedallon;
import com.lucarita.yonga.client.roles.CapaRosario;
import com.lucarita.yonga.client.roles.CapaIman;
import com.lucarita.yonga.client.roles.RadiocaseteScreen;
import com.lucarita.yonga.client.roles.MochilaScreen;
import com.lucarita.yonga.client.fe.FeTeclas;
import com.lucarita.yonga.client.roles.RolesTeclas;
import com.lucarita.yonga.modulos.Modulo;
import com.lucarita.yonga.modulos.armas.ArmaYonga;
import com.lucarita.yonga.modulos.armas.ModuloArmas;
import com.lucarita.yonga.modulos.fe.ModuloFe;
import com.lucarita.yonga.modulos.roles.ModuloRoles;
import com.lucarita.yonga.modulos.roles.cara.HuecoCara;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import com.lucarita.yonga.modulos.sangrado.ModuloSangrado;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraft.client.renderer.entity.NoopRenderer;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraft.client.renderer.item.ItemProperties;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.ConfigScreenHandler;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.client.event.RegisterGuiOverlaysEvent;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.client.event.RegisterParticleProvidersEvent;
import net.minecraftforge.client.gui.overlay.VanillaGuiOverlay;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;

/**
 * Todo lo que solo existe en el cliente (gráficos, pantallas...).
 */
@Mod.EventBusSubscriber(modid = YongaMain.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class ClientSetup {

    private static final ResourceLocation PROPIEDAD_GUARDIA = new ResourceLocation(YongaMain.MOD_ID, "blocking");
    private static final ResourceLocation PROPIEDAD_ABIERTO = new ResourceLocation(YongaMain.MOD_ID, "abierto");
    private static final ResourceLocation PROPIEDAD_USANDO = new ResourceLocation(YongaMain.MOD_ID, "usando");

    private ClientSetup() {}

    /** Añade el botón "Config" de Yönga en el menú de Mods. */
    public static void registrarPantallaConfig() {
        ModLoadingContext.get().registerExtensionPoint(ConfigScreenHandler.ConfigScreenFactory.class,
                () -> new ConfigScreenHandler.ConfigScreenFactory((minecraft, pantallaAnterior) -> new ModulosScreen(pantallaAnterior)));
    }

    /** Modelos sueltos que no son de ningún bloque ni objeto (el cabezal de la torreta). */
    @SubscribeEvent
    public static void registrarModelosSueltos(net.minecraftforge.client.event.ModelEvent.RegisterAdditional event) {
        if (Modulo.ROLES.activo()) {
            event.register(com.lucarita.yonga.client.roles.TorretaRenderer.CABEZA);
        }
    }

    @SubscribeEvent
    public static void onClientSetup(FMLClientSetupEvent event) {
        if (Modulo.CRIATURAS.activo()) {
            // las pociones de náusea tienen dibujo propio (modelos de pociones de vanilla con "overrides")
            event.enqueueWork(() -> {
                net.minecraft.client.renderer.item.ClampedItemPropertyFunction esNausea = (objeto, nivel, entidad, semilla) -> {
                    var pocion = net.minecraft.world.item.alchemy.PotionUtils.getPotion(objeto);
                    return pocion == com.lucarita.yonga.modulos.criaturas.ModuloCriaturas.NAUSEA.get()
                            || pocion == com.lucarita.yonga.modulos.criaturas.ModuloCriaturas.NAUSEA_LARGA.get() ? 1f : 0f;
                };
                var clave = new net.minecraft.resources.ResourceLocation(com.lucarita.yonga.YongaMain.MOD_ID, "nausea");
                for (var objeto : new net.minecraft.world.item.Item[]{net.minecraft.world.item.Items.POTION,
                        net.minecraft.world.item.Items.SPLASH_POTION, net.minecraft.world.item.Items.LINGERING_POTION,
                        net.minecraft.world.item.Items.TIPPED_ARROW}) {
                    net.minecraft.client.renderer.item.ItemProperties.register(objeto, clave, esNausea);
                }
            });
        }
        if (Modulo.TABACO.activo()) {
            event.enqueueWork(() -> {
                // Cigarro y puro: 0 sin encender, 0.5 encendido, 1 gastado (modelos distintos)
                ResourceLocation estado = new ResourceLocation(YongaMain.MOD_ID, "estado");
                ItemProperties.register(ModuloTabaco.CIGARRO.get(), estado, (stack, nivel, entidad, semilla) -> FumableItem.estado(stack) * 0.5F);
                ItemProperties.register(ModuloTabaco.PURO.get(), estado, (stack, nivel, entidad, semilla) -> FumableItem.estado(stack) * 0.5F);
                // Cajetilla: vacía / con cigarros
                ItemProperties.register(ModuloTabaco.CAJETILLA.get(), new ResourceLocation(YongaMain.MOD_ID, "llena"),
                        (stack, nivel, entidad, semilla) -> CajetillaItem.cigarros(stack) > 0 ? 1.0F : 0.0F);
                MenuScreens.register(ModuloTabaco.MENU_CAJETILLA.get(), CajetillaScreen::new);
            });
        }
        if (Modulo.FE.activo()) {
            event.enqueueWork(() ->
                    // "yonga:soplando" = 1 mientras se sopla la cerbatana: el tubo, recto desde la boca hacia delante
                    ItemProperties.register(ModuloFe.CERBATANA.get(), new ResourceLocation(YongaMain.MOD_ID, "soplando"),
                            (stack, nivel, entidad, semilla) ->
                                    entidad != null && entidad.isUsingItem() && entidad.getUseItem() == stack ? 1.0F : 0.0F));
        }
        if (Modulo.ROLES.activo()) {
            event.enqueueWork(() -> {
                // "yonga:abierto" = 1 mientras se planea: el modelo del objeto cambia a uno invisible en la mano
                ItemProperties.register(ModuloRoles.PARAPENTE.get(), PROPIEDAD_ABIERTO,
                        (stack, nivel, entidad, semilla) ->
                                entidad != null && entidad.isUsingItem() && entidad.getUseItem() == stack ? 1.0F : 0.0F);
                // "yonga:blocking" = 1 mientras se levanta el escudo-tambor: cambia al modelo de bloquear
                ItemProperties.register(ModuloRoles.ESCUDO_TAMBOR.get(), PROPIEDAD_GUARDIA,
                        (stack, nivel, entidad, semilla) ->
                                entidad != null && entidad.isUsingItem() && entidad.getUseItem() == stack ? 1.0F : 0.0F);
                // Arco-lira: las mismas propiedades que el arco normal para las texturas de tensar
                ItemProperties.register(ModuloRoles.ARCO_LIRA.get(), new ResourceLocation("pull"),
                        (stack, nivel, entidad, semilla) -> entidad == null || entidad.getUseItem() != stack ? 0.0F
                                : (stack.getUseDuration() - entidad.getUseItemRemainingTicks()) / 20.0F);
                ItemProperties.register(ModuloRoles.ARCO_LIRA.get(), new ResourceLocation("pulling"),
                        (stack, nivel, entidad, semilla) ->
                                entidad != null && entidad.isUsingItem() && entidad.getUseItem() == stack ? 1.0F : 0.0F);
                // Taladro: con combustible se ve encendido
                ItemProperties.register(ModuloRoles.TALADRO.get(), new ResourceLocation(YongaMain.MOD_ID, "cargado"),
                        (stack, nivel, entidad, semilla) -> TaladroItem.cargado(stack) ? 1.0F : 0.0F);
                // Botafumeiro: entero / solo el mango (incensario lanzado) / solo el incensario
                ItemProperties.register(ModuloRoles.BOTAFUMEIRO.get(), new ResourceLocation(YongaMain.MOD_ID, "parte"),
                        (stack, nivel, entidad, semilla) -> BotafumeiroItem.parte(stack));
                // "yonga:usando" = 1 mientras se carga: con el brazo levantado se usa el dibujo sin reflejar
                ItemProperties.register(ModuloRoles.BOTAFUMEIRO.get(), PROPIEDAD_USANDO,
                        (stack, nivel, entidad, semilla) ->
                                entidad != null && entidad.isUsingItem() && entidad.getUseItem() == stack ? 1.0F : 0.0F);
                // Pantalla de la mochila
                MenuScreens.register(ModuloRoles.MENU_MOCHILA.get(), MochilaScreen::new);
                MenuScreens.register(ModuloRoles.MENU_TALADRO.get(), TaladroScreen::new);
                MenuScreens.register(ModuloRoles.MENU_RADIOCASETE.get(), RadiocaseteScreen::new);
                MenuScreens.register(ModuloRoles.MENU_BANCO.get(), BancoScreen::new);
                // El hueco de cara se oculta en el inventario creativo (allí Minecraft lo pondría encima de la barra rápida)
                HuecoCara.ocultar = () -> Minecraft.getInstance().screen instanceof CreativeModeInventoryScreen;
            });
        }
        if (Modulo.HABITANTES.activo()) {
            event.enqueueWork(() -> MenuScreens.register(ModuloHabitantes.MENU_TIENDA.get(), TiendaScreen::new));
        }
        if (!Modulo.ARMAS.activo()) {
            return;
        }
        event.enqueueWork(() -> {
            // Propiedad "yonga:blocking" (1 mientras se hace guardia) para TODAS las armas con parry.
            // El JSON del modelo la usa para cambiar al modelo de guardia (p. ej. espada_caballeresca_guardia).
            ItemProperties.register(ModuloArmas.LANZA.get(), PROPIEDAD_USANDO,
                    (stack, nivel, entidad, semilla) ->
                            entidad != null && entidad.isUsingItem() && entidad.getUseItem() == stack ? 1.0F : 0.0F);
            ModuloArmas.ITEMS.getEntries().forEach(registro -> {
                if (registro.get() instanceof ArmaYonga arma && arma.tieneParry()) {
                    ItemProperties.register(arma, PROPIEDAD_GUARDIA,
                            (stack, nivel, entidad, semilla) ->
                                    entidad != null && entidad.isUsingItem() && entidad.getUseItem() == stack ? 1.0F : 0.0F);
                }
            });
        });
    }

    @SubscribeEvent
    public static void registerParticleProviders(RegisterParticleProvidersEvent event) {
        if (Modulo.SANGRADO.activo()) {
            event.registerSpriteSet(ModuloSangrado.SANGRE_GOTEO.get(), SangreGoteoParticle.Provider::new);
        }
    }

    @SubscribeEvent
    public static void registrarOverlays(RegisterGuiOverlaysEvent event) {
        if (Modulo.FE.activo()) {
            // "Below" = se dibuja ANTES que los corazones, para poder subirlos y hacer hueco a la barra
            event.registerBelow(VanillaGuiOverlay.PLAYER_HEALTH.id(), "barra_fe", BarraFe::dibujarHud);
            // "Above" la comida = se dibuja justo después, en la fila de encima
            event.registerAbove(VanillaGuiOverlay.FOOD_LEVEL.id(), "barra_mana", BarraMana::dibujarHud);
            // El susto del Astado, por encima de todo
            event.registerAboveAll("susto_astado", SustoAstado::dibujar);
        }
    }

    @SubscribeEvent
    public static void registrarTeclas(RegisterKeyMappingsEvent event) {
        if (Modulo.FE.activo()) {
            event.register(FeTeclas.REZAR);
            event.register(FeTeclas.BLASFEMAR);
        }
        if (Modulo.HABITANTES.activo()) {
            event.register(com.lucarita.yonga.client.habitantes.HabitantesCliente.HABLAR);
            event.register(com.lucarita.yonga.client.habitantes.HabitantesCliente.FAMILIA);
        }
        if (Modulo.ROLES.activo()) {
            event.register(RolesTeclas.SILENCIAR_NOTAS);
            event.register(RolesTeclas.TOCAR_ARMONICA);
        }
    }

    /** Al recargar los recursos (F3+T), las criaturas vuelven a leer sus modelos y animaciones de Bedrock. */
    @SubscribeEvent
    public static void registrarRecargas(net.minecraftforge.client.event.RegisterClientReloadListenersEvent event) {
        if (Modulo.CRIATURAS.activo()) {
            event.registerReloadListener(com.lucarita.yonga.client.criaturas.ModeloBedrock.RECARGA);
        }
    }

    @SubscribeEvent
    public static void registrarRenderers(EntityRenderersEvent.RegisterRenderers event) {
        if (Modulo.CRIATURAS.activo()) {
            event.registerEntityRenderer(com.lucarita.yonga.modulos.criaturas.ModuloCriaturas.PEQUEMICO.get(),
                    com.lucarita.yonga.client.criaturas.CriaturaRenderer.de("pequemico", 0.4f));
            event.registerEntityRenderer(com.lucarita.yonga.modulos.criaturas.ModuloCriaturas.FUNGIFAGO.get(),
                    com.lucarita.yonga.client.criaturas.CriaturaRenderer.de("fungifago", 0.8f));
            event.registerEntityRenderer(com.lucarita.yonga.modulos.criaturas.ModuloCriaturas.BOBODO.get(),
                    com.lucarita.yonga.client.criaturas.CriaturaRenderer.de("bobodo", 0.7f));
            event.registerEntityRenderer(com.lucarita.yonga.modulos.criaturas.ModuloCriaturas.BOBOLLUELO.get(),
                    com.lucarita.yonga.client.criaturas.CriaturaRenderer.de("bobolluelo", 0.3f));
            event.registerEntityRenderer(com.lucarita.yonga.modulos.criaturas.ModuloCriaturas.PINON_BOMBA.get(),
                    net.minecraft.client.renderer.entity.ThrownItemRenderer::new);
            event.registerEntityRenderer(com.lucarita.yonga.modulos.criaturas.ModuloCriaturas.SALTARINA.get(),
                    com.lucarita.yonga.client.criaturas.CriaturaRenderer.de("saltarina", 1.0f));
            // la animación de cargar el salto: solo la ve quien va montado (la carga no se manda al servidor)
            com.lucarita.yonga.modulos.criaturas.Saltarina.CARGANDO_SALTO = e -> {
                var jugador = net.minecraft.client.Minecraft.getInstance().player;
                return jugador != null && jugador.getVehicle() == e && jugador.getJumpRidingScale() > 0;
            };
        }
        if (Modulo.HABITANTES.activo()) {
            event.registerEntityRenderer(ModuloHabitantes.HABITANTE.get(), HabitanteRenderer::new);
            event.registerEntityRenderer(com.lucarita.yonga.modulos.habitantes.muebles.Muebles.ASIENTO.get(),
                    net.minecraft.client.renderer.entity.NoopRenderer::new);   // el asiento de los muebles no se ve
        }
        // Los estantes (núcleo: siempre)
        event.registerBlockEntityRenderer(Estantes.ENTIDAD.get(), EstanteRenderer::new);
        if (Modulo.ARMAS.activo()) {
            event.registerEntityRenderer(ModuloArmas.LANZA_ENTIDAD.get(), LanzaRenderer::new);
        }
        if (Modulo.FE.activo()) {
            event.registerEntityRenderer(ModuloFe.ORBE_FE.get(), OrbeFeRenderer::new);
            event.registerBlockEntityRenderer(ModuloFe.EXHIBIDOR_ENTIDAD.get(), com.lucarita.yonga.client.fe.ExhibidorRenderer::new);
            event.registerEntityRenderer(ModuloFe.HADA.get(), HadaRenderer::hada);
            event.registerEntityRenderer(ModuloFe.HADA_OSCURA.get(), HadaRenderer::hadaOscura);
            event.registerEntityRenderer(ModuloFe.ENANO.get(), EnanoRenderer::enano);
            event.registerEntityRenderer(ModuloFe.ENANO_OSCURO.get(), EnanoRenderer::enanoOscuro);
            event.registerEntityRenderer(ModuloFe.ASTADO.get(), AstadoRenderer::new);
            event.registerEntityRenderer(ModuloFe.LEON_ARQUERO.get(), LeonRenderer::new);
            event.registerEntityRenderer(ModuloFe.LEON_ESPADACHIN.get(), LeonRenderer::new);
            event.registerEntityRenderer(ModuloFe.DUENDE.get(), DuendeRenderer::new);
            event.registerEntityRenderer(ModuloFe.MUERDEOLAS.get(), com.lucarita.yonga.client.fe.MuerdeolasRenderer::new);
            event.registerEntityRenderer(ModuloFe.CENTINELA.get(), CentinelaRenderer::new);
            event.registerEntityRenderer(ModuloFe.GNOMO.get(), GnomoRenderer::new);
            event.registerEntityRenderer(ModuloFe.GARGOLA.get(), GargolaRenderer::new);
            event.registerEntityRenderer(ModuloFe.PEZ_DEL_VIENTO.get(), PezRenderer::new);
            event.registerEntityRenderer(ModuloFe.PEZ_ILUSION.get(), PezRenderer::new);
            event.registerEntityRenderer(ModuloFe.ZOR.get(), ZorRenderer::new);
            event.registerEntityRenderer(ModuloFe.TALASA.get(), com.lucarita.yonga.client.fe.TalasaRenderer::new);
            event.registerEntityRenderer(ModuloFe.ANVERSO.get(), com.lucarita.yonga.client.fe.AnversoRenderer::new);
            event.registerEntityRenderer(ModuloFe.ESQUIRLA_CIELO.get(), com.lucarita.yonga.client.fe.EsquirlaCieloRenderer::new);
            event.registerEntityRenderer(ModuloFe.REY_ARENISCA.get(), ReyRenderer::new);
            event.registerEntityRenderer(ModuloFe.ENANO_MADRE.get(), EnanoRenderer::madre);
            event.registerEntityRenderer(ModuloFe.ENANO_MADRE_OSCURO.get(), EnanoRenderer::madreOscura);
            event.registerEntityRenderer(ModuloFe.DARDO.get(), DardoRenderer::new);
        }
        if (Modulo.ROLES.activo()) {
            // La nota de la espada-keytar no tiene dibujo: solo su rastro de notitas
            event.registerEntityRenderer(ModuloRoles.NOTA_PROYECTIL.get(), NoopRenderer::new);
            event.registerEntityRenderer(ModuloRoles.INCENSARIO.get(), IncensarioRenderer::new);
            event.registerEntityRenderer(ModuloRoles.GARFIO_ENTIDAD.get(), GarfioRenderer::new);
            event.registerEntityRenderer(ModuloRoles.AGUA_LANZADA.get(), net.minecraft.client.renderer.entity.ThrownItemRenderer::new);
            event.registerBlockEntityRenderer(ModuloRoles.ENTIDAD_TORRETA.get(), com.lucarita.yonga.client.roles.TorretaRenderer::new);
        }
    }

    // Modelo 3D de la vela del parapente
    @SubscribeEvent
    public static void registrarModelos(EntityRenderersEvent.RegisterLayerDefinitions event) {
        if (Modulo.HABITANTES.activo()) {
            event.registerLayerDefinition(ModeloHabitante.CAPA_HOMBRE, ModeloHabitante::crearHombre);
            event.registerLayerDefinition(ModeloHabitante.CAPA_MUJER, ModeloHabitante::crearMujer);
            event.registerLayerDefinition(com.lucarita.yonga.client.habitantes.CapaPelo3D.CAPA,
                    com.lucarita.yonga.client.habitantes.CapaPelo3D::crearCapa);
            event.registerLayerDefinition(com.lucarita.yonga.client.habitantes.CapaBarriga.CAPA,
                    com.lucarita.yonga.client.habitantes.CapaBarriga::crearCapa);
        }
        if (Modulo.FE.activo()) {
            event.registerLayerDefinition(ModeloEnano.CAPA, ModeloEnano::crearCapa);
            event.registerLayerDefinition(ModeloAstado.CAPA, ModeloAstado::crearCapa);
            event.registerLayerDefinition(ModeloLeon.CAPA, ModeloLeon::crearCapa);
            event.registerLayerDefinition(ModeloDuende.CAPA, ModeloDuende::crearCapa);
            event.registerLayerDefinition(com.lucarita.yonga.client.fe.ModeloMuerdeolas.CAPA, com.lucarita.yonga.client.fe.ModeloMuerdeolas::crearCapa);
            event.registerLayerDefinition(ModeloCentinela.CAPA, ModeloCentinela::crearCapa);
            event.registerLayerDefinition(ModeloGnomo.CAPA, ModeloGnomo::crearCapa);
            event.registerLayerDefinition(ModeloGargola.CAPA, ModeloGargola::crearCapa);
            event.registerLayerDefinition(ModeloPez.CAPA, ModeloPez::crearCapa);
            event.registerLayerDefinition(ModeloZor.CAPA, ModeloZor::crearCapa);
            event.registerLayerDefinition(ModeloZorTramo.CAPA, ModeloZorTramo::crearCapa);
            event.registerLayerDefinition(com.lucarita.yonga.client.fe.ModeloTalasa.CAPA, com.lucarita.yonga.client.fe.ModeloTalasa::crearCapa);
            event.registerLayerDefinition(com.lucarita.yonga.client.fe.ModeloAnverso.CARA, com.lucarita.yonga.client.fe.ModeloAnverso::crearCara);
            event.registerLayerDefinition(com.lucarita.yonga.client.fe.ModeloAnverso.MANO, com.lucarita.yonga.client.fe.ModeloAnverso::crearMano);
            event.registerLayerDefinition(com.lucarita.yonga.client.fe.ModeloTalasa.CAPA_TRAMO, com.lucarita.yonga.client.fe.ModeloTalasa.Tramo::crearCapa);
            event.registerLayerDefinition(ModeloRey.CAPA, ModeloRey::crearCapa);
            event.registerLayerDefinition(com.lucarita.yonga.client.fe.CapaYelmoAstas.CAPA, com.lucarita.yonga.client.fe.CapaYelmoAstas::crearCapa);
        }
        if (Modulo.ROLES.activo()) {
            event.registerLayerDefinition(CapaParapente.CAPA, CapaParapente::crearCapa);
            event.registerLayerDefinition(CapaAntifaz.CAPA, CapaAntifaz::crearCapa);
            event.registerLayerDefinition(CapaSagrada.CAPA, CapaSagrada::crearCapa);
            event.registerLayerDefinition(com.lucarita.yonga.client.roles.CapaMelena.CAPA, com.lucarita.yonga.client.roles.CapaMelena::crearCapa);
            event.registerLayerDefinition(CapaArmonica.CAPA, CapaArmonica::crearCapa);
            event.registerLayerDefinition(CapaMedallon.CAPA, CapaMedallon::crearCapa);
            event.registerLayerDefinition(CapaRosario.CAPA, CapaRosario::crearCapa);
            event.registerLayerDefinition(CapaIman.CAPA, CapaIman::crearCapa);
        }
    }

    // Añade la vela a los dos tipos de jugador (brazos anchos y brazos finos)
    @SubscribeEvent
    public static void agregarCapas(EntityRenderersEvent.AddLayers event) {
        if (Modulo.HABITANTES.activo()) {
            // La barriga de las jugadoras embarazadas (fase 5)
            for (String tipoSkin : event.getSkins()) {
                PlayerRenderer r = event.getSkin(tipoSkin);
                if (r != null) {
                    r.addLayer(new com.lucarita.yonga.client.habitantes.CapaBarriga.DeJugadora(r,
                            event.getEntityModels().bakeLayer(com.lucarita.yonga.client.habitantes.CapaBarriga.CAPA)));
                }
            }
        }
        if (Modulo.FE.activo()) {
            for (String tipoSkin : event.getSkins()) {
                PlayerRenderer renderJugador = event.getSkin(tipoSkin);
                if (renderJugador != null) {
                    renderJugador.addLayer(new com.lucarita.yonga.client.fe.CapaYelmoAstas(renderJugador, event.getEntityModels()));
                }
            }
        }
        if (!Modulo.ROLES.activo()) {
            return;
        }
        for (String tipoSkin : event.getSkins()) {
            PlayerRenderer renderJugador = event.getSkin(tipoSkin);
            if (renderJugador != null) {
                renderJugador.addLayer(new CapaParapente(renderJugador, event.getEntityModels()));
                renderJugador.addLayer(new CapaAntifaz(renderJugador, event.getEntityModels()));
                renderJugador.addLayer(new CapaSagrada(renderJugador, event.getEntityModels()));
                renderJugador.addLayer(new com.lucarita.yonga.client.roles.CapaMelena(renderJugador, event.getEntityModels()));
                renderJugador.addLayer(new CapaArmonica(renderJugador, event.getEntityModels()));
                renderJugador.addLayer(new CapaMedallon(renderJugador, event.getEntityModels()));
                renderJugador.addLayer(new CapaRosario(renderJugador, event.getEntityModels()));
                renderJugador.addLayer(new CapaIman(renderJugador, event.getEntityModels()));
                if (Modulo.CRIATURAS.activo()) {
                    renderJugador.addLayer(new com.lucarita.yonga.client.criaturas.CapaMascara(renderJugador));
                }
            }
        }
    }
}
