package com.lucarita.yonga.modulos.armas;

import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.AbstractSkeleton;
import net.minecraft.world.entity.monster.Drowned;
import net.minecraft.world.entity.monster.Vindicator;
import net.minecraft.world.entity.monster.WitherSkeleton;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.entity.monster.piglin.PiglinBrute;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.util.RandomSource;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.event.entity.living.LivingDropsEvent;
import net.minecraftforge.registries.RegistryObject;

import java.util.List;

/**
 * Algunos zombis (también los husk, los aldeanos zombi y los piglins zombificados), esqueletos wither,
 * vindicadores y piglins brutos aparecen con un arma del herrero en la mano: puñal, gladio, katana, maza...
 * Las más comunes son las de rango bajo; las de maestro, muy raras.
 *
 * NUNCA se sueltan: ni al morir (con o sin botín), ni al coger otra cosa del suelo, ni al convertirse (un zombi que se
 * ahoga y se vuelve ahogado se la lleva consigo, pero tampoco la suelta). Para estar seguros del todo, el arma va
 * marcada y cualquier objeto marcado que intente aparecer en el mundo se borra.
 */
public final class ArmasEnMobs {

    private ArmasEnMobs() {}

    /** Marca de las armas de los mobs (dentro del NBT del objeto). */
    public static final String MARCA = "YongaArmaDeMob";

    /** Probabilidad de que un mob de los que pueden la lleve, según la dificultad. */
    private static float probabilidad(Difficulty dificultad) {
        return switch (dificultad) {
            case EASY -> 0.03f;
            case NORMAL -> 0.05f;
            case HARD -> 0.09f;
            default -> 0f;
        };
    }

    private record Opcion(RegistryObject<Item> arma, int peso) {}

    private static final List<Opcion> ARMAS = List.of(
            new Opcion(ModuloArmas.PUNAL, 30), new Opcion(ModuloArmas.GLADIO, 22),
            new Opcion(ModuloArmas.ALABARDA, 8), new Opcion(ModuloArmas.LANZA, 8), new Opcion(ModuloArmas.MARTILLO_GUERRA, 8),
            new Opcion(ModuloArmas.FALCATA, 5), new Opcion(ModuloArmas.MAZA, 5), new Opcion(ModuloArmas.KATANA, 5),
            new Opcion(ModuloArmas.ROPERA, 2), new Opcion(ModuloArmas.ESPADA_CABALLERESCA, 2), new Opcion(ModuloArmas.MANDOBLE, 2));

    /** Los que pueden llevarla: luchan cuerpo a cuerpo (los esqueletos normales no, que van con arco). */
    private static boolean puede(Entity e) {
        if (e instanceof Drowned) return false;                     // los ahogados van con tridente
        if (e instanceof AbstractSkeleton) return e instanceof WitherSkeleton;
        return e instanceof Zombie || e instanceof Vindicator || e instanceof PiglinBrute;
    }

    /** Al aparecer un mob nuevo (no al cargarse de disco): a veces, un arma del herrero. */
    public static void alAparecer(EntityJoinLevelEvent evento) {
        Entity e = evento.getEntity();
        if (evento.getLevel().isClientSide()) return;
        if (e instanceof ItemEntity objeto) {
            if (marcada(objeto.getItem())) evento.setCanceled(true);      // un arma de mob en el suelo: fuera
            return;
        }
        if (evento.loadedFromDisk() || !(e instanceof Mob mob) || !puede(mob) || mob.isBaby()) return;
        RandomSource azar = mob.getRandom();
        if (azar.nextFloat() >= probabilidad(evento.getLevel().getDifficulty())) return;
        ItemStack arma = new ItemStack(elegir(azar));
        arma.getOrCreateTag().putBoolean(MARCA, true);
        arma.setDamageValue(azar.nextInt(Math.max(1, arma.getMaxDamage() / 2)));   // usada, como las de los mobs
        mob.setItemSlot(EquipmentSlot.MAINHAND, arma);
        mob.setDropChance(EquipmentSlot.MAINHAND, 0f);
    }

    private static Item elegir(RandomSource azar) {
        int total = 0;
        for (Opcion o : ARMAS) total += o.peso();
        int n = azar.nextInt(total);
        for (Opcion o : ARMAS) {
            n -= o.peso();
            if (n < 0) return o.arma().get();
        }
        return ModuloArmas.PUNAL.get();
    }

    public static boolean marcada(ItemStack objeto) {
        return !objeto.isEmpty() && objeto.hasTag() && objeto.getTag().getBoolean(MARCA);
    }

    /** Por si algún otro mod o mecánica intenta soltarla al morir. */
    public static void alSoltar(LivingDropsEvent evento) {
        evento.getDrops().removeIf(objeto -> marcada(objeto.getItem()));
    }
}
