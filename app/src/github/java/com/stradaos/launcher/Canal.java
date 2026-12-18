package com.stradaos.launcher;

/**
 * Versión de GitHub (también F-Droid): se actualiza sola desde GitHub, tiene Ko-fi/Sponsors y desbloquea los temas
 * de pago con el código de la donación. La de Google Play usa src/play/java/…/Canal.java (se compila con -Pplay).
 * PLAY es una constante: el compilador quita el código del otro canal.
 */
final class Canal {
    private Canal() { }

    static final boolean PLAY = false;

    /** Solo temas gratuitos (los de pago del proyecto original no se ofrecen). Solo en la versión de Play de este fork. */
    /** Versión personal (no se distribuye): todos los temas desbloqueados, sin avisos de actualización ni de donación. */
    static final boolean PERSONAL = true;

    static final boolean SOLO_LIBRES = false;
}
