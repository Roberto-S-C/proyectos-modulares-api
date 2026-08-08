package mx.udg.cucei.proyectosmodulares.enums;

import com.fasterxml.jackson.annotation.JsonCreator;
import mx.udg.cucei.proyectosmodulares.exception.BadRequestException;

public enum MimeTypeCheckStatus {
    PASADO, FALLIDO;

    @JsonCreator
    public static MimeTypeCheckStatus fromString(String value) {
        if (value == null) {
            return null;
        }
        for (MimeTypeCheckStatus status : MimeTypeCheckStatus.values()) {
            if (status.name().equalsIgnoreCase(value)) {
                return status;
            }
        }
        throw new BadRequestException("Invalid file mime type check status: " + value);
    }
}
