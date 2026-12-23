package com.obsidiangames;

import java.security.SecureRandom;
import java.util.Base64;
import java.util.UUID;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

/** Datos temporales para las pruebas de integración con H2. */
abstract class EntornoDePrueba {
    static final String CLAVE_ADMIN = UUID.randomUUID().toString();
    static final String CLAVE_CLIENTE = UUID.randomUUID().toString();
    static final String CLAVE_REGISTRO = UUID.randomUUID().toString();
    static final String CLAVE_INVALIDA = UUID.randomUUID().toString();
    static final String CLAVE_NUEVA = UUID.randomUUID().toString();
    static final String CLAVE_PREVIA = UUID.randomUUID().toString();
    static final String SECRETO = generarSecreto();

    private static String generarSecreto() {
        byte[] bytes = new byte[32];
        new SecureRandom().nextBytes(bytes);
        return Base64.getEncoder().encodeToString(bytes);
    }

    @DynamicPropertySource
    static void propiedades(DynamicPropertyRegistry registro) {
        registro.add("app.admin.clave", () -> CLAVE_ADMIN);
        registro.add("app.cliente-demo.clave", () -> CLAVE_CLIENTE);
        registro.add("app.jwt.secret", () -> SECRETO);
    }
}
