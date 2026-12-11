package edu.uio.concesionaria.importacion.model;

public enum EstadoImportacion {
    EN_COLA,
    PROCESANDO,
    COMPLETADA,
    COMPLETADA_CON_ERRORES,
    FALLIDA;

    public boolean terminada() {
        return this == COMPLETADA || this == COMPLETADA_CON_ERRORES || this == FALLIDA;
    }
}
