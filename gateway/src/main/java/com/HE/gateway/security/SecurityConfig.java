package com.HE.gateway.security;

import java.nio.charset.StandardCharsets;
import java.text.ParseException;

import javax.crypto.spec.SecretKeySpec;

import com.nimbusds.jose.JWSAlgorithm;
import com.nimbusds.jwt.JWTParser;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.reactive.EnableWebFluxSecurity;
import org.springframework.security.config.web.server.ServerHttpSecurity;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.BadJwtException;
import org.springframework.security.oauth2.jwt.JwtValidators;
import org.springframework.security.oauth2.jwt.NimbusReactiveJwtDecoder;
import org.springframework.security.oauth2.jwt.ReactiveJwtDecoder;
import org.springframework.security.web.server.SecurityWebFilterChain;
import reactor.core.publisher.Mono;

/**
 * Contrôle d'accès à l'entrée de la plateforme : toute requête vers un service métier doit porter un jeton
 * valide. Les services ne publient aucun port, la passerelle est donc le seul chemin pour les joindre.
 *
 * <p>Deux émetteurs sont acceptés pendant la migration :
 * <ul>
 *   <li>Keycloak (RS256) : l'identité de référence, signature vérifiée avec les clés publiques du realm ;</li>
 *   <li>l'ancien login du service Users (HS256), <b>déprécié</b> : accepté seulement si JWT_SECRET est fourni,
 *       et chaque usage est journalisé pour mesurer la migration avant de le retirer.</li>
 * </ul>
 * Le décodeur est choisi selon l'algorithme annoncé, mais chacun n'accepte QUE le sien : un jeton qui
 * prétendrait être HS256 signé avec la clé publique de Keycloak (confusion d'algorithmes) est rejeté.
 */
@Configuration
@EnableWebFluxSecurity
public class SecurityConfig {

    private static final Logger log = LoggerFactory.getLogger(SecurityConfig.class);

    @Bean
    SecurityWebFilterChain securityWebFilterChain(ServerHttpSecurity http, ReactiveJwtDecoder jwtDecoder) {
        return http
                // API sans session ni cookie d'authentification : le jeton voyage dans l'en-tête Authorization,
                // un site tiers ne peut donc pas le faire envoyer à notre insu (pas de CSRF possible).
                .csrf(ServerHttpSecurity.CsrfSpec::disable)
                .httpBasic(ServerHttpSecurity.HttpBasicSpec::disable)
                .formLogin(ServerHttpSecurity.FormLoginSpec::disable)
                .authorizeExchange(exchange -> exchange
                        .pathMatchers(HttpMethod.OPTIONS).permitAll()
                        // Connexion, inscription, mot de passe oublié de l'ancien login (déprécié).
                        .pathMatchers("/auth/**").permitAll()
                        // Appelé par le prestataire de paiement, qui n'a pas de jeton utilisateur.
                        .pathMatchers("/api/payments/webhook").permitAll()
                        // WebSocket : le navigateur ne peut pas y joindre d'en-tête ; le service de collaboration
                        // authentifie le jeton dans la trame STOMP CONNECT.
                        .pathMatchers("/ws").permitAll()
                        .pathMatchers("/actuator/health/**").permitAll()
                        .anyExchange().authenticated())
                .oauth2ResourceServer(oauth2 -> oauth2.jwt(jwt -> jwt.jwtDecoder(jwtDecoder)))
                .build();
    }

    @Bean
    ReactiveJwtDecoder jwtDecoder(
            @Value("${security.keycloak.issuer-uri}") String issuer,
            @Value("${security.keycloak.jwk-set-uri}") String jwkSetUri,
            @Value("${security.legacy-jwt.secret:}") String legacySecret) {
        NimbusReactiveJwtDecoder keycloak = NimbusReactiveJwtDecoder.withJwkSetUri(jwkSetUri).build();
        keycloak.setJwtValidator(JwtValidators.createDefaultWithIssuer(issuer));

        ReactiveJwtDecoder legacy = legacyDecoder(legacySecret);
        return token -> {
            JWSAlgorithm algorithm;
            try {
                algorithm = (JWSAlgorithm) JWTParser.parse(token).getHeader().getAlgorithm();
            } catch (ParseException | ClassCastException e) {
                return Mono.error(new BadJwtException("Jeton illisible"));
            }
            if (JWSAlgorithm.HS256.equals(algorithm)) {
                return legacy.decode(token).doOnNext(jwt -> log.warn(
                        "Jeton de l'ancien login (HS256, déprécié) accepté : migrer ce client vers Keycloak"));
            }
            return keycloak.decode(token);
        };
    }

    private static ReactiveJwtDecoder legacyDecoder(String secret) {
        if (secret == null || secret.isBlank()) {
            return token -> Mono.error(new BadJwtException("Ancien login désactivé : utiliser Keycloak"));
        }
        SecretKeySpec key = new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), "HmacSHA256");
        return NimbusReactiveJwtDecoder.withSecretKey(key).macAlgorithm(MacAlgorithm.HS256).build();
    }
}
