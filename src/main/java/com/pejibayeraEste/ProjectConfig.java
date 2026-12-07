
package com.pejibayeraEste;

import com.pejibayeraEste.service.CustomUserDetailsService;
import jakarta.servlet.DispatcherType;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.util.Locale;
import org.springframework.context.MessageSource;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.support.ResourceBundleMessageSource;
import org.springframework.security.authentication.AuthenticationProvider;
import org.springframework.security.authentication.dao.DaoAuthenticationProvider;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.core.Authentication;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.AuthenticationSuccessHandler;
import org.springframework.web.servlet.LocaleResolver;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.ViewControllerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;
import org.springframework.web.servlet.i18n.LocaleChangeInterceptor;
import org.springframework.web.servlet.i18n.SessionLocaleResolver;
import org.thymeleaf.spring6.templateresolver.SpringResourceTemplateResolver;
import org.thymeleaf.templatemode.TemplateMode;

@Configuration
public class ProjectConfig implements WebMvcConfigurer {

    @Override
    public void addViewControllers(ViewControllerRegistry registry) {
        registry.addViewController("/").setViewName("index");
        registry.addViewController("/info/listado").setViewName("info/listado");
        registry.addViewController("/login").setViewName("autenticacion/login");
        registry.addViewController("/registro").setViewName("autenticacion/register");
        registry.addViewController("/admin/listado").setViewName("admin/listado");
    }

    @Bean
    public SpringResourceTemplateResolver templateResolver_0() {
        SpringResourceTemplateResolver resolver = new SpringResourceTemplateResolver();
        resolver.setPrefix("classpath:/templates");
        resolver.setSuffix(".html");
        resolver.setTemplateMode(TemplateMode.HTML);
        resolver.setOrder(0);
        resolver.setCheckExistence(true);
        return resolver;
    }

    @Bean
    public LocaleResolver localeResolver() {
        SessionLocaleResolver slr = new SessionLocaleResolver();
        slr.setDefaultLocale(Locale.getDefault());
        slr.setLocaleAttributeName("session.current.locale");
        slr.setTimeZoneAttributeName("session.current.timezone");
        return slr;
    }

    @Bean
    public LocaleChangeInterceptor localeChangeInterceptor() {
        LocaleChangeInterceptor lci = new LocaleChangeInterceptor();
        lci.setParamName("lang");
        return lci;
    }

    @Override
    public void addInterceptors(InterceptorRegistry registro) {
        registro.addInterceptor(localeChangeInterceptor());
    }

    @Bean("messageSource")
    public MessageSource messageSource() {
        ResourceBundleMessageSource messageSource = new ResourceBundleMessageSource();
        messageSource.setBasename("messages");
        messageSource.setDefaultEncoding("UTF-8");
        return messageSource;
    }

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    public AuthenticationProvider authenticationProvider(
            CustomUserDetailsService userDetailsService,
            PasswordEncoder passwordEncoder) {

        DaoAuthenticationProvider provider =
                new DaoAuthenticationProvider(userDetailsService);

        provider.setPasswordEncoder(passwordEncoder);

        return provider;
    }

    // Redirecciona al usuario según su rol.
    @Bean
    public AuthenticationSuccessHandler rolSuccessHandler() {
        return (HttpServletRequest request,
                HttpServletResponse response,
                Authentication authentication) -> {

            boolean esSuperadministrador = authentication.getAuthorities()
                    .stream()
                    .anyMatch(authority ->
                            "ROLE_SUPERADMINISTRADOR".equals(authority.getAuthority()));

            boolean esAdministrador = authentication.getAuthorities()
                    .stream()
                    .anyMatch(authority ->
                            "ROLE_ADMINISTRADOR".equals(authority.getAuthority()));

            boolean esCliente = authentication.getAuthorities()
                    .stream()
                    .anyMatch(authority ->
                            "ROLE_CLIENTE".equals(authority.getAuthority()));

            String destino = "/";

            if (esSuperadministrador) {
                destino = "/admin/dashboard";

            } else if (esAdministrador) {
                destino = "/producto/listado";

            } else if (esCliente) {
                destino = "/";
            }

            response.sendRedirect(request.getContextPath() + destino);
        };
    }

    // Configuración de permisos y acceso a las rutas.
    @Bean
    public SecurityFilterChain securityFilterChain(
            HttpSecurity http,
            AuthenticationProvider authenticationProvider) throws Exception {

        http.authenticationProvider(authenticationProvider)

                .csrf(csrf -> csrf
                        .ignoringRequestMatchers("/webhook/stripe"))

                .exceptionHandling(exceptions ->
                        exceptions.accessDeniedPage("/error/403"))

                .authorizeHttpRequests(auth -> auth

                        // Permitir operaciones internas de Spring MVC.
                        .dispatcherTypeMatchers(
                                DispatcherType.FORWARD,
                                DispatcherType.ERROR
                        ).permitAll()

                        // Página de acceso denegado.
                        .requestMatchers("/error/403").permitAll()

                        // Rutas públicas.
                        .requestMatchers(
                                "/",
                                "/info/**",
                                "/catalogo/**",
                                "/login",
                                "/registro",
                                "/registro/**",
                                "/error",
                                "/css/**",
                                "/js/**",
                                "/images/**",
                                "/fav/**",
                                "/favicon.ico",
                                "/webjars/**",
                                "/webhook/stripe"
                        ).permitAll()

                        // Funciones de empresas que no forman parte
                        // de la entrega del proyecto.
                        .requestMatchers(
                                "/empresa/**",
                                "/admin/empresas",
                                "/admin/empresas/**",
                                "/admin/consultas-empresas",
                                "/admin/consultas-empresas/**",
                                "/admin/pedidos/empresas",
                                "/admin/pedidos/empresas/**"
                        ).denyAll()

                        // Administración global: exclusivamente
                        // para el Superadministrador.
                        .requestMatchers("/admin/**")
                        .hasAuthority("ROLE_SUPERADMINISTRADOR")

                        // Facturación administrativa.
                        .requestMatchers("/facturas/admin/**")
                        .hasAnyAuthority(
                                "ROLE_ADMINISTRADOR",
                                "ROLE_SUPERADMINISTRADOR"
                        )

                        // Gestión de productos, categorías
                        // y pedidos de administración.
                        .requestMatchers(
                                "/categoria/**",
                                "/producto/**",
                                "/pedido/gestion/**"
                        ).hasAnyAuthority(
                                "ROLE_ADMINISTRADOR",
                                "ROLE_SUPERADMINISTRADOR"
                        )

                        // Carrito y pagos: exclusivamente clientes.
                        .requestMatchers(
                                "/carrito/**",
                                "/pagos/**"
                        ).hasAuthority("ROLE_CLIENTE")

                        // Funciones personales que requieren sesión.
                        .requestMatchers(
                                "/perfil/**",
                                "/pedido/**",
                                "/notificaciones/**",
                                "/facturas/**"
                        ).authenticated()

                        // Cualquier otra ruta requiere autenticación.
                        .anyRequest().authenticated()
                )

                // Inicio de sesión.
                .formLogin(form -> form
                        .loginPage("/login")
                        .usernameParameter("username")
                        .passwordParameter("password")
                        .successHandler(rolSuccessHandler())
                        .permitAll()
                )

                // Cierre de sesión.
                .logout(logout -> logout
                        .logoutUrl("/logout")
                        .logoutSuccessUrl("/")
                        .invalidateHttpSession(true)
                        .clearAuthentication(true)
                        .deleteCookies("JSESSIONID", "remember-me")
                        .permitAll()
                );

        return http.build();
    }
}
