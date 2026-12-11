-- =====================================================================
-- Banco LEGADO (exemplo). Em produção esse banco já existe: ajuste os
-- nomes de tabela/coluna nas queries de LegacyUserRepository.java.
-- =====================================================================
CREATE EXTENSION IF NOT EXISTS pgcrypto;   -- só para gerar hashes BCrypt no seed

CREATE TABLE usuarios (
    id                BIGSERIAL    PRIMARY KEY,
    login             VARCHAR(100) NOT NULL,
    email             VARCHAR(255),
    nome              VARCHAR(100),
    sobrenome         VARCHAR(100),
    -- Hash BCrypt no formato padrão: $2a$12$<salt><hash> (60 caracteres).
    -- O próprio hash guarda algoritmo, custo e salt.
    senha_hash        VARCHAR(100),
    ativo             BOOLEAN      NOT NULL DEFAULT TRUE,
    criado_em         TIMESTAMPTZ  NOT NULL DEFAULT now(),
    senha_alterada_em TIMESTAMPTZ
);

CREATE UNIQUE INDEX ux_usuarios_login ON usuarios (LOWER(login));
CREATE UNIQUE INDEX ux_usuarios_email ON usuarios (LOWER(email));

CREATE TABLE perfis (
    id   SERIAL      PRIMARY KEY,
    nome VARCHAR(50) NOT NULL UNIQUE      -- precisa existir como realm role no Keycloak
);

CREATE TABLE usuario_perfis (
    usuario_id BIGINT NOT NULL REFERENCES usuarios(id) ON DELETE CASCADE,
    perfil_id  INT    NOT NULL REFERENCES perfis(id)   ON DELETE CASCADE,
    PRIMARY KEY (usuario_id, perfil_id)
);

-- Usuário só-leitura que o Keycloak usa para consultar o legado
-- (precisa de UPDATE em senha_hash para troca de senha / rehash).
CREATE ROLE keycloak_reader LOGIN PASSWORD 'keycloak_reader';
GRANT SELECT ON usuarios, perfis, usuario_perfis TO keycloak_reader;
GRANT UPDATE (senha_hash, senha_alterada_em) ON usuarios TO keycloak_reader;
