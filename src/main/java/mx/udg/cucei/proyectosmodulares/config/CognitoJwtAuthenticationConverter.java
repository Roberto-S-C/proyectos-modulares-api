package mx.udg.cucei.proyectosmodulares.config;

import org.springframework.core.convert.converter.Converter;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;

public class CognitoJwtAuthenticationConverter extends JwtAuthenticationConverter {

    public CognitoJwtAuthenticationConverter() {
        setJwtGrantedAuthoritiesConverter(
                new CognitoGrantedAuthoritiesConverter()
        );
    }

    /**
     * This class exists ONLY to satisfy Spring’s Converter contract.
     * It has no meaning outside of this authentication converter.
     */
    static class CognitoGrantedAuthoritiesConverter
            implements Converter<Jwt, Collection<GrantedAuthority>> {

        @Override
        public Collection<GrantedAuthority> convert(Jwt jwt) {

            Collection<GrantedAuthority> authorities = new ArrayList<>();

            List<String> groups = jwt.getClaimAsStringList("cognito:groups");
            if (groups != null) {
                authorities.addAll(
                        groups.stream()
                                .map(group ->
                                        new SimpleGrantedAuthority(group)
                                )
                                .toList()
                );
            }

            return authorities;
        }
    }
}

