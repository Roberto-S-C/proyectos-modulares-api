package mx.udg.cucei.proyectosmodulares.enums;

import com.fasterxml.jackson.annotation.JsonCreator;
import mx.udg.cucei.proyectosmodulares.exception.BadRequestException;

public enum ProjectFileStatus {
    FALTANTE,
    CARGANDO,
    FALLIDO,
    REVISION,
    APROVADO,
    RECHAZADO;

    @JsonCreator
    public static ProjectFileStatus fromString(String value) {
        if (value == null) {
            return null;
        }
        for (ProjectFileStatus status : ProjectFileStatus.values()) {
            if (status.name().equalsIgnoreCase(value)) {
                return status;
            }
        }
        throw new BadRequestException("Invalid file status: " + value);
    }
}
