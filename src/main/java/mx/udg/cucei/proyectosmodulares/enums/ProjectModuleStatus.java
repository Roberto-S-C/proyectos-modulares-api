package mx.udg.cucei.proyectosmodulares.enums;

import com.fasterxml.jackson.annotation.JsonCreator;
import mx.udg.cucei.proyectosmodulares.exception.BadRequestException;

public enum ProjectModuleStatus {
    APROVADO,
    RECHAZADO,
    REVISION;

    @JsonCreator
    public static ProjectModuleStatus fromString(String value) {
        if (value == null) {
            return null;
        }
        for (ProjectModuleStatus status : ProjectModuleStatus.values()) {
            if (status.name().equalsIgnoreCase(value)) {
                return status;
            }
        }
        throw new BadRequestException("Invalid project module status: " + value);
    }
}
