CREATE KEYSPACE IF NOT EXISTS rede_social
WITH replication = {'class': 'SimpleStrategy', 'replication_factor': 1};

USE rede_social;

-- A chave de partição permite buscar as publicações de um estudante.
-- O clustering DESC mantém as mais recentes primeiro, sem ORDER BY arbitrário.
CREATE TABLE IF NOT EXISTS publicacoes (
    estudante_id text,
    data_hora timestamp,
    publicacao_id uuid,
    conteudo text,
    PRIMARY KEY ((estudante_id), data_hora, publicacao_id)
) WITH CLUSTERING ORDER BY (data_hora DESC, publicacao_id ASC);
