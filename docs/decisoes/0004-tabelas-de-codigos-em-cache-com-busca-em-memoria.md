# 0004. Tabelas de códigos em cache, com busca em memória

**Situação:** aceita. **Regras:** RN04.2, RN04.3, RN04.4, RN04.5. **Requisitos:** RF04, RNF02.

## Contexto

O RF04 lista as tabelas de códigos (CNAE, município, natureza jurídica, qualificação, país e motivo) com busca textual pela descrição. As seis juntas têm cerca de 8 mil linhas, e a maior, a de municípios, tem uns 5.570. As descrições da Receita são inconsistentes: municípios vêm sem acento e em maiúsculas (`SAO PAULO`), e CNAEs vêm com acento e em minúsculas (`Transporte rodoviário`). Quem digita "São Paulo" precisa achar `SAO PAULO`.

## Decisão

- **Tabela inteira em memória, busca em memória.** Cada tabela é lida do banco uma vez e guardada já ordenada, com a descrição normalizada (sem acento, em maiúsculas) calculada uma única vez. A busca é um "contém" sobre essa descrição, e a página sai do resultado. A alternativa, um `LIKE` no banco, não ignora acento sem a extensão `unaccent` (outro `CREATE EXTENSION` com superusuário e uma função `IMMUTABLE` para o índice), o que é infraestrutura demais para tabelas deste tamanho.
- **Validade por prazo, não por carga.** A RN04.3 fala em manter o cache "até a próxima carga", mas a API não sabe quando uma carga acontece. Cada tabela fica guardada por `prospeccao.dominios.cache-ttl` (padrão `1h`). Essas tabelas quase não mudam entre competências, então o atraso de até uma hora após uma carga não tem efeito prático. Ler a `carga_status` a cada pedido seria o "até a próxima carga" exato, mas acoplaria a API a uma tabela criada pelo script de carga, fora das entidades JPA. Quando o RF09 passar a ler esse estado, trocar o prazo pela competência é uma mudança só no `CacheDominios`.
- **Tabela vazia não é guardada.** Tabela vazia quer dizer banco sem carga ou no meio de uma (RN08.5). Guardá-la deixaria os campos de seleção vazios por até uma hora depois que a carga terminasse.
- **Ordem pelo código, comparando o comprimento antes do texto.** O código é único, então a ordem é total e a paginação não repete nem perde itens. Os códigos são numéricos e podem vir sem zeros à esquerda, e a comparação por comprimento e depois por texto dá a ordem numérica (`8 < 13 < 105`). Ordenar pela descrição exigiria um `Collator` pt-BR e um desempate pelo código.
- **Cache próprio, sem `@Cacheable`.** O cache padrão do Spring não tem prazo de validade, e trazer o Caffeine por seis entradas seria uma dependência a mais. O cache é um `ConcurrentHashMap` com o instante de validade. Dois pedidos simultâneos com o cache vencido leem o banco os dois, o que é inofensivo e dispensa trava.
- **Tabela no caminho (`/dominios/{tabela}`), conferida no service.** Nome fora da lista vira `404` no formato `{"tabela": "..."}`, com os nomes válidos na mensagem, como o CNPJ no RF02. Uma conversão feita pelo Spring no `@PathVariable` sairia no formato padrão do Spring Boot.

## Consequências

- A busca ignora acento e maiúsculas e responde sem consulta ao banco depois da primeira leitura.
- O `findAll()` lê a tabela de domínio inteira, mas o RNF03 trata das tabelas de dezenas de milhões de linhas (ele não lista o RF04 em "Afeta"). Aqui são no máximo 5.570 linhas, lidas uma vez por prazo de validade, e não a cada pedido.
- Depois de uma carga, a API pode devolver a tabela antiga por até uma hora.
- Não há busca pelo código nem por várias palavras em qualquer ordem. O RF04 não pede nenhuma das duas.
- A tabela de municípios da Receita não tem UF, então nomes repetidos em estados diferentes (como `SAO JOSE`) saem iguais no campo de seleção. Resolver isso exigiria outra fonte (IBGE).
