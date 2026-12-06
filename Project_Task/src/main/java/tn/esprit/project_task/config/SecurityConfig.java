package tn.esprit.project_task.config;

import java.text.ParseException;

import com.nimbusds.jose.JWSAlgorithm;
import com.nimbusds.jwt.JWTParser;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtValidators;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.oauth2.server.resource.web.BearerTokenResolver;
import org.springframework.security.oauth2.server.resource.web.DefaultBearerTokenResolver;
import org.springframework.security.web.SecurityFilterChain;

/**
 * L'accès est contrôlé à la passerelle (jeton obligatoire). Ici, on lit l'identité Keycloak de l'appelant
 * pour savoir qui crée un projet et qui en est propriétaire ; signature et émetteur sont revérifiés
 * (le service ne fait pas confiance au réseau).
 */
@Configuration
public class SecurityConfig {

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http, JwtDecoder keycloakJwtDecoder) throws Exception {
        http
                .csrf(csrf -> csrf.disable()) // API sans cookie d'authentification : jeton Bearer
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers("/**").permitAll()
                )
                .oauth2ResourceServer(oauth2 -> oauth2
                        .bearerTokenResolver(keycloakTokensOnly())
                        .jwt(jwt -> jwt.decoder(keycloakJwtDecoder)))
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS));

        return http.build();
    }

    @Bean
    public JwtDecoder keycloakJwtDecoder(
            @Value("${security.keycloak.issuer-uri}") String issuer,
            @Value("${security.keycloak.jwk-set-uri}") String jwkSetUri) {
        NimbusJwtDecoder decoder = NimbusJwtDecoder.withJwkSetUri(jwkSetUri).build();
        decoder.setJwtValidator(JwtValidators.createDefaultWithIssuer(issuer));
        return decoder;
    }

    /**
     * Les jetons HS256 de l'ancien login (déprécié) sont ignorés ici : la passerelle les a déjà vérifiés, et
     * ils ne portent pas d'identité commune. Les lire avec le décodeur Keycloak donnerait un 401 à tort.
     */
    private static BearerTokenResolver keycloakTokensOnly() {
        DefaultBearerTokenResolver resolver = new DefaultBearerTokenResolver();
        return request -> {
            String token = resolver.resolve(request);
            if (token == null) {
                return null;
            }
            try {
                return JWSAlgorithm.HS256.equals(JWTParser.parse(token).getHeader().getAlgorithm()) ? null : token;
            } catch (ParseException e) {
                return token; // illisible : le décodeur le rejettera avec un 401 explicite
            }
        };
    }
}
