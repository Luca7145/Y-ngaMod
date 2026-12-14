package com.lucarita.yonga.modulos.criaturas;

/** Una criatura con animación de ataque ("attack"): el renderer la pone mientras esto no sea negativo. */
public interface Atacante {

    /** Segundos desde que empezó el ataque, o -1 si no está atacando. */
    float segundosAtaque(float parcial);
}
