# Requisitos

Este documento lista os requisitos funcionais (RF) e não funcionais (RNF) da API de Prospecção Comercial B2B. As condições e os limites que cada requisito respeita estão em [regras_de_negocio.md](regras_de_negocio.md), referenciados aqui pelos códigos `RNxx.y`. As escolhas técnicas e o motivo de cada uma ficam em [decisoes/](decisoes/README.md).

Os dados vêm do CNPJ publicado como dados abertos pela Receita Federal (empresas, estabelecimentos, sócios, Simples/MEI e tabelas de códigos). Os scripts de `data/` baixam e tratam esses arquivos, e a API em `api/` consulta o resultado no PostgreSQL.

A ideia é ajudar quem vende para empresas a encontrar as que se encaixam no perfil de cliente que procura e a consultar os dados cadastrais de cada uma.

## Premissas

A API é de uso interno. O repositório é aberto, e quem quiser pode clonar e rodar a própria instância, mas ela não é um serviço público. Por isso não há autenticação, cota por cliente nem SLA, e ela não deve ser exposta à internet. A configuração (banco de dados e demais parâmetros) vem de variáveis de ambiente.

A API só lê os dados. Ela entrega as informações como a Receita as publica e não controla a finalidade de uso dos contatos (e-mail e telefone). Quem opera a instância responde pelo uso, inclusive perante a LGPD.

## Atores

- **Usuário comercial:** vendedor, SDR ou analista que prospecta clientes, normalmente por meio de um front-end sobre a API.
- **Sistema integrador:** aplicação (CRM, automação) que consome a API por HTTP. Faz as mesmas consultas do usuário comercial.
- **Administrador:** quem opera a carga dos dados e acompanha o estado da base.
- **Agendador de tarefas:** tarefa diária do Windows que executa a atualização automática.
- **Receita Federal:** fonte dos arquivos mensais, publicados em um compartilhamento público.
- **PostgreSQL:** banco que recebe os dados tratados e responde às consultas.

## Glossário

- **Competência:** o mês de referência de uma publicação da Receita, identificado pela pasta `AAAA-MM`. O banco guarda uma competência por vez.
- **CNPJ básico, ordem e dígito verificador:** as três partes do CNPJ completo. O básico (8 caracteres) identifica a empresa. Básico, ordem (4) e dígito verificador (2) juntos identificam o estabelecimento.
- **Empresa:** a pessoa jurídica, identificada pelo CNPJ básico. Tem razão social, natureza jurídica, porte e capital social.
- **Estabelecimento:** cada unidade da empresa (a matriz e as filiais), com endereço, contatos, atividade e situação cadastral próprios.
- **Matriz e filial:** a matriz é o estabelecimento principal da empresa, e as filiais são os demais.
- **CNAE:** código da atividade econômica. O estabelecimento tem um principal e pode ter vários secundários.
- **Situação cadastral:** estado do estabelecimento na Receita (nula, ativa, suspensa, inapta ou baixada).
- **Simples e MEI:** regimes de tributação simplificada. A empresa pode ter registro de opção por um ou por ambos.
- **Tabelas de códigos (de apoio):** CNAE, município, natureza jurídica, qualificação, país e motivo da situação cadastral. Os dados guardam só o código, e a descrição vem dessas tabelas.
- **Faixa etária:** intervalo de idade do sócio pessoa física, como a Receita publica, em vez da data de nascimento.

## Convenções

- **Código:** `RFxx` para requisito funcional e `RNFxx` para não funcional. O número do RF coincide com o do grupo de regras de negócio correspondente (RF01 ↔ RN01.1, RN01.2...). O código é um rótulo estável: é citado no código-fonte e nos testes, então nunca é renumerado nem reaproveitado. Um requisito ou regra removido deixa o código vago.
- **Prioridade:** *Essencial* quando a API não cumpre o seu propósito sem o requisito, e *Desejável* quando melhora o uso, mas pode vir depois.
- **Situação:** *Implementado* quando já há código no repositório, *Parcial* quando o código atende só parte do requisito e *Pendente* quando ainda não há. Aparece só no sumário. O que falta nos parciais está em [Pendências conhecidas](#pendências-conhecidas).
- **Aceite:** cenários *dado, quando, então* que mostram que o requisito foi cumprido. Cada um vira um caso de teste.
- **Ator:** quem dispara ou consome o requisito.

## Sumário

### Requisitos funcionais

| Código | Requisito | Ator principal | Prioridade | Situação |
|---|---|---|---|---|
| RF01 | Buscar empresas por critérios | Usuário comercial, sistema integrador | Essencial | Implementado |
| RF02 | Consultar estabelecimento e empresa por CNPJ | Usuário comercial, sistema integrador | Essencial | Implementado |
| RF03 | Listar sócios de uma empresa | Usuário comercial, sistema integrador | Essencial | Implementado |
| RF04 | Consultar tabelas de códigos | Usuário comercial, sistema integrador | Desejável | Implementado |
| RF05 | Exportar resultado de busca em CSV | Usuário comercial | Desejável | Pendente |
| RF06 | Atualizar a base com a competência mais recente | Agendador de tarefas | Essencial | Implementado |
| RF07 | Tratar os arquivos de uma competência | Administrador | Essencial | Implementado |
| RF08 | Carregar os dados tratados no PostgreSQL | Administrador | Essencial | Implementado |
| RF09 | Verificar a situação da base | Administrador | Desejável | Pendente |

### Requisitos não funcionais

| Código | Requisito | Categoria | Situação |
|---|---|---|---|
| RNF01 | Tempo de resposta das buscas mais comuns | Desempenho | Implementado |
| RNF02 | Paginação obrigatória de listagens | Desempenho | Implementado |
| RNF03 | Nenhuma consulta varre a tabela inteira | Desempenho | Parcial |
| RNF04 | API somente leitura | Segurança | Implementado |
| RNF05 | Atualização mensal idempotente | Confiabilidade | Implementado |
| RNF06 | Erros padronizados e sem detalhes internos | Segurança, usabilidade | Parcial |
| RNF07 | Sem autenticação e escuta apenas em `localhost` | Segurança, implantação | Parcial |
| RNF08 | Instância reproduzível a partir do clone | Portabilidade | Parcial |

### Pendências conhecidas

O que falta nos requisitos *Parcial*, e a medição que ainda não foi feita:

- **RNF01:** só a busca por CNAE + UF + situação tem medição (60 ms na base completa). As buscas só por UF e só por situação ainda não foram medidas.
- **RNF03:** as consultas do RF03 têm índice em `indices.sql`, mas sem `EXPLAIN` conferido na base completa. O RF05 ainda não existe.
- **RNF06:** o `GlobalExceptionHandler` padroniza os erros de validação e de CNPJ como `{"campo": "mensagem"}`, mas o formato não traz o código do erro. Erros não previstos (banco fora do ar, código desconhecido num enum) e erros de rota (o `404` de rota inexistente e o `400` do Tomcat para `%2F`) caem no tratamento padrão do Spring Boot, em outro formato.
- **RNF07:** nenhuma configuração define `server.address`, então a API escuta em todas as interfaces. Falta `server.address=127.0.0.1` no `application.properties`.
- **RNF08:** a configuração local da API está em `application-local.properties` (fora do Git), e não em variáveis de ambiente, e o repositório não traz um modelo dele. Um clone novo também não recebe o `ddl-auto` que cria as tabelas (pré-condição do RF08).

---

## Requisitos funcionais

### Consulta

#### RF01. Buscar empresas por critérios

- **Ator:** usuário comercial, sistema integrador.
- **Necessidade:** quem prospecta precisa montar um perfil de cliente (setor, localização, porte, situação etc.) e obter a lista de empresas que o atendem, sem precisar conhecer o CNPJ de antemão. É a funcionalidade central da API.
- **Entradas:** filtros opcionais (atividade econômica, UF, município, situação cadastral, matriz ou filial, porte, faixa de capital social, período de início da atividade, optante do Simples ou do MEI, natureza jurídica), página e tamanho da página.
- **Processamento:**
  1. Valida os parâmetros.
  2. Busca os estabelecimentos que atendem a todos os filtros informados.
  3. Ordena por CNPJ e pagina.
- **Saída:** página de resultados, com o tamanho aplicado e a indicação de que existe próxima página (sem o total de resultados, para evitar uma contagem sobre dezenas de milhões de linhas). Cada item traz o CNPJ do estabelecimento em três campos (básico, ordem e dígito verificador, sem máscara; o básico leva à empresa no RF02), o nome fantasia, o CNAE principal, o município e a UF, a situação cadastral e os contatos. Os dados da empresa (razão social, porte, natureza jurídica, capital social e Simples/MEI) não vêm no item. Os campos que guardam código com descrição (CNAEs, município, país, motivo da situação cadastral, situação cadastral e matriz ou filial) saem como `{"codigo": ..., "descricao": ...}`.
- **Tratamento de erros e exceções:**
  - Parâmetro inválido (UF inexistente, CNAE malformado, intervalo de datas ou de capital social invertido, página negativa): a API responde `400` com o campo problemático.
  - Tamanho de página acima do máximo configurado: a API limita ao máximo e informa na resposta o tamanho aplicado.
  - Nenhum estabelecimento atende aos filtros: a resposta é uma lista vazia, sem erro.
- **Aceite:**
  - Dado estabelecimentos ativos e baixados em SP, quando busco só por UF=SP, então vêm só os ativos (RN01.2).
  - Dado um estabelecimento com os CNAEs secundários A e B, quando busco pelos secundários A e C, então ele aparece, porque basta um (RN01.6).
  - Dado um filtro com intervalo de datas invertido, quando busco, então a resposta é `400` e aponta o campo.
  - Quando peço um tamanho de página acima do máximo, então a resposta traz o tamanho máximo aplicado, sem erro.
- **Regras de negócio:** RN01.1 a RN01.10.
- **Requisitos relacionados:** RF02 (dados da empresa), RF05 (mesmos filtros), RF04 (origem dos valores dos filtros), RNF01, RNF02, RNF03.

#### RF02. Consultar estabelecimento e empresa por CNPJ

- **Ator:** usuário comercial, sistema integrador.
- **Necessidade:** depois de encontrar uma empresa, ou ao receber um CNPJ de outra fonte, o ator precisa ver todos os dados cadastrais disponíveis do estabelecimento em questão e da empresa a que ele pertence. Os dois são consultados separadamente.
- **Entradas:** o CNPJ completo (14 caracteres) para o estabelecimento, ou o CNPJ básico (8 caracteres) para a empresa. Os dois vão no caminho da URL, sem máscara.
- **Processamento:**
  1. Confere o formato e, no CNPJ completo, os dígitos verificadores.
  2. Localiza o estabelecimento ou a empresa.
- **Saída:**
  - Estabelecimento: nome fantasia, situação cadastral com data e motivo, data de início, CNAEs, endereço, contatos e o CNPJ básico da empresa.
  - Empresa: razão social, natureza jurídica, qualificação do responsável, capital social, porte, ente federativo e Simples/MEI.
- **Tratamento de erros e exceções:**
  - CNPJ com formato, máscara ou dígito verificador inválido: rejeitado antes de consultar o banco (RN02.1, RN02.2 e RN02.6).
  - Estabelecimento ou empresa que não está na base: não encontrado (RN02.5).
  - Empresa sem registro no Simples/MEI: o bloco do Simples/MEI sai nulo, sem erro (RN02.4).
- **Aceite:**
  - Dado um CNPJ completo existente, quando consulto o estabelecimento, então recebo seus dados e o CNPJ básico da empresa.
  - Dado um CNPJ completo com dígito verificador errado, quando consulto, então a resposta é `400`.
  - Dado uma matriz existente e uma filial que não existe, quando consulto o CNPJ da filial, então a resposta é `404`.
  - Dado uma empresa sem Simples/MEI, quando consulto a empresa, então a resposta é `200` com o bloco do Simples/MEI nulo.
- **Regras de negócio:** RN02.1 a RN02.6.
- **Requisitos relacionados:** RF01, RF03, RNF06.

#### RF03. Listar sócios de uma empresa

- **Ator:** usuário comercial, sistema integrador.
- **Necessidade:** descobrir quem são os sócios de uma empresa para chegar ao decisor.
- **Entradas:** CNPJ básico da empresa, sem máscara, no caminho da URL.
- **Processamento:**
  1. Confere o formato do CNPJ básico, como no RF02.
  2. Localiza a empresa.
- **Saída:** quadro societário, sem paginação, com tipo do sócio, nome ou razão social, qualificação, data de entrada, faixa etária e representante legal, quando houver. Os campos que guardam código com descrição (tipo do sócio, qualificação, faixa etária, país e qualificação do representante) saem como `{"codigo": ..., "descricao": ...}`.
- **Tratamento de erros e exceções:**
  - CNPJ básico inválido ou com máscara: rejeitado, como no RF02 (RN03.4).
  - Empresa inexistente na base: não encontrada (RN03.4).
  - Empresa sem sócios na base: lista vazia.
- **Aceite:**
  - Dado uma empresa com sócios, quando consulto o quadro societário, então recebo a lista ordenada pelo nome do sócio.
  - Dado uma empresa sem sócios na base, quando consulto, então recebo uma lista vazia, sem erro.
  - Dado um CNPJ básico que não existe na base, quando consulto, então a resposta é `404`.
- **Regras de negócio:** RN03.1 a RN03.5.
- **Requisitos relacionados:** RF02, RNF06.

#### RF04. Consultar tabelas de códigos

- **Ator:** usuário comercial, sistema integrador.
- **Necessidade:** os filtros do RF01 usam códigos (CNAE, município, natureza jurídica etc.). Um front-end precisa dos pares código e descrição para montar os campos de seleção, e o usuário precisa poder pesquisar pela descrição.
- **Entradas:** tabela escolhida (CNAE, município, natureza jurídica, qualificação de sócio, país ou motivo da situação cadastral), página, tamanho da página e, opcionalmente, um texto de busca. A tabela vai no caminho da URL (`/dominios/cnaes`, `/dominios/municipios`, `/dominios/naturezas`, `/dominios/qualificacoes`, `/dominios/paises` e `/dominios/motivos`), e o texto de busca no parâmetro `busca`.
- **Processamento:** consulta a tabela escolhida, aplicando a busca textual quando informada, e ordena pelo código.
- **Saída:** página com os pares código e descrição, com o tamanho aplicado e a indicação de que existe próxima página, como no RF01.
- **Tratamento de erros e exceções:**
  - Tabela que não está na lista: a API responde `404` e informa os nomes válidos.
  - Texto de busca com mais de 100 caracteres ou página negativa: a API responde `400` com o campo problemático.
  - Tamanho de página acima do máximo configurado: a API limita ao máximo e informa na resposta o tamanho aplicado.
  - Tabela ainda sem dados (base sem carga): a resposta é uma lista vazia, sem erro.
- **Aceite:**
  - Dado a tabela de CNAE, quando busco o texto "transporte", então vêm só os códigos cuja descrição contém o texto.
  - Dado o município `SAO PAULO`, quando busco "são paulo", então ele aparece (RN04.4).
  - Quando peço um tamanho de página acima do máximo, então o tamanho é limitado ao máximo (RNF02).
  - Quando peço uma tabela que não existe, então a resposta é `404`.
- **Regras de negócio:** RN04.1 a RN04.5.
- **Requisitos relacionados:** RF01, RNF02.
- **Decisão técnica:** [0004 — Tabelas de códigos em cache, com busca em memória](decisoes/0004-tabelas-de-codigos-em-cache-com-busca-em-memoria.md).
- **Limitação conhecida:** a tabela de municípios da Receita não traz a UF, então municípios com o mesmo nome em estados diferentes saem iguais.

#### RF05. Exportar resultado de busca em CSV

- **Ator:** usuário comercial.
- **Necessidade:** levar a lista de prospecção para outra ferramenta (planilha, CRM, automação) sem refazer a busca por páginas.
- **Entradas:** os mesmos filtros do RF01.
- **Processamento:**
  1. Confere se o total de resultados cabe no limite de exportação.
  2. Gera o CSV em UTF-8 e o envia aos poucos, sem carregar tudo em memória.
- **Saída:** arquivo CSV com a mesma lista que o RF01 devolveria.
- **Tratamento de erros e exceções:** resultado acima do limite de exportação: `422`, com o total encontrado e o pedido para refinar os filtros.
- **Aceite:**
  - Dado um filtro cujo resultado cabe no limite, quando exporto, então o CSV tem as mesmas linhas que a busca do RF01 devolveria.
  - Dado um filtro cujo resultado passa do limite, quando exporto, então a resposta é `422` com o total encontrado, e nenhum arquivo é gerado.
- **Regras de negócio:** RN05.1 a RN05.4.
- **Requisitos relacionados:** RF01.

### Carga de dados

#### RF06. Atualizar a base com a competência mais recente

- **Ator:** agendador de tarefas.
- **Necessidade:** a Receita publica uma pasta por mês (`2026-11`, `2026-12`...), sem dia fixo. A base precisa acompanhar essa publicação sem intervenção manual, então o agendador executa o script todo dia e ele só trabalha quando há novidade.
- **Entradas:** nenhuma obrigatória. Opções de teste: `--tables` e `--limit`.
- **Processamento:**
  1. Lista as competências publicadas e escolhe a mais recente (RN06.2).
  2. Confere se a competência está completa e estável (RN06.3).
  3. Confere o espaço em disco (RN06.4).
  4. Baixa e valida os ZIPs (RN06.5 e RN06.6).
  5. Trata os arquivos (RF07).
  6. Aplica a retenção (RN06.7).
  7. Registra tudo no log e encerra (RN06.8).
- **Saída:** CSVs tratados em `data/output/`, log da execução e código de saída.
- **Tratamento de erros e exceções:**
  - Competência incompleta ou em envio: termina sem baixar e tenta de novo no dia seguinte.
  - Competência já tratada e nenhum arquivo alterado: termina sem fazer nada.
  - Receita republicou um arquivo: só ele é baixado de novo e a saída é refeita.
  - Execução interrompida: retoma os downloads parciais e pula os CSVs já prontos.
  - Falha de rede persistente ou falta de espaço em disco: encerra com falha, sem baixar nada no caso do disco (RN06.8).
  - Execução de teste (`--tables` ou `--limit`): a competência não é marcada como concluída e a retenção não é aplicada (RN06.9).
- **Aceite:**
  - Dado uma competência com arquivo alterado há menos de 3 horas, quando o script roda, então nada é baixado e a saída é de sucesso.
  - Dado uma competência já tratada e sem arquivo alterado, quando o script roda de novo, então nada é refeito.
  - Dado que a Receita republicou um só arquivo, quando o script roda, então só esse arquivo é baixado de novo.
  - Dado um espaço em disco insuficiente, quando o script roda, então nada é baixado e a saída é de falha.
- **Regras de negócio:** RN06.1 a RN06.9.
- **Requisitos relacionados:** RF07, RNF05.

#### RF07. Tratar os arquivos de uma competência

- **Ator:** administrador (ou o RF06).
- **Necessidade:** os arquivos brutos da Receita têm problemas de formato (registros quebrados em várias linhas, codificação e acentos corrompidos, datas e números fora do padrão) que impedem a carga direta no banco. É preciso transformá-los em CSVs limpos e padronizados.
- **Entradas:** os ZIPs de uma competência.
- **Processamento:**
  1. Lê cada ZIP sem extraí-lo e identifica a tabela pelo nome do arquivo.
  2. Aplica as regras de limpeza (RN07.2 a RN07.6).
  3. Grava cada CSV de forma que uma interrupção não deixe arquivo incompleto (RN07.7).
  4. Gera o `relatorio_processamento.json` com as contagens por tabela e arquivo.
- **Saída:** CSVs tratados, pasta `_rejeitados/` e `relatorio_processamento.json`.
- **Tratamento de erros e exceções:**
  - Registro com número de colunas divergente: vai para `_rejeitados/` com o número da linha original, e o processamento continua (RN07.8).
  - ZIP corrompido: erro explícito, sem dados truncados (RN07.9).
  - Execução interrompida: com `--skip-existing`, a nova execução pula o que já foi gerado.
- **Aceite:**
  - Dado um registro com colunas a mais, quando trato o arquivo, então ele aparece em `_rejeitados/` com o número da linha original e os demais registros são processados.
  - Dado um ZIP corrompido, quando trato, então há um erro explícito e nenhum CSV final truncado.
  - Dado uma execução interrompida, quando rodo de novo com `--skip-existing`, então os CSVs já prontos não são refeitos.
- **Regras de negócio:** RN07.1 a RN07.9.
- **Requisitos relacionados:** RF06, RF08 (consome o relatório de contagens).

#### RF08. Carregar os dados tratados no PostgreSQL

- **Ator:** administrador.
- **Necessidade:** a API só consulta o banco, então os CSVs tratados precisam entrar no PostgreSQL de forma consistente. Uma competência nova substitui a anterior, sem misturar dados de duas competências. Como a carga completa leva muito tempo (dezenas de milhões de registros), uma carga interrompida precisa continuar de onde parou, em vez de recomeçar.
- **Pré-condição:** o esquema já existe, criado a partir das entidades JPA (a API cria as tabelas no primeiro start).
- **Entradas:** os CSVs tratados e o `relatorio_processamento.json` de uma competência (por padrão, a mais recente já tratada) e, opcionalmente, o `--force`, que recarrega mesmo com o banco atualizado.
- **Processamento:**
  1. Confere tudo antes de apagar qualquer coisa: tratamento completo e sem erros, conexão, tabelas existentes, CSVs presentes e `indices.sql`.
  2. Decide pelo estado gravado no próprio banco: nada a fazer, retomar, adotar a carga existente ou esvaziar e carregar (RN08.10).
  3. Quando precisa carregar do zero, esvazia as tabelas e registra o início da carga (RN08.2).
  4. Carrega os arquivos (RN08.2 e RN08.3).
  5. Compara a contagem de cada tabela com o `relatorio_processamento.json` (RN08.9).
  6. Descarta os registros órfãos do Simples (RN08.6), recria chaves e índices, aplica o `indices.sql`, atualiza as estatísticas e marca a carga como concluída.
- **Saída:** banco carregado com uma competência, registrada no estado da carga, e o log com os arquivos carregados, os tempos e os órfãos descartados.
- **Tratamento de erros e exceções:**
  - Algo faltando na conferência inicial: nada é apagado, e o script termina com código `1`.
  - Contagem divergente: a carga é interrompida antes de recriar chaves e índices e não é marcada como concluída. O erro aponta a tabela e a diferença, e os dados já carregados ficam no banco.
  - Falha ou queda no meio da carga: a execução seguinte retoma, pulando os arquivos já carregados e refazendo só o que não terminou.
  - Falha ao recriar uma chave ou um índice: os dados continuam carregados, e basta corrigir a causa e rodar de novo.
  - Enquanto a carga não termina, o banco fica incompleto (RN08.5), por isso ela roda fora do horário de uso.
- **Aceite:**
  - Dado um banco já carregado com a mesma competência e os mesmos arquivos, quando rodo a carga, então nada é feito.
  - Dado uma carga interrompida no meio, quando rodo de novo, então os arquivos já carregados são pulados e só o restante é carregado.
  - Dado uma tabela com contagem diferente da do relatório, quando a carga confere, então ela é interrompida antes de recriar chaves e índices, aponta a tabela e a diferença e não é marcada como concluída.
  - Dado um arquivo faltando antes de começar, quando rodo a carga, então nada é apagado e o código de saída é `1`.
- **Regras de negócio:** RN08.1 a RN08.10.
- **Requisitos relacionados:** RF07, RF09, RNF05.
- **Decisão técnica:** [0001 — Carga retomável com o estado no banco](decisoes/0001-carga-retomavel-com-estado-no-banco.md).

#### RF09. Verificar a situação da base

- **Ator:** administrador.
- **Necessidade:** saber qual competência está no banco, quando foi carregada e se a última carga terminou bem, sem precisar abrir o banco ou ler logs.
- **Entradas:** nenhuma.
- **Processamento:** lê o estado registrado da carga e as contagens das tabelas.
- **Saída:** competência carregada, data da última carga, quantidade de registros por tabela e resultado da última execução.
- **Tratamento de erros e exceções:** base ainda sem carga: a API informa que não há dados, em vez de falhar.
- **Aceite:**
  - Dado um banco sem nenhuma carga, quando consulto a situação, então a resposta informa que não há dados, sem erro.
  - Dado um banco carregado, quando consulto, então recebo a competência, a data da carga e a contagem por tabela, sem caminhos internos nem dados de conexão (RN09.1).
- **Regras de negócio:** RN09.1 e RN09.2.
- **Requisitos relacionados:** RF08, RNF06.

---

## Requisitos não funcionais

#### RNF01. Tempo de resposta das buscas mais comuns

- **Categoria:** desempenho.
- **Necessidade:** a busca é a operação mais usada e o usuário a refaz várias vezes ao ajustar o perfil de cliente, então a espera precisa ser curta mesmo sobre a base completa.
- **Requisito:** as buscas por UF, CNAE e situação respondem em até 2 segundos na base completa.
- **Implicação:** exige índices nessas colunas (`indices.sql`).
- **Verificação:** medir o tempo das buscas por UF, CNAE e situação na base completa.
- **Afeta:** RF01.

#### RNF02. Paginação obrigatória de listagens

- **Categoria:** desempenho.
- **Necessidade:** uma listagem sem limite, sobre dezenas de milhões de registros, derrubaria a API e o cliente.
- **Requisito:** toda listagem é paginada, com tamanho máximo configurável (`prospeccao.paginacao.tamanho-maximo`). A exceção é o quadro societário do RF03 (RN03.5).
- **Verificação:** pedir uma página acima do máximo e conferir que o tamanho é limitado.
- **Afeta:** RF01, RF04.

#### RNF03. Nenhuma consulta varre a tabela inteira

- **Categoria:** desempenho.
- **Necessidade:** a base tem dezenas de milhões de estabelecimentos, e uma varredura completa torna a consulta inviável.
- **Requisito:** nenhuma consulta pode depender de varrer a tabela inteira sem filtro.
- **Verificação:** conferir os planos de execução (`EXPLAIN`) das consultas.
- **Afeta:** RF01, RF03, RF05.

#### RNF04. API somente leitura

- **Categoria:** segurança.
- **Necessidade:** a base é uma cópia dos dados da Receita e só muda pela carga. Escrita via API corromperia a fidelidade com a fonte.
- **Requisito:** nenhuma operação de escrita sobre os dados é exposta.
- **Verificação:** a API não expõe métodos `POST`, `PUT`, `PATCH` ou `DELETE` sobre os dados.
- **Afeta:** RF01 a RF05 e RF09.

#### RNF05. Atualização mensal idempotente

- **Categoria:** confiabilidade.
- **Necessidade:** o agendador roda todo dia e as execuções podem ser interrompidas, então repetir uma execução não pode causar dano.
- **Requisito:** rodar a atualização de novo não duplica nem corrompe dados.
- **Verificação:** rodar a atualização duas vezes seguidas e comparar as contagens; interromper e retomar.
- **Afeta:** RF06, RF08.

#### RNF06. Erros padronizados e sem detalhes internos

- **Categoria:** segurança e usabilidade.
- **Necessidade:** quem integra precisa tratar erros de forma previsível, e a resposta não pode vazar caminhos, consultas ou dados de conexão.
- **Requisito:** os erros seguem um formato padronizado (código, mensagem e campo) e não expõem detalhes internos.
- **Verificação:** provocar erros de validação e de banco e conferir o formato e a ausência de stack trace e de caminhos.
- **Afeta:** todos os RF de consulta (RF01 a RF05) e RF09.

#### RNF07. Sem autenticação e escuta apenas em `localhost`

- **Categoria:** segurança e implantação.
- **Necessidade:** a API é de uso interno (ver Premissas). Sem autenticação, o que protege a instância é não expô-la.
- **Requisito:** a API não tem autenticação nem cota, e a configuração padrão escuta apenas em `localhost`.
- **Verificação:** subir com a configuração padrão e confirmar que ela não aceita conexões de outras máquinas.
- **Afeta:** toda a API.

#### RNF08. Instância reproduzível a partir do clone

- **Categoria:** portabilidade.
- **Necessidade:** o repositório é aberto, e qualquer pessoa deve conseguir rodar a própria instância sem segredos embutidos.
- **Requisito:** a conexão com o banco vem de variáveis de ambiente (`PGHOST`, `PGUSER` e `PGPASSWORD` nos scripts de carga), e nada sensível vai para o repositório.
- **Verificação:** clonar, definir as variáveis e subir a API; conferir que o repositório não tem credenciais.
- **Afeta:** toda a API e os scripts de carga.

---

## Fora de escopo

Enriquecimento com fontes além da Receita (site, redes sociais, faturamento), pontuação ou recomendação automática de leads, gestão de funil e histórico de contato, e envio de e-mails ou mensagens.
