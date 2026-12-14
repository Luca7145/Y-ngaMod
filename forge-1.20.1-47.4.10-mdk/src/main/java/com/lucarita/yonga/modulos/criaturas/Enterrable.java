package com.lucarita.yonga.modulos.criaturas;

/** Una criatura que puede estar metida en la tierra: el renderer la dibuja hundida tanto como diga. */
public interface Enterrable {

    /** De 0 (fuera del todo) a 1 (enterrada, solo asoma lo de arriba). */
    float hundimiento(float parcial);
}
