INSERT INTO trecho (nome, coordenadas, comprimento_m) VALUES
    ('Rampa da Rua das Flores', '[[-49.0661,-26.9194],[-49.0645,-26.9198]]', 180),
    ('Escadaria da Rua Sete', '[[-49.0661,-26.9194],[-49.0656,-26.9194]]', 60),
    ('Av. Central', '[[-49.0650,-26.9194],[-49.0630,-26.9194]]', 200),
    ('Calçada da Rua das Flores', '[[-49.0645,-26.9198],[-49.0650,-26.9194]]', 75),
    ('Travessa da Rua Sete', '[[-49.0656,-26.9194],[-49.0650,-26.9194]]', 65);
INSERT INTO rota (nome, origem, destino) VALUES
    ('Caminho mais curto', 'Terminal', 'Praça Central'),
    ('Pela Rua das Flores', 'Terminal', 'Praça Central');
INSERT INTO rota_trecho (rota_id, trecho_id, ordem) VALUES
    (1, 2, 1), (1, 5, 2), (1, 3, 3), (2, 1, 1), (2, 4, 2), (2, 3, 3);
INSERT INTO observacao (trecho_id, observado_em, piso, tem_degrau, tem_rampa, bloqueado, descricao) VALUES
    (2, CURRENT_TIMESTAMP - INTERVAL '87' DAY, 'REGULAR', TRUE, FALSE, FALSE, 'Registro anterior da escadaria.'),
    (2, CURRENT_TIMESTAMP - INTERVAL '2' DAY, 'REGULAR', TRUE, FALSE, FALSE, 'Escadaria sem rampa.'),
    (1, CURRENT_TIMESTAMP - INTERVAL '87' DAY, 'REGULAR', FALSE, TRUE, FALSE, 'Rampa sem obstáculos.'),
    (4, CURRENT_TIMESTAMP - INTERVAL '1' DAY, 'REGULAR', FALSE, TRUE, FALSE, 'Calçada regular e livre.'),
    (5, CURRENT_TIMESTAMP - INTERVAL '1' DAY, 'REGULAR', FALSE, TRUE, FALSE, 'Travessa livre.');
