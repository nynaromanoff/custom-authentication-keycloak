package com.exemplo.legacy;

import at.favre.lib.crypto.bcrypt.BCrypt;

import java.nio.charset.StandardCharsets;

/**
 * Hash de senhas com BCrypt.
 *
 * <p>Formato armazenado: {@code $2a$12$<salt 22 chars><hash 31 chars>} (60 caracteres).
 * O próprio hash guarda versão, custo e salt, então dá para aumentar o custo
 * no futuro sem quebrar senhas antigas: {@link #needsRehash(String)} detecta hashes
 * com custo menor e o provider regrava a senha no próximo login.</p>
 *
 * <p>BCrypt usa só os primeiros 72 bytes da senha; aqui senhas maiores são
 * rejeitadas (a política do realm limita o tamanho a 64).</p>
 */
public class BcryptPasswordHasher {

    public static final int MIN_COST = 10;
    public static final int MAX_COST = 16;
    private static final int MAX_PASSWORD_BYTES = 72;

    private final int cost;

    public BcryptPasswordHasher(int cost) {
        if (cost < MIN_COST || cost > MAX_COST) {
            throw new IllegalArgumentException(
                    "Custo BCrypt deve estar entre " + MIN_COST + " e " + MAX_COST + ": " + cost);
        }
        this.cost = cost;
    }

    public String hash(String rawPassword) {
        checkLength(rawPassword);
        return BCrypt.withDefaults().hashToString(cost, rawPassword.toCharArray());
    }

    public boolean verify(String rawPassword, String storedHash) {
        if (rawPassword == null || storedHash == null || !storedHash.startsWith("$2")) {
            return false;
        }
        if (rawPassword.getBytes(StandardCharsets.UTF_8).length > MAX_PASSWORD_BYTES) {
            return false;
        }
        try {
            return BCrypt.verifyer().verify(rawPassword.toCharArray(), storedHash).verified;
        } catch (IllegalArgumentException e) {
            return false; // hash corrompido / formato inválido
        }
    }

    /** {@code true} se o hash foi gerado com custo menor que o configurado. */
    public boolean needsRehash(String storedHash) {
        try {
            // $2a$12$...  -> posições 4..6 = custo
            return Integer.parseInt(storedHash.substring(4, 6)) < cost;
        } catch (RuntimeException e) {
            return true;
        }
    }

    private static void checkLength(String rawPassword) {
        if (rawPassword == null || rawPassword.isEmpty()) {
            throw new IllegalArgumentException("Senha vazia");
        }
        if (rawPassword.getBytes(StandardCharsets.UTF_8).length > MAX_PASSWORD_BYTES) {
            throw new IllegalArgumentException("Senha maior que " + MAX_PASSWORD_BYTES + " bytes");
        }
    }
}
