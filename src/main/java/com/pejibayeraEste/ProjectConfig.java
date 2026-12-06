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
import org.springframework.security.core.GrantedAuthority;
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
            CustomUserDetailsService userDetailsService, PasswordEncoder passwordEncoder) {
        DaoAuthenticationProvider provider = new DaoAuthenticationProvider(userDetailsService);
        provider.setPasswordEncoder(passwordEncoder);
        return provider;
    }

    @Bean
    public AuthenticationSuccessHandler rolSuccessHandler() {
        return (HttpServletRequest request, HttpServletResponse response, Authentication authentication) -> {
            String destino = "/";

            for (GrantedAuthority authority : authentication.getAuthorities()) {
                String rol = authority.getAuthority();
                if ("ROLE_SUPERADMINISTRADOR".equals(rol) || "ROLE_ADMINISTRADOR".equals(rol)) {
                    destino = "/admin/dashboard";
                    break;
                }
                if ("ROLE_CLIENTE".equals(rol)) {
                    destino = "/";
                }
            }

            response.sendRedirect(request.getContextPath() + destino);
        };
    }

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http,
            AuthenticationProvider authenticationProvider) throws Exception {
        http.authenticationProvider(authenticationProvider)
                .csrf(csrf -> csrf.ignoringRequestMatchers("/webhook/stripe"))
                .exceptionHandling(exceptions -> exceptions.accessDeniedPage("/error/403"))
                .authorizeHttpRequests(auth -> auth
                .dispatcherTypeMatchers(DispatcherType.FORWARD, DispatcherType.ERROR).permitAll()
                .requestMatchers("/error/403").permitAll()
                .requestMatchers("/", "/info/**", "/catalogo/**", "/login", "/registro", "/registro/**",
                        "/error", "/css/**", "/js/**", "/images/**", "/fav/**", "/favicon.ico",
                        "/webjars/**", "/webhook/stripe").permitAll()
                // El controlador aplica además el aislamiento por empresa.
                .requestMatchers("/facturas/admin/**")
                .hasAnyAuthority("ROLE_ADMINISTRADOR", "ROLE_SUPERADMINISTRADOR")
                .requestMatchers("/admin/**", "/empresa/**").hasAnyAuthority("ROLE_SUPERADMINISTRADOR", "ROLE_ADMINISTRADOR")
                .requestMatchers("/categoria/**", "/producto/**", "/pedido/gestion/**")
                .hasAnyAuthority("ROLE_SUPERADMINISTRADOR", "ROLE_ADMINISTRADOR")
                .requestMatchers("/carrito/**").hasAuthority("ROLE_CLIENTE")
                .requestMatchers("/perfil/**", "/pedido/**", "/notificaciones/**").authenticated()
                .anyRequest().authenticated())
                
                .formLogin(form -> form
                .loginPage("/login")
                .usernameParameter("username").passwordParameter("password")
                .successHandler(rolSuccessHandler())
                .permitAll())
                
                .logout(logout -> logout.logoutUrl("/logout")
                .logoutSuccessUrl("/")
                .invalidateHttpSession(true)
                .clearAuthentication(true)
                .deleteCookies("JSESSIONID", "remember-me")
                .permitAll());
        return http.build();
    }
}
