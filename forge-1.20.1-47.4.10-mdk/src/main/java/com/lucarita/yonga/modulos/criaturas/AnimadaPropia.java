package com.lucarita.yonga.modulos.criaturas;

import org.jetbrains.annotations.Nullable;

/**
 * Una criatura que a veces quiere otra animación de base en lugar de "walk"/"idle" (sentada, saltando, cargando un
 * salto...) o que cambia de textura (p. ej. con silla de montar). Todo en el cliente.
 */
public interface AnimadaPropia {

    /** El nombre de la animación de Blockbench que toca ahora, o null para la normal (andar o quieta). */
    @Nullable
    default String animacionBase(float parcial) {
        return null;
    }

    /** Sufijo de la textura ("silla" -> NOMBRE_silla.png), o null para la normal. */
    @Nullable
    default String variante() {
        return null;
    }
}
