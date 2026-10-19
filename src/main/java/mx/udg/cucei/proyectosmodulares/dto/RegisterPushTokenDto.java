package mx.udg.cucei.proyectosmodulares.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record RegisterPushTokenDto(
        @NotBlank
        @Size(max = 255)
        @Pattern(regexp = "^Expo(nent)?PushToken\\[[^\\]]+\\]$", message = "Token must be an Expo push token")
        String token
) {}
