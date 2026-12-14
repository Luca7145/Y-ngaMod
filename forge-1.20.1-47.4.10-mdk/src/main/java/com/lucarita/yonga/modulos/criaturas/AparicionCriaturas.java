package com.lucarita.yonga.modulos.criaturas;

import com.lucarita.yonga.YongaMain;
import com.lucarita.yonga.modulos.Modulo;
import com.mojang.serialization.Codec;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.MobSpawnSettings;
import net.minecraftforge.common.world.BiomeModifier;
import net.minecraftforge.common.world.ModifiableBiomeInfo;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

/**
 * Dónde aparecen las criaturas (data/yonga/forge/biome_modifier/criaturas.json). En código, como los mobs de fe,
 * para que con el módulo apagado no se apunte a mobs que no existen; el tipo se registra siempre.
 *
 * Pequemicos: en la etiqueta yonga:tiene_pequemicos (bosque oscuro e islas champiñón), en grupos de 3 a 6.
 * Fungífagos: en yonga:tiene_fungifagos (bosque oscuro), solos o en pareja.
 * Saltarinas: en yonga:tiene_saltarinas (montañas, también nevadas; junglas; praderas), de una en una.
 */
public final class AparicionCriaturas implements BiomeModifier {

    private static final int PESO_PEQUEMICOS = 12, GRUPO_MIN = 3, GRUPO_MAX = 6;
    private static final int PESO_FUNGIFAGOS = 3;      // solos o de dos en dos
    private static final int PESO_SALTARINAS = 4;      // de una en una
    public static final TagKey<Biome> SALTARINAS = TagKey.create(Registries.BIOME,
            new ResourceLocation(YongaMain.MOD_ID, "tiene_saltarinas"));
    public static final TagKey<Biome> FUNGIFAGOS = TagKey.create(Registries.BIOME,
            new ResourceLocation(YongaMain.MOD_ID, "tiene_fungifagos"));
    public static final TagKey<Biome> PEQUEMICOS = TagKey.create(Registries.BIOME,
            new ResourceLocation(YongaMain.MOD_ID, "tiene_pequemicos"));

    public static final AparicionCriaturas INSTANCIA = new AparicionCriaturas();
    public static final DeferredRegister<Codec<? extends BiomeModifier>> TIPOS =
            DeferredRegister.create(ForgeRegistries.Keys.BIOME_MODIFIER_SERIALIZERS, YongaMain.MOD_ID);
    public static final RegistryObject<Codec<AparicionCriaturas>> CODEC = TIPOS.register("criaturas",
            () -> Codec.unit(INSTANCIA));

    private AparicionCriaturas() {}

    public static void registrar(IEventBus bus) {
        TIPOS.register(bus);
    }

    @Override
    public void modify(Holder<Biome> bioma, Phase fase, ModifiableBiomeInfo.BiomeInfo.Builder constructor) {
        if (fase != Phase.ADD || !Modulo.CRIATURAS.activo()) return;
        if (bioma.is(PEQUEMICOS)) {
            constructor.getMobSpawnSettings().addSpawn(MobCategory.CREATURE,
                    new MobSpawnSettings.SpawnerData(ModuloCriaturas.PEQUEMICO.get(), PESO_PEQUEMICOS, GRUPO_MIN, GRUPO_MAX));
        }
        if (bioma.is(FUNGIFAGOS)) {
            constructor.getMobSpawnSettings().addSpawn(MobCategory.CREATURE,
                    new MobSpawnSettings.SpawnerData(ModuloCriaturas.FUNGIFAGO.get(), PESO_FUNGIFAGOS, 1, 2));
        }
        if (bioma.is(SALTARINAS)) {
            constructor.getMobSpawnSettings().addSpawn(MobCategory.CREATURE,
                    new MobSpawnSettings.SpawnerData(ModuloCriaturas.SALTARINA.get(), PESO_SALTARINAS, 1, 1));
        }
    }

    @Override
    public Codec<? extends BiomeModifier> codec() {
        return CODEC.get();
    }
}
