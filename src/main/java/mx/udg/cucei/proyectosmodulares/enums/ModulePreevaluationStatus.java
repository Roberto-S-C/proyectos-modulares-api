package mx.udg.cucei.proyectosmodulares.enums;

import com.fasterxml.jackson.annotation.JsonCreator;
import mx.udg.cucei.proyectosmodulares.exception.BadRequestException;

public enum ModulePreevaluationStatus {

    PRESENTE,
    AUSENTE;

    @JsonCreator
    public static ModulePreevaluationStatus fromString(String value) {
        if (value == null) {
            return null;
        }
        for (ModulePreevaluationStatus status : ModulePreevaluationStatus.values()) {
            if (status.name().equalsIgnoreCase(value)) {
                return status;
            }
        }
        throw new BadRequestException("Invalid module preevaluation status: " + value);
    }
}
