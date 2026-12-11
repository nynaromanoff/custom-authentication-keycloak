package com.exemplo.legacy;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class BcryptPasswordHasherTest {

    private final BcryptPasswordHasher hasher = new BcryptPasswordHasher(12);

    @Test
    void geraEValidaHash() {
        String hash = hasher.hash("Senha@123");
        assertTrue(hash.startsWith("$2a$12$"));
        assertEquals(60, hash.length());
        assertTrue(hasher.verify("Senha@123", hash));
        assertFalse(hasher.verify("senha@123", hash));
    }

    @Test
    void aceitaHashGeradoPeloPgcrypto() {
        // SELECT crypt('Senha@123', gen_salt('bf', 10));
        String pgcrypto = "$2a$10$Y26YL92T5WNU5lFZMKFjjeVL2ozvm1x5rAoYtm6v.5hAQ6jqaMS4i";
        assertTrue(hasher.verify("Senha@123", pgcrypto));
    }

    @Test
    void detectaCustoAntigo() {
        String antigo = new BcryptPasswordHasher(10).hash("x");
        assertTrue(hasher.needsRehash(antigo));
        assertFalse(hasher.needsRehash(hasher.hash("x")));
    }

    @Test
    void rejeitaEntradasInvalidas() {
        assertFalse(hasher.verify("x", null));
        assertFalse(hasher.verify("x", "texto-puro"));
        assertFalse(hasher.verify("x", "$2a$12$invalido"));
        assertFalse(hasher.verify("a".repeat(73), hasher.hash("a".repeat(72))));
        assertThrows(IllegalArgumentException.class, () -> hasher.hash("a".repeat(73)));
        assertThrows(IllegalArgumentException.class, () -> new BcryptPasswordHasher(4));
    }
}
