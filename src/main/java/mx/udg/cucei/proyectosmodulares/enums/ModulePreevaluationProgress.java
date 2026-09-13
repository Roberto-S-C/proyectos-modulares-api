package mx.udg.cucei.proyectosmodulares.enums;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;
import mx.udg.cucei.proyectosmodulares.exception.BadRequestException;

public enum ModulePreevaluationProgress {

    MINUS_FIFTY("-50%"),
    SIXTY("60%"),
    SEVENTY("70%"),
    EIGHTY("80%"),
    NINETY("90%"),
    ONE_HUNDRED("100%");

    private final String label;

    ModulePreevaluationProgress(String label) {
        this.label = label;
    }

    @JsonValue
    public String getLabel() {
        return label;
    }

    @JsonCreator
    public static ModulePreevaluationProgress fromString(String value) {
        if (value == null) {
            return null;
        }
        for (ModulePreevaluationProgress score : ModulePreevaluationProgress.values()) {
            if (score.name().equalsIgnoreCase(value) || score.label.equalsIgnoreCase(value)) {
                return score;
            }
        }
        throw new BadRequestException("Invalid module preevaluation score: " + value);
    }
}
