# 0001. Carga retomável com o estado no banco

**Situação:** aceita. **Regras:** RN08.2, RN08.3, RN08.10. **Requisito:** RF08.

## Contexto

A carga completa leva muito tempo, porque são dezenas de milhões de registros. Uma queda no meio não pode obrigar a recomeçar do zero, e a próxima execução precisa saber, sozinha, o que já entrou.

## Decisão

- **Esvaziamento:** um só `TRUNCATE` das dez tabelas, porque há chaves estrangeiras entre elas. Ele acontece na mesma transação que registra o início da carga.
- **Carga por arquivo:** os arquivos entram com `COPY`, vários ao mesmo tempo (4 por padrão), os maiores primeiro. Cada arquivo é uma transação própria, junto com o seu registro, e entra inteiro ou não entra.
- **Chaves e índices:** nas tabelas grandes (`empresas`, `estabelecimentos`, `socios` e `simples`), são retirados durante a carga e recriados no fim. Por isso os arquivos entram em qualquer ordem, mesmo com `estabelecimentos`, `socios` e `simples` dependendo de `empresas`. As definições retiradas ficam guardadas no banco.
- **Estado no banco:** as tabelas `carga_status`, `carga_arquivos`, `carga_descartes` e `carga_objetos` guardam o estado. A competência é identificada pela pasta `AAAA-MM`, e cada arquivo pela assinatura dos seus ETags.

## Consequências

- A carga interrompida retoma pulando os arquivos já carregados, e o estado não depende de nenhum arquivo local.
- Enquanto a carga roda, o banco fica incompleto e, nas tabelas grandes, sem chaves e índices (RN08.5), então ela deve rodar fora do horário de uso.
- Registros órfãos do Simples são descartados antes de recriar a chave (RN08.6). `estabelecimentos` e `socios` não têm essa limpeza, e a recriação da chave falha se aparecerem órfãos.
