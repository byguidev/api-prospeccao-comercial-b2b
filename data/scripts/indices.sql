-- Índices das buscas de estabelecimentos (RF01) e da listagem de sócios (RF03), para cumprir RNF01 (até 2 s) e
-- RNF03 (sem varrer a tabela inteira).
--
-- O carregador (carregar_banco.py) aplica este script sozinho: depois de recriar as chaves, antes do ANALYZE, e também
-- quando não há nada a carregar. Tudo aqui é idempotente (IF NOT EXISTS), então pode rodar quantas vezes for preciso.
-- Para rodar à mão:
--     psql -h localhost -U postgres -d prospeccao -f data/scripts/indices.sql
--     psql -h localhost -U postgres -d prospeccao -c "ANALYZE estabelecimentos, empresas, simples, socios"
-- (o ANALYZE fica de fora do script porque o carregador já o executa; sem ele as estatísticas estendidas ficam vazias).
-- Em tabelas com dezenas de milhões de linhas a criação leva minutos; o CREATE EXTENSION exige superusuário.

SET maintenance_work_mem = '1GB';

-- estabelecimentos: filtros de igualdade e de faixa do EstabelecimentoSpecification
CREATE INDEX IF NOT EXISTS idx_estab_uf        ON estabelecimentos (uf);
CREATE INDEX IF NOT EXISTS idx_estab_municipio ON estabelecimentos (municipio);
CREATE INDEX IF NOT EXISTS idx_estab_cnae_prin ON estabelecimentos (cnae_fiscal_principal);
CREATE INDEX IF NOT EXISTS idx_estab_situacao  ON estabelecimentos (situacao_cadastral);
CREATE INDEX IF NOT EXISTS idx_estab_dt_inicio ON estabelecimentos (data_inicio_atividade);

-- cnae secundário: o filtro usa LIKE '%codigo%', que um índice comum não aproveita; o trigram sim
CREATE EXTENSION IF NOT EXISTS pg_trgm;
CREATE INDEX IF NOT EXISTS idx_estab_cnae_sec_trgm
    ON estabelecimentos USING gin (cnae_fiscal_secundaria gin_trgm_ops);

-- busca típica de prospecção: cnae + uf (+ situação, sempre presente porque o padrão é ativa).
-- os índices simples de uf e situação devolvem milhões de linhas e o planejador não os aproveita nessa
-- combinação (medido: 4 a 6 s e count de 13 s); o composto lê só as entradas que casam.
CREATE INDEX IF NOT EXISTS idx_estab_cnae_uf_sit
    ON estabelecimentos (cnae_fiscal_principal, uf, situacao_cadastral);
-- sem isso o planejador supõe colunas independentes e superestima as linhas (37.901 estimadas contra 1.366 reais),
-- o que o leva a percorrer a chave primária em vez do índice
CREATE STATISTICS IF NOT EXISTS stat_estab_cnae_uf_sit (dependencies, mcv)
    ON cnae_fiscal_principal, uf, situacao_cadastral FROM estabelecimentos;
-- com o alvo padrão (100) a combinação cnae + uf + situação ficava fora da lista de valores mais comuns e a estimativa
-- continuava errada. com 10000 a estimativa fica próxima do real (1.041 contra 1.366) e o planejador passa a escolher
-- o índice composto: busca principal de 5 s para 60 ms. o ANALYZE seguinte passa a levar alguns minutos nesta base.
ALTER STATISTICS stat_estab_cnae_uf_sit SET STATISTICS 10000;

-- empresas e simples: filtros que passam pelo join com estabelecimentos
CREATE INDEX IF NOT EXISTS idx_empresa_porte    ON empresas (porte_empresa);
CREATE INDEX IF NOT EXISTS idx_empresa_natureza ON empresas (natureza_juridica);
CREATE INDEX IF NOT EXISTS idx_empresa_capital  ON empresas (capital_social);
CREATE INDEX IF NOT EXISTS idx_simples_mei      ON simples (opcao_mei);
CREATE INDEX IF NOT EXISTS idx_simples_simples  ON simples (opcao_simples);

-- sócios de uma empresa (RF03): a busca é pelo cnpj básico. a chave estrangeira não cria índice sozinha,
-- e sem ele cada consulta varreria a tabela de sócios inteira (RNF03)
CREATE INDEX IF NOT EXISTS idx_socio_cnpj_basico ON socios (cnpj_basico);
