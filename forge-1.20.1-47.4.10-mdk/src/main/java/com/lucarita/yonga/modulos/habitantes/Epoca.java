package com.lucarita.yonga.modulos.habitantes;

/**
 * Las seis épocas de los habitantes. Cada una tendrá su ropa, peinados, oficios y aldeas.
 * Fase 7: cada una con sus 20 ropas, peinados, barbas, complementos y rasgos de cara por sexo (ver Catalogo);
 * las que aún no están dibujadas se ven como la medieval.
 */
public enum Epoca {
    PREHISTORICA("prehistorica"),
    ANTIGUA("antigua"),
    MEDIEVAL("medieval"),
    MODERNA("moderna"),
    INDUSTRIAL("industrial"),
    CONTEMPORANEA("contemporanea");

    private final String id;

    Epoca(String id) {
        this.id = id;
    }

    public String id() {
        return id;
    }

    /** El cargo del líder de la aldea en esta época, con artículo: "la jefa del clan", "el alcalde"… */
    public String lider(boolean mujer) {
        return switch (this) {
            case PREHISTORICA -> mujer ? "la jefa del clan" : "el jefe del clan";
            case ANTIGUA -> mujer ? "la magistrada" : "el magistrado";
            case MEDIEVAL -> mujer ? "la alcaldesa" : "el alcalde";
            case MODERNA -> mujer ? "la corregidora" : "el corregidor";
            case INDUSTRIAL -> mujer ? "la alcaldesa" : "el alcalde";
            case CONTEMPORANEA -> mujer ? "la alcaldesa" : "el alcalde";
        };
    }

    /** El que guarda la aldea en esta época, con artículo: "la guerrera", "el guardia", "el policía"… */
    public String guardia(boolean mujer) {
        return switch (this) {
            case PREHISTORICA -> mujer ? "la guerrera" : "el guerrero";
            case ANTIGUA -> mujer ? "la vigilante" : "el vigilante";
            case MEDIEVAL -> mujer ? "la guardia" : "el guardia";
            case MODERNA -> mujer ? "la alguacila" : "el alguacil";
            case INDUSTRIAL -> mujer ? "la guardia" : "el guardia";
            case CONTEMPORANEA -> mujer ? "la policía" : "el policía";
        };
    }

    /** Sin artículo ("jefa del clan"). */
    public static String sinArticulo(String cargo) {
        return cargo.startsWith("el ") ? cargo.substring(3) : cargo.startsWith("la ") ? cargo.substring(3) : cargo;
    }

    /** ¿Tiene ya sus texturas? (ver Catalogo, que genera el dibujante) */
    public boolean dibujada() {
        return Catalogo.DIBUJADA[this.ordinal()];
    }

    public static Epoca de(int indice) {
        Epoca[] todas = values();
        return indice >= 0 && indice < todas.length ? todas[indice] : MEDIEVAL;
    }
}
