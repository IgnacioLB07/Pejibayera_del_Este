package com.pejibayeraEste;

import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

/**
 * Clase para generar una contraseña en hash para insert manual de SuperAdmin
 * @author ignap
 */
public class GeneradorPassword {

    /**
     * Descomentar para generar clave y comentar de nuevo para evitar problemas
     */
    public static void main(String[] args) {

        BCryptPasswordEncoder encoder = new BCryptPasswordEncoder();
        String hash = encoder.encode("adminPejibaye");
        System.out.println("HASH_BCRYPT= " + hash);

    }
}
