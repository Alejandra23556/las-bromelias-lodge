package proyectoG5.LasBromelias;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Lazy;
import org.springframework.security.config.annotation.authentication.builders.AuthenticationManagerBuilder;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import proyectoG5.LasBromelias.Domain.Ruta;
import proyectoG5.LasBromelias.Service.RutaService;

@Configuration
public class SecurityConfig {

    private static final String[] RUTAS_PUBLICAS = {
            "/", "/cabanas", "/informacion", "/contacto", "/login", "/registro/**", "/acceso_denegado",
            "/css/**", "/js/**", "/img/**", "/uploads/**", "/webjars/**"
    };

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http, @Lazy RutaService rutaService)
            throws Exception {
        var rutas = rutaService.getRutas();

        http.authorizeHttpRequests(requests -> {
            requests.requestMatchers(RUTAS_PUBLICAS).permitAll();
            for (Ruta ruta : rutas) {
                if (ruta.getRuta() == null || ruta.getRuta().isBlank()) {
                    continue;
                }
                if (ruta.isRequiereRol() && ruta.getRol() != null && ruta.getRol().getRol() != null) {
                    String rol = ruta.getRol().getRol().replaceFirst("^ROLE_", "");
                    requests.requestMatchers(ruta.getRuta()).hasRole(rol);
                } else if (!ruta.isRequiereRol()) {
                    requests.requestMatchers(ruta.getRuta()).permitAll();
                }
            }
            requests.anyRequest().authenticated();
        });

        http.formLogin(form -> form
                .loginPage("/login")
                .loginProcessingUrl("/login")
                .defaultSuccessUrl("/", true)
                .failureUrl("/login?error=true")
                .permitAll()
        ).logout(logout -> logout
                .logoutUrl("/logout")
                .logoutSuccessUrl("/login?logout=true")
                .invalidateHttpSession(true)
                .deleteCookies("JSESSIONID")
                .permitAll()
        ).exceptionHandling(exceptions -> exceptions
                .accessDeniedPage("/acceso_denegado")
        ).sessionManagement(session -> session
                .maximumSessions(1)
                .maxSessionsPreventsLogin(false)
        );

        return http.build();
    }

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Autowired
    public void configurerGlobal(AuthenticationManagerBuilder build,
                                 @Lazy PasswordEncoder passwordEncoder,
                                 @Lazy UserDetailsService userDetailsService) throws Exception {
        build.userDetailsService(userDetailsService).passwordEncoder(passwordEncoder);
    }
}

