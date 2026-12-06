package tn.esprit.user_strategicpartership.security;

import io.jsonwebtoken.*;
import io.jsonwebtoken.security.Keys;
import org.springframework.stereotype.Component;

import java.security.Key;
import java.util.Date;
import java.util.function.Function;

@Component
public class JwtUtil {
  /** Clé HS256 de l'ancien login (déprécié au profit de Keycloak) : vient de l'environnement, jamais du code. */
  public JwtUtil(@org.springframework.beans.factory.annotation.Value("${jwt.secret}") String secretKey) {
    if (secretKey.getBytes(java.nio.charset.StandardCharsets.UTF_8).length < 32) {
      throw new IllegalStateException("jwt.secret doit faire au moins 32 octets");
    }
    this.secretKey = secretKey;
  }

  private final String secretKey;
  private static final long EXPIRATION_TIME = 86400000; // 1 day in milliseconds
  private static final long PASSWORD_RESET_EXPIRATION = 15 * 60 * 1000;

  private Key getSigningKey() {
    return Keys.hmacShaKeyFor(secretKey.getBytes(java.nio.charset.StandardCharsets.UTF_8));
  }

  public String generateToken(String email) {
    return Jwts.builder()
        .setSubject(email)
        .setIssuedAt(new Date())
        .setExpiration(new Date(System.currentTimeMillis() + EXPIRATION_TIME))
        .signWith(getSigningKey(), SignatureAlgorithm.HS256)
        .compact();
  }

  //public String extractUsername(String token) {
  //  return extractClaim(token, Claims::getSubject);
 // }
  public String extractUsername(String token) throws ExpiredJwtException {
    return Jwts.parserBuilder()
        .setSigningKey(getSigningKey())
        .build()
        .parseClaimsJws(token)
        .getBody()
        .getSubject();
  }
  public <T> T extractClaim(String token, Function<Claims, T> claimsResolver) {
    final Claims claims = extractAllClaims(token);
    return claimsResolver.apply(claims);
  }

  private Claims extractAllClaims(String token) {
    return Jwts.parserBuilder()
        .setSigningKey(getSigningKey())
        .build()
        .parseClaimsJws(token)
        .getBody();
  }

  public boolean validateToken(String token, String email) {
    return (extractUsername(token).equals(email) && !isTokenExpired(token));
  }

  private boolean isTokenExpired(String token) {
    return extractClaim(token, Claims::getExpiration).before(new Date());
  }
  public String generatePasswordResetToken(String email) {
    return Jwts.builder()
        .setSubject(email)
        .setIssuedAt(new Date())
        .setExpiration(new Date(System.currentTimeMillis() + PASSWORD_RESET_EXPIRATION))
        .signWith(getSigningKey(), SignatureAlgorithm.HS256)
        .compact();
  }

//  public String generatePasswordResetToken(String email) {
//    return Jwts.builder()
//        .setSubject(email)
//        .setExpiration(new Date(System.currentTimeMillis() + 60 * 60 * 1000)) // 15 minutes validity
//        .signWith(getSigningKey(), SignatureAlgorithm.HS512)  // use your existing secret key
//        .compact();
//  }

}
