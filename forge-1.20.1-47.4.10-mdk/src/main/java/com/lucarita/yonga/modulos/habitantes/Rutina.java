package com.lucarita.yonga.modulos.habitantes;

import net.minecraft.world.level.Level;

/**
 * El horario de un habitante (hora del día de Minecraft: 0 = 6:00, 6000 = 12:00, 12000 = 18:00, 18000 = 0:00):
 *
 *   6:00 - 7:00    en casa: se levanta y anda por casa (CasaGoal)
 *   7:00 - 13:00   trabaja en su puesto (TrabajarGoal); los niños y los parados pasean (PasearGoal)
 *   13:00 - 14:00  vuelve a casa a comer (CasaGoal)
 *   14:00 - 16:30  trabaja otra vez
 *   16:30 - 19:00  tarde libre: la plaza, junto a la campana, o la taberna (los mayores, unos días sí y otros no)
 *                  (CharlaGoal)
 *   19:00 - 22:00  en casa: enciende las luces (velas, lámparas, braseros, la hoguera…), se sienta en las sillas y
 *                  los sofás y anda por casa (CasaGoal)
 *   22:00 - 6:00   duerme en su cama (DormirGoal); al acostarse apaga las luces. Los guardias no: hacen la guardia.
 */
public final class Rutina {

    private Rutina() {}

    public static long hora(Level nivel) {
        return nivel.getDayTime() % 24000L;
    }

    public static boolean trabajo(Level nivel) {
        long h = hora(nivel);
        return (h >= 1000 && h < 7000) || (h >= 8000 && h < 10500);
    }

    /** Tarde libre: plaza o taberna. */
    public static boolean charla(Level nivel) {
        long h = hora(nivel);
        return h >= 10500 && h < 13000;
    }

    /** En casa: al levantarse, a la hora de comer y por la noche antes de acostarse. */
    public static boolean casa(Level nivel) {
        long h = hora(nivel);
        return h < 1000 || (h >= 7000 && h < 8000) || (h >= 13000 && h < 16000);
    }

    /** La parte de la noche en casa (antes de dormir): es cuando se encienden las luces. */
    public static boolean nocheEnCasa(Level nivel) {
        long h = hora(nivel);
        return h >= 13000 && h < 16000;
    }

    /** Hora de dormir. */
    public static boolean noche(Level nivel) {
        return hora(nivel) >= 16000;
    }

    /** (Antes era la media hora de volver a casa; ahora lo hace CasaGoal.) */
    public static boolean vueltaACasa(Level nivel) {
        return false;
    }
}
