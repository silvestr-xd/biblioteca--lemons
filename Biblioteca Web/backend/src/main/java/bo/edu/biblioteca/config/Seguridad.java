package bo.edu.biblioteca.config;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.ProviderManager;
import org.springframework.security.authentication.dao.DaoAuthenticationProvider;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.access.intercept.AuthorizationFilter;

import bo.edu.biblioteca.dto.response.ApiResponse;
import bo.edu.biblioteca.repository.Usuarios;
import bo.edu.biblioteca.security.jwt.JwtTokens;
import bo.edu.biblioteca.security.jwt.PermisosActuales;

@Configuration
public class Seguridad {
    @Bean PasswordEncoder passwords() { return new BCryptPasswordEncoder(12); }

    @Bean UserDetailsService users(Usuarios repo) {
        return login -> {
            var u = repo.findById(login).orElseThrow(() -> new UsernameNotFoundException("Credenciales incorrectas"));
            return User.withUsername(u.login).password(u.passwd).authorities("USUARIO")
                    .disabled(u.estado != 1 || repo.personaActiva(login)==0).build();
        };
    }

    @Bean AuthenticationManager authenticationManager(UserDetailsService users, PasswordEncoder encoder) {
        var provider = new DaoAuthenticationProvider(users);
        provider.setPasswordEncoder(encoder);
        return new ProviderManager(provider);
    }

    @Bean JwtDecoder decoder(JwtTokens tokens) { return tokens.decoder(); }

    @Bean SecurityFilterChain security(HttpSecurity http, JwtTokens tokens) throws Exception {
        return http
                // La API acepta JWT exclusivamente en Authorization; no usa cookies de autenticación.
                .csrf(AbstractHttpConfigurer::disable)
                .formLogin(AbstractHttpConfigurer::disable)
                .httpBasic(AbstractHttpConfigurer::disable)
                .logout(AbstractHttpConfigurer::disable)
                .requestCache(AbstractHttpConfigurer::disable)
                .headers(h -> h.frameOptions(f -> f.disable()).addHeaderWriter((request, response) -> {
                    boolean visor = request.getServletPath().matches("/api/digitales/[0-9]+/vista");
                    response.setHeader("X-Frame-Options", visor ? "SAMEORIGIN" : "DENY");
                }))
                .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .addFilterBefore(new PermisosActuales(tokens), AuthorizationFilter.class)
                .authorizeHttpRequests(a -> a.dispatcherTypeMatchers(jakarta.servlet.DispatcherType.ERROR).permitAll()
                        .requestMatchers("/api/estado", "/api/auth/login").permitAll()
                        .requestMatchers(org.springframework.http.HttpMethod.GET, "/api/digitales", "/api/digitales/**").permitAll()
                        .requestMatchers(org.springframework.http.HttpMethod.HEAD, "/api/digitales", "/api/digitales/**").permitAll()
                        .anyRequest().authenticated())
                .oauth2ResourceServer(o -> o.jwt(j -> {}).authenticationEntryPoint((q,r,x) -> ApiResponse.error(r,401,"Token ausente, inválido o vencido.")))
                .exceptionHandling(e -> e.authenticationEntryPoint((q,r,x) -> ApiResponse.error(r,401,"Debes iniciar sesión."))
                        .accessDeniedHandler((q,r,x) -> ApiResponse.error(r,403,"No tienes permiso para esta operación.")))
                .build();
    }
}
