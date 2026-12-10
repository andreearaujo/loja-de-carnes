package br.com.carnes.service;

import java.time.Instant;
import java.util.Set;

import br.com.carnes.Usuario;
import br.com.carnes.dto.TokenResponse;
import io.smallrye.jwt.build.Jwt;
import jakarta.enterprise.context.ApplicationScoped;

@ApplicationScoped
public class JwtTokenService {

    private static final long TOKEN_LIFETIME_SECONDS = 900;

    public TokenResponse emitir(Usuario usuario) {
        Instant expiracao = Instant.now().plusSeconds(TOKEN_LIFETIME_SECONDS);
        String token = Jwt.issuer("lojacarnes-api")
                .subject(usuario.id.toString())
                .upn(usuario.email)
                .groups(Set.of(usuario.perfil))
                .expiresAt(expiracao)
                .sign();
        return new TokenResponse(token, "Bearer", expiracao, usuario.perfil);
    }
}
