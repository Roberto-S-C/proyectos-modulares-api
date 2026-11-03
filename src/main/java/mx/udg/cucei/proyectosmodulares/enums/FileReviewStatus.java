package mx.udg.cucei.proyectosmodulares.enums;

import com.fasterxml.jackson.annotation.JsonCreator;
import mx.udg.cucei.proyectosmodulares.exception.BadRequestException;

public enum FileReviewStatus {
    APROBADO,
    RECHAZADO;

    @JsonCreator
    public static FileReviewStatus fromString(String value) {
        if (value == null) {
            return null;
        }
        for (FileReviewStatus status : FileReviewStatus.values()) {
            if (status.name().equalsIgnoreCase(value)) {
                return status;
            }
        }
        throw new BadRequestException("Invalid project status: " + value);
    }
}
