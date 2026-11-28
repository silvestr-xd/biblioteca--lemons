package bo.edu.biblioteca.security.jwt;

import bo.edu.biblioteca.dto.response.AuthResponse;
import com.nimbusds.jose.jwk.source.ImmutableSecret;
import java.io.IOException;
import java.nio.file.*;
import java.security.SecureRandom;
import java.sql.Timestamp;
import java.time.*;
import java.util.*;
import javax.crypto.spec.SecretKeySpec;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.oauth2.core.DelegatingOAuth2TokenValidator;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class JwtTokens {
    private static final String ISSUER = "biblioteca-lemons";
    private final JdbcTemplate db;
    private final NimbusJwtEncoder encoder;
    private final NimbusJwtDecoder decoder;
    private final Duration lifetime;



    public JwtTokens(JdbcTemplate db,
            @Value("${BIBLIOTECA_JWT_SECRET:}") String configuredSecret,
            @Value("${BIBLIOTECA_JWT_KEY_FILE:.local/jwt.key}") String keyFile,
            @Value("${BIBLIOTECA_JWT_MINUTES:30}") long minutes) throws IOException {
        this.db = db;
        if (minutes < 1 || minutes > 120) throw new IllegalArgumentException("JWT: duración permitida de 1 a 120 minutos");
        lifetime = Duration.ofMinutes(minutes);
        String encoded = configuredSecret;
        if (encoded.isBlank()) {
            Path path = Path.of(keyFile).toAbsolutePath();
            Files.createDirectories(path.getParent());
            if (!Files.exists(path)) {
                byte[] generated = new byte[64];
                new SecureRandom().nextBytes(generated);
                try {
                    Files.writeString(path, Base64.getEncoder().encodeToString(generated), StandardOpenOption.CREATE_NEW);
                } catch (FileAlreadyExistsException ignored) {
                    // Otra instancia ya creó la clave persistente.
                }
            }
            encoded = Files.readString(path).trim();
        }
        byte[] bytes;
        try { bytes = Base64.getDecoder().decode(encoded); }
        catch (IllegalArgumentException e) { throw new IllegalArgumentException("La clave JWT debe ser Base64 válido"); }
        if (bytes.length < 32) throw new IllegalArgumentException("La clave JWT requiere al menos 32 bytes aleatorios");
        var key = new SecretKeySpec(bytes, "HmacSHA256");
        encoder = new NimbusJwtEncoder(new ImmutableSecret<>(key));
        decoder = NimbusJwtDecoder.withSecretKey(key).macAlgorithm(MacAlgorithm.HS256).build();
        decoder.setJwtValidator(new DelegatingOAuth2TokenValidator<>(
                new JwtTimestampValidator(Duration.ZERO), new JwtIssuerValidator(ISSUER)));
    }

    public JwtDecoder decoder() { return decoder; }

    public AuthResponse emitir(String login,Long role) {
        Instant now = Instant.now();
        Long version = db.queryForObject("select token_version from usuarios where login=?", Long.class, login);
        var claims = JwtClaimsSet.builder().issuer(ISSUER).subject(login)
                .issuedAt(now).expiresAt(now.plus(lifetime)).id(UUID.randomUUID().toString())
                .claim("version", version);
        if(role!=null) claims.claim("rol",role);
        String token = encoder.encode(JwtEncoderParameters.from(
                JwsHeader.with(MacAlgorithm.HS256).type("JWT").build(), claims.build())).getTokenValue();
        return new AuthResponse(token, "Bearer", lifetime.toSeconds());
    }

    public boolean vigente(Jwt jwt) {
        Object version = jwt.getClaim("version");
        if (jwt.getId() == null || jwt.getExpiresAt() == null || !(version instanceof Number)) return false;
        int active = db.queryForObject("""
                select count(*) from usuarios u join personas p on p.codper=u.codper
                where u.login=? and u.estado=1 and p.estado=1 and u.token_version=?
                """, Integer.class, jwt.getSubject(), ((Number) version).longValue());
        return active > 0 && db.queryForObject("select count(*) from tokens_revocados where jti=?", Integer.class, jwt.getId()) == 0;
    }

    public Long rol(Jwt jwt) { Object value=jwt.getClaim("rol"); return value instanceof Number n?n.longValue():null; }
    public long duracion() { return lifetime.toSeconds(); }
    @Transactional
    public void cerrarTodas(Jwt jwt) {
        db.update("update usuarios set token_version=token_version+1 where login=?",jwt.getSubject());
        revocar(jwt);
    }

    @Transactional
    public void revocar(Jwt jwt) {
        db.update("delete from tokens_revocados where vence <= current_timestamp");
        db.update("insert into tokens_revocados(jti,vence) values(?,?) on conflict do nothing",
                jwt.getId(), Timestamp.from(jwt.getExpiresAt()));
    }
}
