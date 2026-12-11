-- Dados de exemplo. Senhas geradas com BCrypt custo 12 via pgcrypto:
--   crypt('senha', gen_salt('bf', 12))
INSERT INTO perfis (nome) VALUES ('ADMIN'), ('USUARIO');

INSERT INTO usuarios (login, email, nome, sobrenome, senha_hash, ativo) VALUES
  ('maria',  'maria@exemplo.com',  'Maria',  'Silva',   crypt('Senha@123', gen_salt('bf', 12)), TRUE),
  ('joao',   'joao@exemplo.com',   'João',   'Souza',   crypt('Senha@123', gen_salt('bf', 12)), TRUE),
  -- hash com custo 10: é atualizado para custo 12 automaticamente no 1º login (rehash)
  ('ana',    'ana@exemplo.com',    'Ana',    'Lima',    crypt('Senha@123', gen_salt('bf', 10)), TRUE),
  ('pedro',  'pedro@exemplo.com',  'Pedro',  'Inativo', crypt('Senha@123', gen_salt('bf', 12)), FALSE);

INSERT INTO usuario_perfis (usuario_id, perfil_id)
SELECT u.id, p.id FROM usuarios u, perfis p
 WHERE (u.login = 'maria' AND p.nome IN ('ADMIN', 'USUARIO'))
    OR (u.login IN ('joao', 'ana', 'pedro') AND p.nome = 'USUARIO');
