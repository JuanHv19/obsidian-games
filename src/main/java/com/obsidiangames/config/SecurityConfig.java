package com.obsidiangames.config;

import com.obsidiangames.repository.UsuarioRepository;
import com.obsidiangames.service.JwtService;
import java.nio.file.Path;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpMethod;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.ProviderManager;
import org.springframework.security.authentication.dao.DaoAuthenticationProvider;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.LoginUrlAuthenticationEntryPoint;
import org.springframework.security.web.authentication.SavedRequestAwareAuthenticationSuccessHandler;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.security.web.context.RequestAttributeSecurityContextRepository;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

@Configuration
public class SecurityConfig implements WebMvcConfigurer {
    private final String directorio;

    public SecurityConfig(@Value("${app.upload-dir}") String directorio) {
        this.directorio = directorio;
    }

    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry) {
        String ruta = Path.of(directorio).toAbsolutePath().normalize().toUri().toString();
        registry.addResourceHandler("/uploads/**")
                .addResourceLocations(ruta.endsWith("/") ? ruta : ruta + "/");
    }

    @Bean
    PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    UserDetailsService userDetailsService(UsuarioRepository usuarios) {
        return correo -> usuarios.findByCorreoIgnoreCase(correo.trim())
                .map(u -> User.withUsername(u.getCorreo()).password(u.getClave())
                        .roles(u.getRol().name()).build())
                .orElseThrow(() -> new UsernameNotFoundException("Credenciales inválidas"));
    }

    @Bean
    AuthenticationManager authenticationManager(UserDetailsService usuarios, PasswordEncoder encoder) {
        DaoAuthenticationProvider proveedor = new DaoAuthenticationProvider(usuarios);
        proveedor.setPasswordEncoder(encoder);
        return new ProviderManager(proveedor);
    }

    @Bean
    @Order(1)
    SecurityFilterChain api(HttpSecurity http, JwtService jwt, UserDetailsService usuarios,
                            AuthenticationManager manager) throws Exception {
        http.securityMatcher("/api/**")
                .authenticationManager(manager)
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .csrf(csrf -> csrf.disable())
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers(HttpMethod.POST, "/api/auth/login", "/api/auth/registro").permitAll()
                        .requestMatchers("/api/auth/me", "/api/pedidos/*").authenticated()
                        .requestMatchers(HttpMethod.GET, "/api/productos", "/api/productos/*",
                                "/api/categorias", "/api/categorias/*").authenticated()
                        .requestMatchers("/api/productos/**", "/api/categorias/**", "/api/pedidos").hasRole("ADMIN")
                        .requestMatchers("/api/mis-pedidos").hasRole("CLIENTE")
                        .anyRequest().denyAll())
                .addFilterBefore(new JwtAuthenticationFilter(jwt, usuarios), UsernamePasswordAuthenticationFilter.class)
                .exceptionHandling(errors -> errors
                        .authenticationEntryPoint((request, response, error) -> {
                            response.setStatus(401);
                            response.setHeader("WWW-Authenticate", "Bearer");
                            response.setContentType("application/json;charset=UTF-8");
                            response.getWriter().write("{\"mensaje\":\"Debes enviar un token JWT válido\"}");
                        })
                        .accessDeniedHandler((request, response, error) -> {
                            response.setStatus(403);
                            response.setContentType("application/json;charset=UTF-8");
                            response.getWriter().write("{\"mensaje\":\"No tienes permiso para realizar esta operación\"}");
                        }));
        return http.build();
    }

    @Bean
    @Order(2)
    SecurityFilterChain web(HttpSecurity http, JwtService jwt, UserDetailsService usuarios,
                            AuthenticationManager manager) throws Exception {
        var redireccion = new SavedRequestAwareAuthenticationSuccessHandler();
        redireccion.setDefaultTargetUrl("/cuenta");
        http.authenticationManager(manager)
                .securityContext(context -> context
                        .securityContextRepository(new RequestAttributeSecurityContextRepository()))
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers("/admin/**").hasRole("ADMIN")
                        .requestMatchers("/compra", "/compra/**", "/mis-pedidos").hasRole("CLIENTE")
                        .requestMatchers("/pedidos/**", "/cuenta").authenticated()
                        .anyRequest().permitAll())
                .addFilterBefore(new JwtAuthenticationFilter(jwt, usuarios), UsernamePasswordAuthenticationFilter.class)
                .formLogin(form -> form.loginPage("/login").usernameParameter("correo")
                        .passwordParameter("clave")
                        .successHandler((request, response, auth) -> {
                            jwt.guardarCookie(request, response, jwt.crear(auth).getTokenValue());
                            redireccion.onAuthenticationSuccess(request, response, auth);
                        })
                        .failureUrl("/login?error").permitAll())
                .logout(logout -> logout.logoutSuccessUrl("/login?salida")
                        .invalidateHttpSession(true).deleteCookies("JSESSIONID", JwtService.COOKIE))
                .exceptionHandling(errors -> errors
                        .authenticationEntryPoint(new LoginUrlAuthenticationEntryPoint("/login?requerido")));
        return http.build();
    }
}
