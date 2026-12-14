package com.lucarita.yonga.modulos.criaturas;

import com.lucarita.yonga.YongaMain;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.item.Item;
import net.minecraftforge.common.ForgeSpawnEggItem;
import net.minecraftforge.event.entity.EntityAttributeCreationEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

/**
 * MÓDULO CRIATURAS: mobs normales, independientes del resto (ni fe, ni habitantes). Sus modelos, texturas y
 * animaciones vienen de Blockbench en formato Bedrock y se dibujan tal cual (ver client/criaturas/ModeloBedrock).
 *
 * Para añadir una criatura: su clase (como Pequemico), su EntityType y su huevo aquí, sus atributos en
 * alAtributos, su renderer en ClientSetup (CriaturaRenderer con su nombre) y sus tres archivos:
 *   assets/yonga/geo/NOMBRE.geo.json · assets/yonga/animations/NOMBRE.animation.json ·
 *   assets/yonga/textures/entity/criaturas/NOMBRE.png
 *
 * Criaturas: PEQUEMICO (una setita asustadiza que vive enterrada en bosques oscuros e islas champiñón) y
 * FUNGÍFAGO (su depredador, en los bosques oscuros; suelta los fragmentos de la máscara rastreadora) y
 * SALTARINA (araña saltadora de montañas, junglas y praderas: se doma con un animal atado y se monta) y
 * BOBODO (ave del huevo de las ruinas; escarba pum-piñones y mandrágoras: ver el paquete bobodo).
 */
public final class ModuloCriaturas {

    private ModuloCriaturas() {}

    public static final DeferredRegister<EntityType<?>> ENTIDADES = DeferredRegister.create(ForgeRegistries.ENTITY_TYPES, YongaMain.MOD_ID);
    public static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, YongaMain.MOD_ID);
    public static final DeferredRegister<net.minecraft.sounds.SoundEvent> SONIDOS =
            DeferredRegister.create(ForgeRegistries.SOUND_EVENTS, YongaMain.MOD_ID);

    // ---------- SONIDOS (archivos en assets/yonga/sounds/criaturas, nombres en sounds.json; se hacen con
    //            herramientas/sintetizar_pequemico.py) ----------
    public static final RegistryObject<net.minecraft.sounds.SoundEvent> SONIDO_PEQUEMICO_AMBIENTE = sonido("pequemico_ambiente");
    public static final RegistryObject<net.minecraft.sounds.SoundEvent> SONIDO_PEQUEMICO_HERIDO = sonido("pequemico_herido");
    public static final RegistryObject<net.minecraft.sounds.SoundEvent> SONIDO_PEQUEMICO_MUERTE = sonido("pequemico_muerte");
    public static final RegistryObject<net.minecraft.sounds.SoundEvent> SONIDO_PEQUEMICO_PASO = sonido("pequemico_paso");

    private static RegistryObject<net.minecraft.sounds.SoundEvent> sonido(String nombre) {
        return SONIDOS.register(nombre, () -> net.minecraft.sounds.SoundEvent.createVariableRangeEvent(
                new net.minecraft.resources.ResourceLocation(YongaMain.MOD_ID, nombre)));
    }

    // ---------- PEQUEMICO: caja de 12 x 13 píxeles (el hueso "hitbox" del modelo) ----------
    public static final RegistryObject<EntityType<Pequemico>> PEQUEMICO = ENTIDADES.register("pequemico",
            () -> EntityType.Builder.of(Pequemico::new, MobCategory.CREATURE)
                    .sized(0.75f, 0.8125f)
                    .clientTrackingRange(8)
                    .build("pequemico"));

    public static final RegistryObject<Item> HUEVO_PEQUEMICO = ITEMS.register("huevo_pequemico",
            () -> new ForgeSpawnEggItem(PEQUEMICO, 0xD8473A, 0xF1E6D2, new Item.Properties()));

    // ---------- FUNGÍFAGO: el que caza pequemicos (caja de 20 x 24 píxeles de ancho y alto) ----------
    public static final RegistryObject<EntityType<Fungifago>> FUNGIFAGO = ENTIDADES.register("fungifago",
            () -> EntityType.Builder.of(Fungifago::new, MobCategory.CREATURE)
                    .sized(1.3f, 1.5f)
                    .clientTrackingRange(10)
                    .build("fungifago"));

    public static final RegistryObject<Item> HUEVO_FUNGIFAGO = ITEMS.register("huevo_fungifago",
            () -> new ForgeSpawnEggItem(FUNGIFAGO, 0x3B2A24, 0xB8432F, new Item.Properties()));

    // ---------- SALTARINA: la araña saltadora (se doma y se monta) ----------
    public static final RegistryObject<EntityType<Saltarina>> SALTARINA = ENTIDADES.register("saltarina",
            () -> EntityType.Builder.of(Saltarina::new, MobCategory.CREATURE)
                    .sized(1.8f, 1.4f)
                    .clientTrackingRange(10)
                    .build("saltarina"));

    public static final RegistryObject<Item> HUEVO_SALTARINA = ITEMS.register("huevo_saltarina",
            () -> new ForgeSpawnEggItem(SALTARINA, 0x8A7A68, 0xE8641E, new Item.Properties()));

    /** Lo suelta el fungífago; con varios se hace la máscara rastreadora. */
    public static final RegistryObject<Item> FRAGMENTO_MASCARA = ITEMS.register("fragmento_mascara",
            () -> new Item(new Item.Properties()));

    /** En el hueco de cara (módulo de roles): resalta a los seres vivos de alrededor, solo para quien la lleva. */
    public static final RegistryObject<Item> MASCARA_RASTREADORA = ITEMS.register("mascara_rastreadora",
            () -> new Item(new Item.Properties().stacksTo(1).rarity(net.minecraft.world.item.Rarity.UNCOMMON)) {
                @Override
                public void appendHoverText(net.minecraft.world.item.ItemStack objeto, net.minecraft.world.level.Level nivel,
                                            java.util.List<net.minecraft.network.chat.Component> texto,
                                            net.minecraft.world.item.TooltipFlag avanzado) {
                    texto.add(net.minecraft.network.chat.Component.translatable("item.yonga.mascara_rastreadora.desc")
                            .withStyle(net.minecraft.ChatFormatting.GRAY));
                }
            });

    // ---------- BOBODO: el ave que escarba (huevo de la grava sospechosa de las ruinas) ----------
    public static final DeferredRegister<net.minecraft.world.level.block.Block> BLOQUES =
            DeferredRegister.create(ForgeRegistries.BLOCKS, YongaMain.MOD_ID);
    public static final DeferredRegister<net.minecraft.world.item.alchemy.Potion> POCIONES =
            DeferredRegister.create(ForgeRegistries.POTIONS, YongaMain.MOD_ID);

    public static final RegistryObject<EntityType<com.lucarita.yonga.modulos.criaturas.bobodo.Bobodo>> BOBODO =
            ENTIDADES.register("bobodo", () -> EntityType.Builder.of(com.lucarita.yonga.modulos.criaturas.bobodo.Bobodo::new,
                    MobCategory.CREATURE).sized(1.1f, 2.6f).clientTrackingRange(10).build("bobodo"));
    public static final RegistryObject<EntityType<com.lucarita.yonga.modulos.criaturas.bobodo.Bobolluelo>> BOBOLLUELO =
            ENTIDADES.register("bobolluelo", () -> EntityType.Builder.of(com.lucarita.yonga.modulos.criaturas.bobodo.Bobolluelo::new,
                    MobCategory.CREATURE).sized(0.55f, 0.95f).clientTrackingRange(10).build("bobolluelo"));
    public static final RegistryObject<EntityType<com.lucarita.yonga.modulos.criaturas.bobodo.PinonBomba>> PINON_BOMBA =
            ENTIDADES.register("pinon_bomba", () -> EntityType.Builder.<com.lucarita.yonga.modulos.criaturas.bobodo.PinonBomba>of(
                    com.lucarita.yonga.modulos.criaturas.bobodo.PinonBomba::new, MobCategory.MISC)
                    .sized(0.25f, 0.25f).clientTrackingRange(4).updateInterval(10).build("pinon_bomba"));

    /** Saca adultos casi siempre y, una de cada cuatro veces, un polluelo. */
    public static final RegistryObject<Item> HUEVO_GENERADOR_BOBODO = ITEMS.register("huevo_generador_bobodo",
            () -> new ForgeSpawnEggItem(BOBODO, 0xC9D1A8, 0x6B4A2E, new Item.Properties()) {
                @Override
                public EntityType<?> getType(@org.jetbrains.annotations.Nullable net.minecraft.nbt.CompoundTag etiqueta) {
                    if (etiqueta == null && java.util.concurrent.ThreadLocalRandom.current().nextFloat() < 0.25f) {
                        return BOBOLLUELO.get();
                    }
                    return super.getType(etiqueta);
                }
            });

    public static final RegistryObject<net.minecraft.world.level.block.Block> BLOQUE_HUEVO_BOBODO = BLOQUES.register("huevo_bobodo",
            () -> new com.lucarita.yonga.modulos.criaturas.bobodo.HuevoBobodoBlock(
                    net.minecraft.world.level.block.state.BlockBehaviour.Properties.of()
                            .mapColor(net.minecraft.world.level.material.MapColor.COLOR_LIGHT_GREEN)
                            .strength(0.5f).sound(net.minecraft.world.level.block.SoundType.METAL).noOcclusion()));
    public static final RegistryObject<Item> HUEVO_BOBODO = ITEMS.register("huevo_bobodo",
            () -> new net.minecraft.world.item.BlockItem(BLOQUE_HUEVO_BOBODO.get(),
                    new Item.Properties().stacksTo(16).rarity(net.minecraft.world.item.Rarity.UNCOMMON)));

    public static final RegistryObject<net.minecraft.world.level.block.Block> PUMPLANTA = BLOQUES.register("pumplanta",
            () -> new com.lucarita.yonga.modulos.criaturas.bobodo.PumplantaBlock(
                    net.minecraft.world.level.block.state.BlockBehaviour.Properties.copy(net.minecraft.world.level.block.Blocks.WHEAT)));
    // crudo: solo para plantar; cocinado: la bomba que se lanza
    public static final RegistryObject<Item> PUM_PINON = ITEMS.register("pum_pinon",
            () -> new net.minecraft.world.item.ItemNameBlockItem(PUMPLANTA.get(), new Item.Properties()));
    public static final RegistryObject<Item> PUM_PINON_COCINADO = ITEMS.register("pum_pinon_cocinado",
            () -> new com.lucarita.yonga.modulos.criaturas.bobodo.PinonItem(new Item.Properties().stacksTo(16)));

    public static final RegistryObject<net.minecraft.world.level.block.Block> PLANTA_MANDRAGORA = BLOQUES.register("planta_mandragora",
            () -> new com.lucarita.yonga.modulos.criaturas.bobodo.MandragoraBlock(
                    net.minecraft.world.level.block.state.BlockBehaviour.Properties.copy(net.minecraft.world.level.block.Blocks.WHEAT)));
    public static final RegistryObject<Item> MANDRAGORA = ITEMS.register("mandragora",
            () -> new net.minecraft.world.item.ItemNameBlockItem(PLANTA_MANDRAGORA.get(), new Item.Properties()));

    // la poción de náusea (la mandrágora en una poción rara); arrojadiza, persistente y flechas salen solas
    public static final RegistryObject<net.minecraft.world.item.alchemy.Potion> NAUSEA = POCIONES.register("nausea",
            () -> new net.minecraft.world.item.alchemy.Potion("nausea",
                    new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.CONFUSION, 900)));
    public static final RegistryObject<net.minecraft.world.item.alchemy.Potion> NAUSEA_LARGA = POCIONES.register("nausea_larga",
            () -> new net.minecraft.world.item.alchemy.Potion("nausea",
                    new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.CONFUSION, 1800)));

    private static void alPrepararComun(net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent evento) {
        evento.enqueueWork(() -> {
            net.minecraftforge.common.brewing.BrewingRecipeRegistry.addRecipe(
                    net.minecraftforge.common.crafting.StrictNBTIngredient.of(net.minecraft.world.item.alchemy.PotionUtils.setPotion(
                            new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.POTION),
                            net.minecraft.world.item.alchemy.Potions.AWKWARD)),
                    net.minecraft.world.item.crafting.Ingredient.of(MANDRAGORA.get()),
                    net.minecraft.world.item.alchemy.PotionUtils.setPotion(
                            new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.POTION), NAUSEA.get()));
            net.minecraftforge.common.brewing.BrewingRecipeRegistry.addRecipe(
                    net.minecraftforge.common.crafting.StrictNBTIngredient.of(net.minecraft.world.item.alchemy.PotionUtils.setPotion(
                            new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.POTION), NAUSEA.get())),
                    net.minecraft.world.item.crafting.Ingredient.of(net.minecraft.world.item.Items.REDSTONE),
                    net.minecraft.world.item.alchemy.PotionUtils.setPotion(
                            new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.POTION), NAUSEA_LARGA.get()));
            net.minecraft.world.level.block.ComposterBlock.COMPOSTABLES.put(PUM_PINON.get(), 0.3f);
            net.minecraft.world.level.block.ComposterBlock.COMPOSTABLES.put(MANDRAGORA.get(), 0.65f);
        });
    }

    public static void registrar(IEventBus bus) {
        ENTIDADES.register(bus);
        ITEMS.register(bus);
        SONIDOS.register(bus);
        BLOQUES.register(bus);
        POCIONES.register(bus);
        bus.addListener(ModuloCriaturas::alAtributos);
        bus.addListener(ModuloCriaturas::alRegistrarApariciones);
        bus.addListener(ModuloCriaturas::alPrepararComun);
        com.lucarita.yonga.modulos.criaturas.red.CriaturasRed.registrar();
    }

    private static void alRegistrarApariciones(net.minecraftforge.event.entity.SpawnPlacementRegisterEvent evento) {
        evento.register(PEQUEMICO.get(), net.minecraft.world.entity.SpawnPlacements.Type.ON_GROUND,
                net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, Pequemico::puedeAparecer,
                net.minecraftforge.event.entity.SpawnPlacementRegisterEvent.Operation.REPLACE);
        evento.register(SALTARINA.get(), net.minecraft.world.entity.SpawnPlacements.Type.ON_GROUND,
                net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, Saltarina::puedeAparecer,
                net.minecraftforge.event.entity.SpawnPlacementRegisterEvent.Operation.REPLACE);
        evento.register(FUNGIFAGO.get(), net.minecraft.world.entity.SpawnPlacements.Type.ON_GROUND,
                net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, Fungifago::puedeAparecer,
                net.minecraftforge.event.entity.SpawnPlacementRegisterEvent.Operation.REPLACE);
    }

    private static void alAtributos(EntityAttributeCreationEvent evento) {
        evento.put(PEQUEMICO.get(), Pequemico.atributos().build());
        evento.put(FUNGIFAGO.get(), Fungifago.atributos().build());
        evento.put(SALTARINA.get(), Saltarina.atributos().build());
        evento.put(BOBODO.get(), com.lucarita.yonga.modulos.criaturas.bobodo.Bobodo.atributos().build());
        evento.put(BOBOLLUELO.get(), com.lucarita.yonga.modulos.criaturas.bobodo.Bobolluelo.atributos().build());
    }
}
