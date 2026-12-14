package com.lucarita.yonga.modulos.fe;

import com.lucarita.yonga.YongaMain;
import com.lucarita.yonga.modulos.fe.hechizos.Hechizo;
import com.lucarita.yonga.modulos.fe.hechizos.Hechizos;
import com.lucarita.yonga.modulos.fe.hechizos.LibroHechizo;
import com.lucarita.yonga.modulos.fe.hechizos.RecetaLibro;
import com.lucarita.yonga.modulos.fe.red.FeRed;
import com.lucarita.yonga.modulos.fe.mobs.AcechoAstado;
import com.lucarita.yonga.modulos.fe.mobs.Astado;
import com.lucarita.yonga.modulos.fe.mobs.Dardo;
import com.lucarita.yonga.modulos.fe.mobs.Duende;
import com.lucarita.yonga.modulos.fe.mobs.Centinela;
import com.lucarita.yonga.modulos.fe.mobs.EstatuaCentinela;
import com.lucarita.yonga.modulos.fe.mobs.Enano;
import com.lucarita.yonga.modulos.fe.mobs.PezDelViento;
import com.lucarita.yonga.modulos.fe.mobs.PezIlusion;
import com.lucarita.yonga.modulos.fe.mobs.RitualPez;
import com.lucarita.yonga.modulos.fe.mobs.RitualZor;
import com.lucarita.yonga.modulos.fe.mobs.rey.ReyDeArenisca;
import com.lucarita.yonga.modulos.fe.mobs.rey.RitualRey;
import com.lucarita.yonga.modulos.fe.mobs.ZorElQuemado;
import com.lucarita.yonga.modulos.fe.mobs.Gargola;
import com.lucarita.yonga.modulos.fe.mobs.Gnomo;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import com.lucarita.yonga.modulos.fe.mobs.EnanoMadre;
import com.lucarita.yonga.modulos.fe.mobs.LeonDeGuerra;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import com.lucarita.yonga.modulos.fe.mobs.Hada;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.SpawnPlacements;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraftforge.common.ForgeSpawnEggItem;
import net.minecraftforge.event.entity.EntityAttributeCreationEvent;
import net.minecraftforge.event.entity.SpawnPlacementRegisterEvent;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

/**
 * Módulo de fe: puntos, niveles (-100 a 100), rangos y maná de cada jugador, oración, orbes de fe y libros de hechizos.
 * Solo se registra si el módulo está activado (ver YongaMain).
 * La parte visual (barra, menú, botón del inventario) está en el paquete client.
 */
public final class ModuloFe {

    public static final DeferredRegister<EntityType<?>> ENTIDADES =
            DeferredRegister.create(ForgeRegistries.ENTITY_TYPES, YongaMain.MOD_ID);

    // Orbe de fe (azul o negro) que sueltan los mobs al morir. Mismo tamaño y alcance de seguimiento que la experiencia.
    public static final RegistryObject<EntityType<OrbeFe>> ORBE_FE = ENTIDADES.register("orbe_fe",
            () -> EntityType.Builder.<OrbeFe>of(OrbeFe::new, MobCategory.MISC)
                    .sized(0.5f, 0.5f)
                    .clientTrackingRange(6)
                    .updateInterval(20)
                    .build("orbe_fe"));

    // ---------- MOBS DE FE ----------
    // Hadas: seres inferiores, la luminosa (azul) y la oscura (morada). Pequeñas bolitas voladoras.
    public static final RegistryObject<EntityType<Hada>> HADA = ENTIDADES.register("hada",
            () -> EntityType.Builder.<Hada>of((tipo, nivel) -> new Hada(tipo, nivel, false), MobCategory.AMBIENT)
                    .sized(0.4f, 0.4f)
                    .clientTrackingRange(8)
                    .build("hada"));
    public static final RegistryObject<EntityType<Hada>> HADA_OSCURA = ENTIDADES.register("hada_oscura",
            () -> EntityType.Builder.<Hada>of((tipo, nivel) -> new Hada(tipo, nivel, true), MobCategory.AMBIENT)
                    .sized(0.4f, 0.4f)
                    .clientTrackingRange(8)
                    .build("hada_oscura"));

    // Enanos: seres inferiores, el luminoso (amarillo) y el oscuro (rojo). Andan lento y embisten.
    public static final RegistryObject<EntityType<Enano>> ENANO = ENTIDADES.register("enano",
            () -> EntityType.Builder.<Enano>of((tipo, nivel) -> new Enano(tipo, nivel, false), MobCategory.AMBIENT)
                    .sized(0.8f, 0.7f)
                    .clientTrackingRange(8)
                    .build("enano"));
    public static final RegistryObject<EntityType<Enano>> ENANO_OSCURO = ENTIDADES.register("enano_oscuro",
            () -> EntityType.Builder.<Enano>of((tipo, nivel) -> new Enano(tipo, nivel, true), MobCategory.AMBIENT)
                    .sized(0.8f, 0.7f)
                    .clientTrackingRange(8)
                    .build("enano_oscuro"));

    // ---------- LIBROS DE HECHIZOS ----------

    // ---------- EL ASTADO (ser oscuro superior) ----------
    // No aparece de forma normal: lo trae la fase de acecho (AcechoAstado).
    public static final RegistryObject<EntityType<Astado>> ASTADO = ENTIDADES.register("astado",
            () -> EntityType.Builder.<Astado>of(Astado::new, MobCategory.MONSTER)
                    .sized(0.9f, 2.9f)
                    .clientTrackingRange(10)
                    .build("astado"));

    // ---------- EL LEÓN DE GUERRA (ser luminoso superior): arquero y espadachín ----------
    public static final RegistryObject<EntityType<LeonDeGuerra>> LEON_ARQUERO = ENTIDADES.register("leon_arquero",
            () -> EntityType.Builder.<LeonDeGuerra>of((tipo, nivel) -> new LeonDeGuerra(tipo, nivel, true), MobCategory.CREATURE)
                    .sized(1.3f, 2.6f)
                    .clientTrackingRange(10)
                    .build("leon_arquero"));
    public static final RegistryObject<EntityType<LeonDeGuerra>> LEON_ESPADACHIN = ENTIDADES.register("leon_espadachin",
            () -> EntityType.Builder.<LeonDeGuerra>of((tipo, nivel) -> new LeonDeGuerra(tipo, nivel, false), MobCategory.CREATURE)
                    .sized(1.3f, 2.6f)
                    .clientTrackingRange(10)
                    .build("leon_espadachin"));

    // ---------- EL MUERDEOLAS (ser oscuro inferior del agua, tipo piraña) ----------
    public static final RegistryObject<EntityType<com.lucarita.yonga.modulos.fe.mobs.Muerdeolas>> MUERDEOLAS = ENTIDADES.register("muerdeolas",
            () -> EntityType.Builder.<com.lucarita.yonga.modulos.fe.mobs.Muerdeolas>of(com.lucarita.yonga.modulos.fe.mobs.Muerdeolas::new, MobCategory.WATER_AMBIENT)
                    .sized(0.5f, 0.4f)
                    .clientTrackingRange(6)
                    .build("muerdeolas"));

    // ---------- EL DUENDE (ser oscuro inferior) y su dardo ----------
    public static final RegistryObject<EntityType<Duende>> DUENDE = ENTIDADES.register("duende",
            () -> EntityType.Builder.<Duende>of(Duende::new, MobCategory.AMBIENT)
                    .sized(0.6f, 1.1f)
                    .clientTrackingRange(8)
                    .build("duende"));
    public static final RegistryObject<EntityType<Dardo>> DARDO = ENTIDADES.register("dardo",
            () -> EntityType.Builder.<Dardo>of(Dardo::new, MobCategory.MISC)
                    .sized(0.25f, 0.25f)
                    .clientTrackingRange(4)
                    .updateInterval(20)
                    .build("dardo"));

    // ---------- LA ENANA MADRE (seres superiores, tipo miniboss): luminosa y oscura ----------
    public static final RegistryObject<EntityType<EnanoMadre>> ENANO_MADRE = ENTIDADES.register("enano_madre",
            () -> EntityType.Builder.<EnanoMadre>of((tipo, nivel) -> new EnanoMadre(tipo, nivel, false), MobCategory.CREATURE)
                    .sized(2.4f, 2.1f)
                    .clientTrackingRange(10)
                    .build("enano_madre"));
    public static final RegistryObject<EntityType<EnanoMadre>> ENANO_MADRE_OSCURO = ENTIDADES.register("enano_madre_oscuro",
            () -> EntityType.Builder.<EnanoMadre>of((tipo, nivel) -> new EnanoMadre(tipo, nivel, true), MobCategory.CREATURE)
                    .sized(2.4f, 2.1f)
                    .clientTrackingRange(10)
                    .build("enano_madre_oscuro"));

    // ---------- EL CENTINELA DE ARENISCA (ser luminoso superior) y su estatua trampa ----------
    public static final RegistryObject<EntityType<Centinela>> CENTINELA = ENTIDADES.register("centinela",
            () -> EntityType.Builder.<Centinela>of(Centinela::new, MobCategory.MONSTER)
                    .sized(1.4f, 2.9f)
                    .fireImmune()
                    .clientTrackingRange(10)
                    .build("centinela"));

    public static final DeferredRegister<Block> BLOQUES =
            DeferredRegister.create(ForgeRegistries.BLOCKS, YongaMain.MOD_ID);
    public static final DeferredRegister<BlockEntityType<?>> ENTIDADES_BLOQUE =
            DeferredRegister.create(ForgeRegistries.BLOCK_ENTITY_TYPES, YongaMain.MOD_ID);
    public static final RegistryObject<Block> CALABAZA_CENTINELA = BLOQUES.register("calabaza_centinela",
            EstatuaCentinela.Calabaza::new);
    public static final RegistryObject<BlockEntityType<EstatuaCentinela.Vigia>> VIGIA_CENTINELA = ENTIDADES_BLOQUE.register("vigia_centinela",
            () -> BlockEntityType.Builder.of(EstatuaCentinela.Vigia::new, CALABAZA_CENTINELA.get()).build(null));

    // ---------- EL GNOMO (ser luminoso inferior): espadachín pequeño y rapidísimo ----------
    public static final RegistryObject<EntityType<Gnomo>> GNOMO = ENTIDADES.register("gnomo",
            () -> EntityType.Builder.<Gnomo>of(Gnomo::new, MobCategory.AMBIENT)
                    .sized(0.5f, 1.0f)
                    .clientTrackingRange(8)
                    .build("gnomo"));

    // ---------- LA GÁRGOLA (ser oscuro inferior): torpe de día, de noche te sube al cielo ----------
    public static final RegistryObject<EntityType<Gargola>> GARGOLA = ENTIDADES.register("gargola",
            () -> EntityType.Builder.<Gargola>of(Gargola::new, MobCategory.MONSTER)
                    .sized(0.8f, 1.0f)
                    .clientTrackingRange(10)
                    .build("gargola"));

    // ---------- EL PEZ DEL VIENTO (primer jefe) y sus ilusiones ----------
    public static final RegistryObject<EntityType<PezDelViento>> PEZ_DEL_VIENTO = ENTIDADES.register("pez_del_viento",
            () -> EntityType.Builder.<PezDelViento>of(PezDelViento::new, MobCategory.MONSTER)
                    .sized(7.0f, 5.0f)
                    .fireImmune()
                    .clientTrackingRange(16)
                    .updateInterval(1)
                    .build("pez_del_viento"));
    public static final RegistryObject<EntityType<PezIlusion>> PEZ_ILUSION = ENTIDADES.register("pez_ilusion",
            () -> EntityType.Builder.<PezIlusion>of(PezIlusion::new, MobCategory.MISC)
                    .sized(7.0f, 5.0f)
                    .fireImmune()
                    .clientTrackingRange(16)
                    .updateInterval(1)
                    .build("pez_ilusion"));

    // ---------- EL ANVERSO (jefe final): la cara colosal de la grieta del cielo, sus manos y sus seis reliquias ----------
    public static final RegistryObject<EntityType<com.lucarita.yonga.modulos.fe.anverso.Anverso>> ANVERSO = ENTIDADES.register("anverso",
            () -> EntityType.Builder.<com.lucarita.yonga.modulos.fe.anverso.Anverso>of(com.lucarita.yonga.modulos.fe.anverso.Anverso::new, MobCategory.MONSTER)
                    .sized(5.0f, 6.0f)
                    .fireImmune()
                    .clientTrackingRange(20)
                    .updateInterval(1)
                    .build("anverso"));
    public static final RegistryObject<EntityType<com.lucarita.yonga.modulos.fe.anverso.EsquirlaCielo>> ESQUIRLA_CIELO = ENTIDADES.register("esquirla_cielo",
            () -> EntityType.Builder.<com.lucarita.yonga.modulos.fe.anverso.EsquirlaCielo>of(com.lucarita.yonga.modulos.fe.anverso.EsquirlaCielo::new, MobCategory.MISC)
                    .sized(0.9f, 0.9f)
                    .clientTrackingRange(8)
                    .updateInterval(1)
                    .build("esquirla_cielo"));

    // ---------- TÁLASA, LA MAREA NEGRA (cuarto jefe): el pulpo de agua negra del fondo del mar ----------
    public static final RegistryObject<EntityType<com.lucarita.yonga.modulos.fe.mobs.Talasa>> TALASA = ENTIDADES.register("talasa",
            () -> EntityType.Builder.<com.lucarita.yonga.modulos.fe.mobs.Talasa>of(com.lucarita.yonga.modulos.fe.mobs.Talasa::new, MobCategory.MONSTER)
                    .sized(3.0f, 3.0f)
                    .fireImmune()
                    .clientTrackingRange(16)
                    .updateInterval(1)
                    .build("talasa"));

    // ---------- ZOR EL QUEMADO (segundo jefe): el dragón serpiente que sale de la tierra ----------
    public static final RegistryObject<EntityType<ZorElQuemado>> ZOR = ENTIDADES.register("zor",
            () -> EntityType.Builder.<ZorElQuemado>of(ZorElQuemado::new, MobCategory.MONSTER)
                    .sized(2.0f, 2.0f)
                    .fireImmune()
                    .clientTrackingRange(16)
                    .updateInterval(1)
                    .build("zor"));

    // ---------- EL REY DE ARENISCA (tercer jefe): el coloso al que hay que escalar ----------
    public static final RegistryObject<EntityType<ReyDeArenisca>> REY_ARENISCA = ENTIDADES.register("rey_arenisca",
            () -> EntityType.Builder.<ReyDeArenisca>of(ReyDeArenisca::new, MobCategory.MONSTER)
                    .sized(3.0f, 3.0f)
                    .fireImmune()
                    .clientTrackingRange(20)
                    .updateInterval(1)
                    .build("rey_arenisca"));

    public static final DeferredRegister<Item> ITEMS =
            DeferredRegister.create(ForgeRegistries.ITEMS, YongaMain.MOD_ID);
    public static final DeferredRegister<RecipeSerializer<?>> RECETAS =
            DeferredRegister.create(ForgeRegistries.RECIPE_SERIALIZERS, YongaMain.MOD_ID);

    public static final RegistryObject<Item> LIBRO_GRAN_SALTO = libro("libro_gran_salto", Hechizo.GRAN_SALTO);
    public static final RegistryObject<Item> LIBRO_CASTIGO_DEL_CIELO = libro("libro_castigo_del_cielo", Hechizo.CASTIGO_DEL_CIELO);
    public static final RegistryObject<Item> LIBRO_EXPULSION = libro("libro_expulsion", Hechizo.EXPULSION);
    public static final RegistryObject<Item> LIBRO_PROYECTIL_OSCURO = libro("libro_proyectil_oscuro", Hechizo.PROYECTIL_OSCURO);

    // Huevos de los mobs de fe (colores: fondo y manchas)
    public static final RegistryObject<Item> HUEVO_HADA = ITEMS.register("huevo_hada",
            () -> new ForgeSpawnEggItem(HADA, 0x8CD9FF, 0xE6FAFF, new Item.Properties()));
    public static final RegistryObject<Item> HUEVO_HADA_OSCURA = ITEMS.register("huevo_hada_oscura",
            () -> new ForgeSpawnEggItem(HADA_OSCURA, 0x7A2FC8, 0xE0B8FF, new Item.Properties()));

    public static final RegistryObject<Item> HUEVO_ENANO = ITEMS.register("huevo_enano",
            () -> new ForgeSpawnEggItem(ENANO, 0xF0C83C, 0xFFF6B0, new Item.Properties()));
    public static final RegistryObject<Item> HUEVO_ENANO_OSCURO = ITEMS.register("huevo_enano_oscuro",
            () -> new ForgeSpawnEggItem(ENANO_OSCURO, 0xB4201E, 0xFF8A6A, new Item.Properties()));

    public static final RegistryObject<Item> HUEVO_ASTADO = ITEMS.register("huevo_astado",
            () -> new ForgeSpawnEggItem(ASTADO, 0x6E6252, 0xD6CCB2, new Item.Properties()));

    public static final RegistryObject<Item> HUEVO_LEON_ARQUERO = ITEMS.register("huevo_leon_arquero",
            () -> new ForgeSpawnEggItem(LEON_ARQUERO, 0xC69850, 0xE8B838, new Item.Properties()));
    public static final RegistryObject<Item> HUEVO_LEON_ESPADACHIN = ITEMS.register("huevo_leon_espadachin",
            () -> new ForgeSpawnEggItem(LEON_ESPADACHIN, 0xC69850, 0xEAE6DA, new Item.Properties()));

    // ---------- BOTÍN de los mobs de fe (las tablas, en data/yonga/loot_tables/entities) ----------
    public static final RegistryObject<Item> POLVO_HADA = ITEMS.register("polvo_hada",
            () -> new PolvoHadaItem(false, new Item.Properties()));
    public static final RegistryObject<Item> POLVO_HADA_OSCURA = ITEMS.register("polvo_hada_oscura",
            () -> new PolvoHadaItem(true, new Item.Properties()));
    // Duende: dardos (de su máscara) y, rara vez, su cerbatana
    public static final RegistryObject<Item> DARDO_VENENO = ITEMS.register("dardo_veneno", () -> new Item(new Item.Properties()));
    public static final RegistryObject<Item> DARDO_NAUSEA = ITEMS.register("dardo_nausea", () -> new Item(new Item.Properties()));
    public static final RegistryObject<Item> DARDO_LENTITUD = ITEMS.register("dardo_lentitud", () -> new Item(new Item.Properties()));
    public static final RegistryObject<Item> CERBATANA = ITEMS.register("cerbatana",
            () -> new CerbatanaItem(new Item.Properties().durability(200)));
    // Gnomo: hebra de su barba
    public static final RegistryObject<Item> HEBRA_BARBA = ITEMS.register("hebra_barba", () -> new Item(new Item.Properties()));
    // Muerdeolas: él mismo (crudo te deja sangrando) y, a veces, sus dientes
    public static final RegistryObject<Item> MUERDEOLAS_CRUDO = ITEMS.register("muerdeolas_crudo",
            () -> new Item(new Item.Properties().food(new net.minecraft.world.food.FoodProperties.Builder().nutrition(2)
                    .saturationMod(0.1f).build())) {
                @Override
                public net.minecraft.world.item.ItemStack finishUsingItem(net.minecraft.world.item.ItemStack comida,
                        net.minecraft.world.level.Level nivel, net.minecraft.world.entity.LivingEntity quien) {
                    if (!nivel.isClientSide) {
                        com.lucarita.yonga.modulos.sangrado.Sangrado.intentarAplicar(quien, quien.getRandom(),
                                new com.lucarita.yonga.modulos.sangrado.Sangrado.Tabla(0f, 0f, 1f, 200));   // te muerde por dentro
                    }
                    return super.finishUsingItem(comida, nivel, quien);
                }
            });
    public static final RegistryObject<Item> MUERDEOLAS_COCINADO = ITEMS.register("muerdeolas_cocinado",
            () -> new Item(new Item.Properties().food(new net.minecraft.world.food.FoodProperties.Builder().nutrition(6)
                    .saturationMod(0.8f).build())));
    public static final RegistryObject<Item> DIENTE_MUERDEOLAS = ITEMS.register("diente_muerdeolas", () -> new Item(new Item.Properties()));
    // Con la pluma celestial: la flecha que nunca se gasta
    public static final RegistryObject<Item> FLECHA_CELESTIAL = ITEMS.register("flecha_celestial", FlechaCelestialItem::new);
    // Con el corazón de brasas: el horno que no necesita combustible
    public static final RegistryObject<Block> HORNO_BRASAS = BLOQUES.register("horno_brasas", HornoBrasas::new);
    public static final RegistryObject<Item> HORNO_BRASAS_ITEM = ITEMS.register("horno_brasas",
            () -> new net.minecraft.world.item.BlockItem(HORNO_BRASAS.get(), new Item.Properties().rarity(net.minecraft.world.item.Rarity.EPIC).fireResistant()));
    public static final RegistryObject<BlockEntityType<HornoBrasas.Entidad>> HORNO_BRASAS_ENTIDAD = ENTIDADES_BLOQUE.register("horno_brasas",
            () -> BlockEntityType.Builder.of(HornoBrasas.Entidad::new, HORNO_BRASAS.get()).build(null));
    // Con la perla negra: la perla de Ender que no se gasta
    public static final RegistryObject<Item> PERLA_ABISMO = ITEMS.register("perla_abismo", PerlaAbismoItem::new);
    // El exhibidor: pedestal para enseñar trofeos y el centro del altar del Anverso
    public static final RegistryObject<Block> EXHIBIDOR = BLOQUES.register("exhibidor", com.lucarita.yonga.modulos.fe.anverso.Exhibidor::new);
    public static final RegistryObject<Item> EXHIBIDOR_ITEM = ITEMS.register("exhibidor",
            () -> new net.minecraft.world.item.BlockItem(EXHIBIDOR.get(), new Item.Properties().rarity(net.minecraft.world.item.Rarity.EPIC).fireResistant()));
    public static final RegistryObject<BlockEntityType<com.lucarita.yonga.modulos.fe.anverso.Exhibidor.Entidad>> EXHIBIDOR_ENTIDAD =
            ENTIDADES_BLOQUE.register("exhibidor", () -> BlockEntityType.Builder.of(com.lucarita.yonga.modulos.fe.anverso.Exhibidor.Entidad::new, EXHIBIDOR.get()).build(null));
    // Gárgola: su ala (de un solo uso)
    public static final RegistryObject<Item> ALA_GARGOLA = ITEMS.register("ala_gargola",
            () -> new AlaGargolaItem(new Item.Properties().stacksTo(16)));
    // Las piezas únicas de los jefes (como la estrella del Nether)
    public static final RegistryObject<Item> PLUMA_CELESTIAL = ITEMS.register("pluma_celestial", ObjetoJefe::new);
    public static final RegistryObject<Item> CORAZON_BRASAS = ITEMS.register("corazon_brasas", ObjetoJefe::new);
    public static final RegistryObject<Item> SELLO_ORO = ITEMS.register("sello_oro", ObjetoJefe::new);
    public static final RegistryObject<Item> PERLA_NEGRA = ITEMS.register("perla_negra", ObjetoJefe::new);
    public static final RegistryObject<Item> CORONA_ANVERSO = ITEMS.register("corona_anverso", ObjetoJefe::new);

    public static final RegistryObject<Item> MELENA = ITEMS.register("melena",
            () -> new Item(new Item.Properties()));
    public static final RegistryObject<Item> ASTAS = ITEMS.register("astas",
            () -> new Item(new Item.Properties()));
    public static final RegistryObject<Item> YELMO_ASTAS = ITEMS.register("yelmo_astas",
            () -> new net.minecraft.world.item.ArmorItem(com.lucarita.yonga.core.ModArmaduras.ASTAS,
                    net.minecraft.world.item.ArmorItem.Type.HELMET, new Item.Properties()));
    /** El núcleo de arenisca (lo suelta el centinela): lo que hace falta en el centro del ritual del Rey. */
    public static final RegistryObject<Block> NUCLEO_ARENISCA = BLOQUES.register("nucleo_arenisca",
            () -> new Block(net.minecraft.world.level.block.state.BlockBehaviour.Properties.of()
                    .mapColor(net.minecraft.world.level.material.MapColor.SAND).strength(1.5f)
                    .sound(net.minecraft.world.level.block.SoundType.STONE).lightLevel(e -> 10)));
    public static final RegistryObject<Item> NUCLEO_ARENISCA_ITEM = ITEMS.register("nucleo_arenisca",
            () -> new net.minecraft.world.item.BlockItem(NUCLEO_ARENISCA.get(), new Item.Properties().rarity(net.minecraft.world.item.Rarity.UNCOMMON)));

    public static final RegistryObject<Item> HUEVO_MUERDEOLAS = ITEMS.register("huevo_muerdeolas",
            () -> new ForgeSpawnEggItem(MUERDEOLAS, 0x1E1428, 0x8A3CC8, new Item.Properties()));

    public static final RegistryObject<Item> HUEVO_DUENDE = ITEMS.register("huevo_duende",
            () -> new ForgeSpawnEggItem(DUENDE, 0x7C40A8, 0x46A03C, new Item.Properties()));

    public static final RegistryObject<Item> HUEVO_ENANO_MADRE = ITEMS.register("huevo_enano_madre",
            () -> new ForgeSpawnEggItem(ENANO_MADRE, 0xF0C83C, 0xFFFFF5, new Item.Properties()));
    public static final RegistryObject<Item> HUEVO_ENANO_MADRE_OSCURO = ITEMS.register("huevo_enano_madre_oscuro",
            () -> new ForgeSpawnEggItem(ENANO_MADRE_OSCURO, 0xB4201E, 0x6E0A0E, new Item.Properties()));

    public static final RegistryObject<Item> HUEVO_CENTINELA = ITEMS.register("huevo_centinela",
            () -> new ForgeSpawnEggItem(CENTINELA, 0xDACB9C, 0xE3901D, new Item.Properties()));

    public static final RegistryObject<Item> HUEVO_GNOMO = ITEMS.register("huevo_gnomo",
            () -> new ForgeSpawnEggItem(GNOMO, 0xC4242A, 0x345CB0, new Item.Properties()));

    public static final RegistryObject<Item> HUEVO_GARGOLA = ITEMS.register("huevo_gargola",
            () -> new ForgeSpawnEggItem(GARGOLA, 0x80808A, 0xC81E1E, new Item.Properties()));

    public static final RegistryObject<Item> HUEVO_PEZ_DEL_VIENTO = ITEMS.register("huevo_pez_del_viento",
            () -> new ForgeSpawnEggItem(PEZ_DEL_VIENTO, 0xEEECE6, 0x9CC8FF, new Item.Properties()));
    public static final RegistryObject<Item> HUEVO_ANVERSO = ITEMS.register("huevo_anverso",
            () -> new ForgeSpawnEggItem(ANVERSO, 0x0A0608, 0xD0202E, new Item.Properties()));
    public static final RegistryObject<Item> HUEVO_TALASA = ITEMS.register("huevo_talasa",
            () -> new ForgeSpawnEggItem(TALASA, 0x0C1420, 0x2BD4C8, new Item.Properties()));

    public static final RegistryObject<Item> HUEVO_ZOR = ITEMS.register("huevo_zor",
            () -> new ForgeSpawnEggItem(ZOR, 0x1C1816, 0xFF5A14, new Item.Properties()));
    public static final RegistryObject<Item> HUEVO_REY_ARENISCA = ITEMS.register("huevo_rey_arenisca",
            () -> new ForgeSpawnEggItem(REY_ARENISCA, 0xDACE9C, 0xE8B838, new Item.Properties()));

    // ---------- SONIDOS (archivos en assets/yonga/sounds, nombres en assets/yonga/sounds.json) ----------
    public static final DeferredRegister<SoundEvent> SONIDOS =
            DeferredRegister.create(ForgeRegistries.SOUND_EVENTS, YongaMain.MOD_ID);
    public static final RegistryObject<SoundEvent> SONIDO_ASTADO_RESPIRACION = sonido("astado_respiracion");
    public static final RegistryObject<SoundEvent> SONIDO_ASTADO_RAMA = sonido("astado_rama");
    public static final RegistryObject<SoundEvent> SONIDO_ASTADO_PASO = sonido("astado_paso");
    public static final RegistryObject<SoundEvent> SONIDO_ASTADO_GRUNIDO = sonido("astado_grunido");
    public static final RegistryObject<SoundEvent> SONIDO_ASTADO_CHILLIDO = sonido("astado_chillido");
    public static final RegistryObject<SoundEvent> SONIDO_ASTADO_CAZA = sonido("astado_caza");
    public static final RegistryObject<SoundEvent> SONIDO_ASTADO_MORDISCO = sonido("astado_mordisco");
    public static final RegistryObject<SoundEvent> SONIDO_ASTADO_GOLPE = sonido("astado_golpe");
    public static final RegistryObject<SoundEvent> SONIDO_ASTADO_HERIDO = sonido("astado_herido");
    public static final RegistryObject<SoundEvent> SONIDO_ASTADO_MUERTE = sonido("astado_muerte");
    public static final RegistryObject<SoundEvent> SONIDO_ASTADO_SUSTO = sonido("astado_susto");
    public static final RegistryObject<SoundEvent> SONIDO_LEON_RUGIDO = sonido("leon_rugido");
    public static final RegistryObject<SoundEvent> SONIDO_LEON_GRUNIDO = sonido("leon_grunido");
    public static final RegistryObject<SoundEvent> SONIDO_LEON_HERIDO = sonido("leon_herido");
    public static final RegistryObject<SoundEvent> SONIDO_LEON_MUERTE = sonido("leon_muerte");
    public static final RegistryObject<SoundEvent> SONIDO_LEON_TAJO = sonido("leon_tajo");
    public static final RegistryObject<SoundEvent> SONIDO_DUENDE_RISA = sonido("duende_risa");
    public static final RegistryObject<SoundEvent> SONIDO_DUENDE_SOPLIDO = sonido("duende_soplido");
    public static final RegistryObject<SoundEvent> SONIDO_DUENDE_PUF = sonido("duende_puf");
    public static final RegistryObject<SoundEvent> SONIDO_DUENDE_HERIDO = sonido("duende_herido");
    public static final RegistryObject<SoundEvent> SONIDO_DUENDE_MUERTE = sonido("duende_muerte");
    public static final RegistryObject<SoundEvent> SONIDO_CENTINELA_DESPERTAR = sonido("centinela_despertar");
    public static final RegistryObject<SoundEvent> SONIDO_CENTINELA_CARGA = sonido("centinela_carga");
    public static final RegistryObject<SoundEvent> SONIDO_CENTINELA_RAYO = sonido("centinela_rayo");
    public static final RegistryObject<SoundEvent> SONIDO_GNOMO_GRITO = sonido("gnomo_grito");
    public static final RegistryObject<SoundEvent> SONIDO_GNOMO_ESFUERZO = sonido("gnomo_esfuerzo");
    public static final RegistryObject<SoundEvent> SONIDO_GNOMO_HERIDO = sonido("gnomo_herido");
    public static final RegistryObject<SoundEvent> SONIDO_GNOMO_MUERTE = sonido("gnomo_muerte");
    public static final RegistryObject<SoundEvent> SONIDO_GARGOLA_CHILLIDO = sonido("gargola_chillido");
    public static final RegistryObject<SoundEvent> SONIDO_GARGOLA_GRUNIDO = sonido("gargola_grunido");
    public static final RegistryObject<SoundEvent> SONIDO_GARGOLA_MUERTE = sonido("gargola_muerte");
    public static final RegistryObject<SoundEvent> SONIDO_PEZ_CANTO = sonido("pez_canto");
    public static final RegistryObject<SoundEvent> SONIDO_PEZ_BRAMIDO = sonido("pez_bramido");
    public static final RegistryObject<SoundEvent> SONIDO_PEZ_RAYO = sonido("pez_rayo");
    public static final RegistryObject<SoundEvent> SONIDO_PEZ_GOLPE = sonido("pez_golpe");
    public static final RegistryObject<SoundEvent> SONIDO_PEZ_ILUSION = sonido("pez_ilusion");
    public static final RegistryObject<SoundEvent> SONIDO_PEZ_HERIDO = sonido("pez_herido");
    public static final RegistryObject<SoundEvent> SONIDO_PEZ_MUERTE = sonido("pez_muerte");
    public static final RegistryObject<SoundEvent> SONIDO_ZOR_RUGIDO = sonido("zor_rugido");
    public static final RegistryObject<SoundEvent> SONIDO_ZOR_FUEGO = sonido("zor_fuego");
    public static final RegistryObject<SoundEvent> SONIDO_ZOR_EXCAVAR = sonido("zor_excavar");
    public static final RegistryObject<SoundEvent> SONIDO_ZOR_EMERGER = sonido("zor_emerger");
    public static final RegistryObject<SoundEvent> SONIDO_ZOR_HERIDO = sonido("zor_herido");
    public static final RegistryObject<SoundEvent> SONIDO_ZOR_MUERTE = sonido("zor_muerte");
    public static final RegistryObject<SoundEvent> SONIDO_REY_PASO = sonido("rey_paso");
    public static final RegistryObject<SoundEvent> SONIDO_REY_RUGIDO = sonido("rey_rugido");
    public static final RegistryObject<SoundEvent> SONIDO_REY_GOLPE = sonido("rey_golpe");
    public static final RegistryObject<SoundEvent> SONIDO_REY_SELLO = sonido("rey_sello");
    public static final RegistryObject<SoundEvent> SONIDO_REY_HERIDO = sonido("rey_herido");
    public static final RegistryObject<SoundEvent> SONIDO_REY_MUERTE = sonido("rey_muerte");

    private static RegistryObject<SoundEvent> sonido(String nombre) {
        return SONIDOS.register(nombre, () -> SoundEvent.createVariableRangeEvent(new ResourceLocation(YongaMain.MOD_ID, nombre)));
    }

    // "yonga:libro_hechizo": receta sin forma que solo puede usar quien tenga el rango de fe del hechizo
    public static final RegistryObject<RecipeSerializer<RecetaLibro>> RECETA_LIBRO =
            RECETAS.register("libro_hechizo", RecetaLibro.Serializer::new);

    // "yonga:sellar": sello de oro + un bloque = el bloque sellado (el sello se queda en la mesa)
    public static final RegistryObject<RecipeSerializer<Sellos.Receta>> RECETA_SELLO =
            RECETAS.register("sellar", () -> new net.minecraft.world.item.crafting.SimpleCraftingRecipeSerializer<>(Sellos.Receta::new));

    private ModuloFe() {}

    private static RegistryObject<Item> libro(String nombre, Hechizo hechizo) {
        return ITEMS.register(nombre, () -> new LibroHechizo(hechizo,
                new Item.Properties().stacksTo(1).rarity(Rarity.UNCOMMON)));
    }

    public static void registrar(IEventBus modEventBus) {
        ENTIDADES.register(modEventBus);
        ITEMS.register(modEventBus);
        RECETAS.register(modEventBus);
        SONIDOS.register(modEventBus);
        BLOQUES.register(modEventBus);
        ENTIDADES_BLOQUE.register(modEventBus);
        MinecraftForge.EVENT_BUS.addListener(AcechoAstado::alTickJugador);
        MinecraftForge.EVENT_BUS.addListener(Astado::alMontarODesmontar);
        MinecraftForge.EVENT_BUS.addListener(Gargola::alMontarODesmontar);
        MinecraftForge.EVENT_BUS.addListener(Gargola::alElegirObjetivo);
        MinecraftForge.EVENT_BUS.addListener(com.lucarita.yonga.modulos.fe.mobs.GargolasAldea::alTickNivel);
        MinecraftForge.EVENT_BUS.addListener(AlaGargolaItem::alTickJugador);
        // El sello real
        MinecraftForge.EVENT_BUS.addListener(Sellos::alUsar);
        MinecraftForge.EVENT_BUS.addListener(Sellos::alRomper);
        MinecraftForge.EVENT_BUS.addListener(Sellos::alExplotar);
        MinecraftForge.EVENT_BUS.addListener(Sellos::alDestruirMob);
        MinecraftForge.EVENT_BUS.addListener(Sellos::alPiston);
        MinecraftForge.EVENT_BUS.addListener(Sellos::alColocar);
        MinecraftForge.EVENT_BUS.addListener(Sellos::alTooltip);
        MinecraftForge.EVENT_BUS.addListener(Sellos::alAparecerEntidad);
        MinecraftForge.EVENT_BUS.addListener(RitualPez::alColocar);
        MinecraftForge.EVENT_BUS.addListener(RitualZor::alColocar);
        // El yelmo de astas: visión nocturna y miedo de los luminosos inferiores
        MinecraftForge.EVENT_BUS.addListener(com.lucarita.yonga.modulos.fe.mobs.YelmoAstas::alTickJugador);
        MinecraftForge.EVENT_BUS.addListener(com.lucarita.yonga.modulos.fe.mobs.YelmoAstas::alTickMob);
        // El Wither (oscuro) y la dragona del End (luminosa) son jefes de fe
        MinecraftForge.EVENT_BUS.addListener(com.lucarita.yonga.modulos.fe.mobs.JefesVanilla::alAtacar);
        MinecraftForge.EVENT_BUS.addListener(com.lucarita.yonga.modulos.fe.mobs.JefesVanilla::alTick);
        MinecraftForge.EVENT_BUS.addListener(com.lucarita.yonga.modulos.fe.mobs.RitualTalasa::alColocar);
        MinecraftForge.EVENT_BUS.addListener(RitualRey::alColocar);
        MinecraftForge.EVENT_BUS.addListener(ReyDeArenisca::alCaer);
        MinecraftForge.EVENT_BUS.addListener(ZorElQuemado::alMontarODesmontar);
        MinecraftForge.EVENT_BUS.addListener(AcechoAstado::alDesconectarse);
        FeRed.registrar();
        modEventBus.addListener(ModuloFe::alCrearAtributos);
        modEventBus.addListener(ModuloFe::alRegistrarApariciones);

        // Maná: regeneración. Hechizos: sin daño de caída tras el Gran Salto, rayos que no dañan a quien los invoca
        MinecraftForge.EVENT_BUS.addListener(ManaDatos::alTick);
        MinecraftForge.EVENT_BUS.addListener(Hechizos::alCaer);
        MinecraftForge.EVENT_BUS.addListener(Hechizos::alCaerRayo);
        MinecraftForge.EVENT_BUS.addListener(com.lucarita.yonga.modulos.fe.hechizos.HechizosSupremos::alTick);   // rayos III y agujero negro
        MinecraftForge.EVENT_BUS.addListener(Hechizos::alSalir);

        // Orbes de fe al matar mobs
        MinecraftForge.EVENT_BUS.addListener(OrbesFe::alMorir);
        MinecraftForge.EVENT_BUS.addListener(OrbesFe::alAparecer);
        MinecraftForge.EVENT_BUS.addListener(OrbesFe::alSalir);

        MinecraftForge.EVENT_BUS.addListener(ModuloFe::alRegistrarComandos);

        // Mandamos la fe al cliente cuando entra, reaparece o cambia de dimensión
        MinecraftForge.EVENT_BUS.addListener(ModuloFe::alEntrar);
        MinecraftForge.EVENT_BUS.addListener(ModuloFe::alReaparecer);
        MinecraftForge.EVENT_BUS.addListener(ModuloFe::alCambiarDimension);

        // Rezar / blasfemar
        MinecraftForge.EVENT_BUS.addListener(Oracion::alTick);
        MinecraftForge.EVENT_BUS.addListener(Oracion::alRecibirDano);
        MinecraftForge.EVENT_BUS.addListener(Oracion::alSalir);
        MinecraftForge.EVENT_BUS.addListener(Oracion::alCambiarDimension);
        MinecraftForge.EVENT_BUS.addListener(Oracion::alEmpezarAVer);
    }

    private static void alCrearAtributos(EntityAttributeCreationEvent evento) {
        evento.put(HADA.get(), Hada.atributos().build());
        evento.put(HADA_OSCURA.get(), Hada.atributos().build());
        evento.put(ENANO.get(), Enano.atributos().build());
        evento.put(ENANO_OSCURO.get(), Enano.atributos().build());
        evento.put(ASTADO.get(), Astado.atributos().build());
        evento.put(LEON_ARQUERO.get(), LeonDeGuerra.atributosArquero().build());
        evento.put(LEON_ESPADACHIN.get(), LeonDeGuerra.atributosEspadachin().build());
        evento.put(DUENDE.get(), Duende.atributos().build());
        evento.put(TALASA.get(), com.lucarita.yonga.modulos.fe.mobs.Talasa.atributos().build());
        evento.put(ANVERSO.get(), com.lucarita.yonga.modulos.fe.anverso.Anverso.atributos().build());
        evento.put(MUERDEOLAS.get(), com.lucarita.yonga.modulos.fe.mobs.Muerdeolas.atributos().build());
        evento.put(CENTINELA.get(), Centinela.atributos().build());
        evento.put(GNOMO.get(), Gnomo.atributos().build());
        evento.put(GARGOLA.get(), Gargola.atributos().build());
        evento.put(PEZ_DEL_VIENTO.get(), PezDelViento.atributos().build());
        evento.put(PEZ_ILUSION.get(), PezDelViento.atributos().build());
        evento.put(ZOR.get(), ZorElQuemado.atributos().build());
        evento.put(REY_ARENISCA.get(), ReyDeArenisca.atributos().build());
        evento.put(ENANO_MADRE.get(), EnanoMadre.atributosMadre().build());
        evento.put(ENANO_MADRE_OSCURO.get(), EnanoMadre.atributosMadre().build());
    }

    private static void alRegistrarApariciones(SpawnPlacementRegisterEvent evento) {
        for (RegistryObject<EntityType<Hada>> hada : java.util.List.of(HADA, HADA_OSCURA)) {
            evento.register(hada.get(), SpawnPlacements.Type.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                    Hada::puedeAparecer, SpawnPlacementRegisterEvent.Operation.REPLACE);
        }
        for (RegistryObject<EntityType<LeonDeGuerra>> leon : java.util.List.of(LEON_ARQUERO, LEON_ESPADACHIN)) {
            evento.register(leon.get(), SpawnPlacements.Type.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                    LeonDeGuerra::puedeAparecer, SpawnPlacementRegisterEvent.Operation.REPLACE);
        }
        for (RegistryObject<EntityType<EnanoMadre>> madre : java.util.List.of(ENANO_MADRE, ENANO_MADRE_OSCURO)) {
            evento.register(madre.get(), SpawnPlacements.Type.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                    EnanoMadre::puedeAparecerMadre, SpawnPlacementRegisterEvent.Operation.REPLACE);
        }
        evento.register(GARGOLA.get(), SpawnPlacements.Type.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                Gargola::puedeAparecer, SpawnPlacementRegisterEvent.Operation.REPLACE);
        evento.register(GNOMO.get(), SpawnPlacements.Type.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                Gnomo::puedeAparecer, SpawnPlacementRegisterEvent.Operation.REPLACE);
        evento.register(DUENDE.get(), SpawnPlacements.Type.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                Duende::puedeAparecer, SpawnPlacementRegisterEvent.Operation.REPLACE);
        evento.register(MUERDEOLAS.get(), SpawnPlacements.Type.IN_WATER, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                com.lucarita.yonga.modulos.fe.mobs.Muerdeolas::puedeAparecer, SpawnPlacementRegisterEvent.Operation.REPLACE);
        for (RegistryObject<EntityType<Enano>> enano : java.util.List.of(ENANO, ENANO_OSCURO)) {
            evento.register(enano.get(), SpawnPlacements.Type.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                    Enano::puedeAparecer, SpawnPlacementRegisterEvent.Operation.REPLACE);
        }
    }

    private static void alRegistrarComandos(RegisterCommandsEvent evento) {
        FeComando.registrar(evento.getDispatcher());
    }

    private static void alEntrar(PlayerEvent.PlayerLoggedInEvent evento) {
        if (evento.getEntity() instanceof ServerPlayer jugador) {
            ManaDatos.asegurarIniciado(jugador);
            FeDatos.ajustarAlLimite(jugador);   // por si ya no puede estar en el nivel 101 (también sincroniza)
        }
    }

    private static void alReaparecer(PlayerEvent.PlayerRespawnEvent evento) {
        if (evento.getEntity() instanceof ServerPlayer jugador) {
            FeDatos.sincronizar(jugador);
        }
    }

    private static void alCambiarDimension(PlayerEvent.PlayerChangedDimensionEvent evento) {
        if (evento.getEntity() instanceof ServerPlayer jugador) {
            FeDatos.sincronizar(jugador);
        }
    }
}
