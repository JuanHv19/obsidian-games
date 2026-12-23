package com.obsidiangames.service;

import com.nimbusds.jose.jwk.source.ImmutableSecret;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.security.SecureRandom;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Base64;
import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseCookie;
import org.springframework.security.core.Authentication;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.*;
import org.springframework.stereotype.Service;

@Service
public class JwtService {
    public static final String COOKIE = "OBSIDIAN_TOKEN";
    private static final String EMISOR = "obsidian-games";
    private final JwtEncoder encoder;
    private final JwtDecoder decoder;
    private final long minutos;

    public JwtService(@Value("${app.jwt.secret:}") String secreto,
                      @Value("${app.jwt.expiration-minutes:30}") long minutos) {
        byte[] bytes;
        if (secreto.isBlank()) {
            bytes = new byte[32];
            new SecureRandom().nextBytes(bytes);
        } else {
            bytes = Base64.getDecoder().decode(secreto);
        }
        if (bytes.length < 32 || minutos < 1) {
            throw new IllegalArgumentException("Configura una clave JWT de al menos 32 bytes y una duración positiva");
        }
        SecretKey clave = new SecretKeySpec(bytes, "HmacSHA256");
        this.encoder = new NimbusJwtEncoder(new ImmutableSecret<>(clave));
        NimbusJwtDecoder verificador = NimbusJwtDecoder.withSecretKey(clave)
                .macAlgorithm(MacAlgorithm.HS256).build();
        verificador.setJwtValidator(JwtValidators.createDefaultWithIssuer(EMISOR));
        this.decoder = verificador;
        this.minutos = minutos;
    }

    public Jwt crear(Authentication autenticacion) {
        Instant ahora = Instant.now();
        String rol = autenticacion.getAuthorities().stream()
                .map(a -> a.getAuthority()).filter(a -> a.startsWith("ROLE_"))
                .map(a -> a.substring(5)).findFirst().orElseThrow();
        JwtClaimsSet datos = JwtClaimsSet.builder().issuer(EMISOR)
                .subject(autenticacion.getName()).issuedAt(ahora).notBefore(ahora)
                .expiresAt(ahora.plus(minutos, ChronoUnit.MINUTES)).claim("rol", rol).build();
        JwsHeader encabezado = JwsHeader.with(MacAlgorithm.HS256).build();
        return encoder.encode(JwtEncoderParameters.from(encabezado, datos));
    }

    public Jwt validar(String token) {
        Jwt jwt = decoder.decode(token);
        if (jwt.getSubject() == null || jwt.getSubject().isBlank() || jwt.getExpiresAt() == null
                || !("ADMIN".equals(jwt.getClaimAsString("rol")) || "CLIENTE".equals(jwt.getClaimAsString("rol")))) {
            throw new JwtException("El token no contiene los datos requeridos");
        }
        return jwt;
    }

    public void guardarCookie(HttpServletRequest request, HttpServletResponse response, String token) {
        ResponseCookie cookie = ResponseCookie.from(COOKIE, token).httpOnly(true)
                .secure(request.isSecure()).sameSite("Lax").path("/").build();
        response.addHeader(HttpHeaders.SET_COOKIE, cookie.toString());
    }

    public void borrarCookie(HttpServletRequest request, HttpServletResponse response) {
        ResponseCookie cookie = ResponseCookie.from(COOKIE, "").httpOnly(true)
                .secure(request.isSecure()).sameSite("Lax").path("/").maxAge(0).build();
        response.addHeader(HttpHeaders.SET_COOKIE, cookie.toString());
    }
}
