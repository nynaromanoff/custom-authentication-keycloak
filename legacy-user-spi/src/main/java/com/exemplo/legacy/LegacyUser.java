package com.exemplo.legacy;

/** Uma linha da tabela {@code usuarios} do banco legado. */
public record LegacyUser(
        long id,
        String login,
        String email,
        String nome,
        String sobrenome,
        boolean ativo) {
}
