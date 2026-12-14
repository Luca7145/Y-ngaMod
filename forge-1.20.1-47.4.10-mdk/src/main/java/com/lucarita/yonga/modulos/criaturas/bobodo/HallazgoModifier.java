package com.lucarita.yonga.modulos.criaturas.bobodo;

import com.google.common.base.Suppliers;
import com.lucarita.yonga.YongaMain;
import com.lucarita.yonga.modulos.Modulo;
import com.lucarita.yonga.modulos.criaturas.ModuloCriaturas;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;
import net.minecraftforge.common.loot.IGlobalLootModifier;
import net.minecraftforge.common.loot.LootModifier;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;
import org.jetbrains.annotations.NotNull;

import java.util.function.Supplier;

/**
 * El huevo de bobodo en la grava sospechosa de las ruinas: con su probabilidad, lo que sale al cepillar pasa a ser el
 * huevo (la arqueología solo da UN objeto, así que se sustituye, no se añade). Se registra siempre (su JSON siempre
 * está); solo hace algo con el módulo de criaturas activo.
 */
public class HallazgoModifier extends LootModifier {

    public static final DeferredRegister<Codec<? extends IGlobalLootModifier>> MODIFICADORES =
            DeferredRegister.create(ForgeRegistries.Keys.GLOBAL_LOOT_MODIFIER_SERIALIZERS, YongaMain.MOD_ID);

    public static final Supplier<Codec<HallazgoModifier>> CODEC = Suppliers.memoize(() ->
            RecordCodecBuilder.create(i -> codecStart(i)
                    .and(Codec.FLOAT.fieldOf("probabilidad").forGetter(m -> m.probabilidad))
                    .apply(i, HallazgoModifier::new)));

    public static final RegistryObject<Codec<HallazgoModifier>> HUEVO_BOBODO = MODIFICADORES.register("huevo_bobodo", CODEC);

    private final float probabilidad;

    public HallazgoModifier(LootItemCondition[] condiciones, float probabilidad) {
        super(condiciones);
        this.probabilidad = probabilidad;
    }

    public static void registrar(IEventBus bus) {
        MODIFICADORES.register(bus);
    }

    @Override
    protected @NotNull ObjectArrayList<ItemStack> doApply(ObjectArrayList<ItemStack> generado, LootContext contexto) {
        if (!Modulo.CRIATURAS.activo() || contexto.getRandom().nextFloat() >= probabilidad) return generado;
        generado.clear();
        generado.add(new ItemStack(ModuloCriaturas.HUEVO_BOBODO.get()));
        return generado;
    }

    @Override
    public Codec<? extends IGlobalLootModifier> codec() {
        return CODEC.get();
    }
}
