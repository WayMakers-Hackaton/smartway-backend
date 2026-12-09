-- ==========================================
-- 1. INSERIR TRECHOS
-- ==========================================

INSERT INTO trecho (nome, coordenadas, comprimento_m)
SELECT 'Rampa da Rua das Flores',
       '[[-49.0661,-26.9194],[-49.0645,-26.9198]]',
       180
WHERE NOT EXISTS (
    SELECT 1 FROM trecho
    WHERE nome = 'Rampa da Rua das Flores'
);

INSERT INTO trecho (nome, coordenadas, comprimento_m)
SELECT 'Escadaria da Rua Sete',
       '[[-49.0661,-26.9194],[-49.0656,-26.9194]]',
       60
WHERE NOT EXISTS (
    SELECT 1 FROM trecho
    WHERE nome = 'Escadaria da Rua Sete'
);

INSERT INTO trecho (nome, coordenadas, comprimento_m)
SELECT 'Av. Central',
       '[[-49.0650,-26.9194],[-49.0630,-26.9194]]',
       200
WHERE NOT EXISTS (
    SELECT 1 FROM trecho
    WHERE nome = 'Av. Central'
);

INSERT INTO trecho (nome, coordenadas, comprimento_m)
SELECT 'Calçada da Rua das Flores',
       '[[-49.0645,-26.9198],[-49.0650,-26.9194]]',
       75
WHERE NOT EXISTS (
    SELECT 1 FROM trecho
    WHERE nome = 'Calçada da Rua das Flores'
);

INSERT INTO trecho (nome, coordenadas, comprimento_m)
SELECT 'Travessa da Rua Sete',
       '[[-49.0656,-26.9194],[-49.0650,-26.9194]]',
       65
WHERE NOT EXISTS (
    SELECT 1 FROM trecho
    WHERE nome = 'Travessa da Rua Sete'
);


-- ==========================================
-- 2. INSERIR ROTAS
-- ==========================================

INSERT INTO rota (nome, origem, destino)
SELECT 'Caminho mais curto', 'Terminal', 'Praça Central'
WHERE NOT EXISTS (
    SELECT 1 FROM rota
    WHERE nome = 'Caminho mais curto'
      AND origem = 'Terminal'
      AND destino = 'Praça Central'
);

INSERT INTO rota (nome, origem, destino)
SELECT 'Pela Rua das Flores', 'Terminal', 'Praça Central'
WHERE NOT EXISTS (
    SELECT 1 FROM rota
    WHERE nome = 'Pela Rua das Flores'
      AND origem = 'Terminal'
      AND destino = 'Praça Central'
);


-- ==========================================
-- 3. RELACIONAR ROTAS E TRECHOS
-- ==========================================

INSERT INTO rota_trecho (rota_id, trecho_id, ordem)
SELECT r.id, t.id, 1
FROM rota r
JOIN trecho t ON t.nome = 'Escadaria da Rua Sete'
WHERE r.nome = 'Caminho mais curto'
  AND r.origem = 'Terminal'
  AND r.destino = 'Praça Central'
  AND NOT EXISTS (
      SELECT 1 FROM rota_trecho rt
      WHERE rt.rota_id = r.id
        AND (rt.trecho_id = t.id OR rt.ordem = 1)
  );

INSERT INTO rota_trecho (rota_id, trecho_id, ordem)
SELECT r.id, t.id, 2
FROM rota r
JOIN trecho t ON t.nome = 'Travessa da Rua Sete'
WHERE r.nome = 'Caminho mais curto'
  AND r.origem = 'Terminal'
  AND r.destino = 'Praça Central'
  AND NOT EXISTS (
      SELECT 1 FROM rota_trecho rt
      WHERE rt.rota_id = r.id
        AND (rt.trecho_id = t.id OR rt.ordem = 2)
  );

INSERT INTO rota_trecho (rota_id, trecho_id, ordem)
SELECT r.id, t.id, 3
FROM rota r
JOIN trecho t ON t.nome = 'Av. Central'
WHERE r.nome = 'Caminho mais curto'
  AND r.origem = 'Terminal'
  AND r.destino = 'Praça Central'
  AND NOT EXISTS (
      SELECT 1 FROM rota_trecho rt
      WHERE rt.rota_id = r.id
        AND (rt.trecho_id = t.id OR rt.ordem = 3)
  );

INSERT INTO rota_trecho (rota_id, trecho_id, ordem)
SELECT r.id, t.id, 1
FROM rota r
JOIN trecho t ON t.nome = 'Rampa da Rua das Flores'
WHERE r.nome = 'Pela Rua das Flores'
  AND r.origem = 'Terminal'
  AND r.destino = 'Praça Central'
  AND NOT EXISTS (
      SELECT 1 FROM rota_trecho rt
      WHERE rt.rota_id = r.id
        AND (rt.trecho_id = t.id OR rt.ordem = 1)
  );

INSERT INTO rota_trecho (rota_id, trecho_id, ordem)
SELECT r.id, t.id, 2
FROM rota r
JOIN trecho t ON t.nome = 'Calçada da Rua das Flores'
WHERE r.nome = 'Pela Rua das Flores'
  AND r.origem = 'Terminal'
  AND r.destino = 'Praça Central'
  AND NOT EXISTS (
      SELECT 1 FROM rota_trecho rt
      WHERE rt.rota_id = r.id
        AND (rt.trecho_id = t.id OR rt.ordem = 2)
  );

INSERT INTO rota_trecho (rota_id, trecho_id, ordem)
SELECT r.id, t.id, 3
FROM rota r
JOIN trecho t ON t.nome = 'Av. Central'
WHERE r.nome = 'Pela Rua das Flores'
  AND r.origem = 'Terminal'
  AND r.destino = 'Praça Central'
  AND NOT EXISTS (
      SELECT 1 FROM rota_trecho rt
      WHERE rt.rota_id = r.id
        AND (rt.trecho_id = t.id OR rt.ordem = 3)
  );


-- ==========================================
-- 4. INSERIR OBSERVACOES INICIAIS
-- ==========================================

INSERT INTO observacao (
    trecho_id, observado_em, piso,
    tem_degrau, tem_rampa, bloqueado, descricao
)
SELECT
    t.id,
    CURRENT_TIMESTAMP - INTERVAL '87' DAY,
    'REGULAR',
    TRUE,
    FALSE,
    FALSE,
    'Registro anterior da escadaria.'
FROM trecho t
WHERE t.nome = 'Escadaria da Rua Sete'
  AND NOT EXISTS (
      SELECT 1 FROM observacao o
      WHERE o.trecho_id = t.id
        AND o.descricao = 'Registro anterior da escadaria.'
  );

INSERT INTO observacao (
    trecho_id, observado_em, piso,
    tem_degrau, tem_rampa, bloqueado, descricao
)
SELECT
    t.id,
    CURRENT_TIMESTAMP - INTERVAL '2' DAY,
    'REGULAR',
    TRUE,
    FALSE,
    FALSE,
    'Escadaria sem rampa.'
FROM trecho t
WHERE t.nome = 'Escadaria da Rua Sete'
  AND NOT EXISTS (
      SELECT 1 FROM observacao o
      WHERE o.trecho_id = t.id
        AND o.descricao = 'Escadaria sem rampa.'
  );

INSERT INTO observacao (
    trecho_id, observado_em, piso,
    tem_degrau, tem_rampa, bloqueado, descricao
)
SELECT
    t.id,
    CURRENT_TIMESTAMP - INTERVAL '87' DAY,
    'REGULAR',
    FALSE,
    TRUE,
    FALSE,
    'Rampa sem obstáculos.'
FROM trecho t
WHERE t.nome = 'Rampa da Rua das Flores'
  AND NOT EXISTS (
      SELECT 1 FROM observacao o
      WHERE o.trecho_id = t.id
        AND o.descricao = 'Rampa sem obstáculos.'
  );

INSERT INTO observacao (
    trecho_id, observado_em, piso,
    tem_degrau, tem_rampa, bloqueado, descricao
)
SELECT
    t.id,
    CURRENT_TIMESTAMP - INTERVAL '1' DAY,
    'REGULAR',
    FALSE,
    TRUE,
    FALSE,
    'Calçada regular e livre.'
FROM trecho t
WHERE t.nome = 'Calçada da Rua das Flores'
  AND NOT EXISTS (
      SELECT 1 FROM observacao o
      WHERE o.trecho_id = t.id
        AND o.descricao = 'Calçada regular e livre.'
  );

INSERT INTO observacao (
    trecho_id, observado_em, piso,
    tem_degrau, tem_rampa, bloqueado, descricao
)
SELECT
    t.id,
    CURRENT_TIMESTAMP - INTERVAL '1' DAY,
    'REGULAR',
    FALSE,
    TRUE,
    FALSE,
    'Travessa livre.'
FROM trecho t
WHERE t.nome = 'Travessa da Rua Sete'
  AND NOT EXISTS (
      SELECT 1 FROM observacao o
      WHERE o.trecho_id = t.id
        AND o.descricao = 'Travessa livre.'
  );