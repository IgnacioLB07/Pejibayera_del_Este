
package com.pejibayeraEste;

import com.pejibayeraEste.service.CustomUserDetailsService;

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
import org.springframework.security.web.SecurityFilterChain;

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

        registry.addViewController("/")
                .setViewName("index");

        registry.addViewController("/info/listado")
                .setViewName("info/listado");

        registry.addViewController("/login")
                .setViewName("autenticacion/login");

        registry.addViewController("/registro")
                .setViewName("autenticacion/register");

        registry.addViewController("/perfil/listado")
                .setViewName("perfil/listado");
    }

    @Bean
    public SpringResourceTemplateResolver templateResolver_0() {

        SpringResourceTemplateResolver resolver =
                new SpringResourceTemplateResolver();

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

        LocaleChangeInterceptor lci =
                new LocaleChangeInterceptor();

        lci.setParamName("lang");

        return lci;
    }

    @Override
    public void addInterceptors(InterceptorRegistry registro) {
        registro.addInterceptor(localeChangeInterceptor());
    }

    @Bean("messageSource")
    public MessageSource messageSource() {

        ResourceBundleMessageSource messageSource =
                new ResourceBundleMessageSource();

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

    @Bean
    public SecurityFilterChain securityFilterChain(
            HttpSecurity http,
            AuthenticationProvider authenticationProvider)
            throws Exception {

        http.authenticationProvider(authenticationProvider)

                .csrf(csrf -> csrf
                        .ignoringRequestMatchers("/webhook/stripe")
                )

                .authorizeHttpRequests(auth -> auth

                        // Páginas y recursos públicos.
                        .requestMatchers(
                                "/", "/info/**", "/catalogo/**",
                                "/login", "/registro", "/registro/**",
                                "/error", "/css/**", "/js/**",
                                "/images/**", "/fav/**",
                                "/favicon.ico", "/webjars/**",
                                "/webhook/stripe"
                        ).permitAll()

                        // Reimpresión y consulta administrativa de facturas.
                        .requestMatchers("/facturas/admin/**")
                        .hasAnyAuthority(
                                "ROLE_SUPERADMINISTRADOR",
                                "ROLE_ADMINISTRADOR"
                        )

                        // Funciones administrativas.
                        .requestMatchers(
                                "/admin/**", "/empresa/**",
                                "/categoria/**", "/producto/**",
                                "/pedido/gestion/**"
                        ).hasAnyAuthority(
                                "ROLE_SUPERADMINISTRADOR",
                                "ROLE_ADMINISTRADOR"
                        )

                        // Carrito para clientes autenticados.
                        .requestMatchers("/carrito/**")
                        .hasAuthority("ROLE_CLIENTE")

                        // Perfil y pedidos personales.
                        .requestMatchers(
                                "/perfil/**", "/pedido/**"
                        ).authenticated()

                        // Las demás rutas requieren autenticación.
                        .anyRequest().authenticated()
                )

                .formLogin(form -> form
                        .loginPage("/login")
                        .usernameParameter("username")
                        .passwordParameter("password")
                        .defaultSuccessUrl("/", true)
                        .permitAll()
                )

                .logout(logout -> logout
                        .logoutUrl("/logout")
                        .logoutSuccessUrl("/login?logout")
                        .permitAll()
                );

        return http.build();
    }
}
