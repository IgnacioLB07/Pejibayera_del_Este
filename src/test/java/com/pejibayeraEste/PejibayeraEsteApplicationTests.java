package com.pejibayeraEste;

import com.pejibayeraEste.service.FirebaseStorageService;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

@SpringBootTest
@ActiveProfiles({"local", "test"})
class PejibayeraEsteApplicationTests {

    // Sustituye Firebase real durante la prueba de contexto.
    // Mantiene la configuración local de MySQL, pero no requiere
    // credenciales JSON ni acceso al proyecto Firebase.
    @MockitoBean
    private FirebaseStorageService firebaseStorageService;

    @Test
    void contextLoads() {
    }
}
