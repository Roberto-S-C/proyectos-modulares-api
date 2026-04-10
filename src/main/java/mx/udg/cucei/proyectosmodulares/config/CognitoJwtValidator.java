package mx.udg.cucei.proyectosmodulares.config;

import org.springframework.security.oauth2.core.OAuth2Error;
import org.springframework.security.oauth2.core.OAuth2TokenValidator;
import org.springframework.security.oauth2.core.OAuth2TokenValidatorResult;
import org.springframework.security.oauth2.jwt.Jwt;

public class CognitoJwtValidator
        implements OAuth2TokenValidator<Jwt> {

    @Override
    public OAuth2TokenValidatorResult validate(Jwt jwt) {

        String tokenUse = jwt.getClaimAsString("token_use");

        if (!"access".equals(tokenUse)) {
            OAuth2Error error = new OAuth2Error(
                    "invalid_token",
                    "Only Access Tokens are allowed",
                    null
            );
            return OAuth2TokenValidatorResult.failure(error);
        }

        return OAuth2TokenValidatorResult.success();
    }
}
