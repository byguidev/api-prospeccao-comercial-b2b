# Regras de negócio

Este documento reúne as regras de negócio da API de Prospecção Comercial B2B: as condições e os limites que cada funcionalidade respeita. O que cada funcionalidade faz, quem a usa e os requisitos não funcionais estão em [requisitos.md](requisitos.md).

As regras são numeradas como `RNxx.y`, em que `xx` é o número do requisito funcional (RFxx) a que a regra pertence. Quando uma regra depende de um requisito não funcional, ele aparece pelo código `RNFxx`. Os códigos são estáveis: não são renumerados nem reaproveitados.

Aqui ficam só as regras que valem independente da tecnologia. O como e o porquê técnico (paralelismo, formato de arquivos temporários, tabelas de controle) estão em [decisoes/](decisoes/README.md).

## Sumário

| Grupo | Requisito funcional | Regras |
|---|---|---|
| Consulta | RF01. Buscar empresas por critérios | RN01.1 a RN01.10 |
| Consulta | RF02. Consultar estabelecimento e empresa por CNPJ | RN02.1 a RN02.6 |
| Consulta | RF03. Listar sócios de uma empresa | RN03.1 a RN03.5 |
| Consulta | RF04. Consultar tabelas de códigos | RN04.1 a RN04.5 |
| Consulta | RF05. Exportar resultado de busca em CSV | RN05.1 a RN05.4 |
| Carga de dados | RF06. Atualizar a base com a competência mais recente | RN06.1 a RN06.9 |
| Carga de dados | RF07. Tratar os arquivos de uma competência | RN07.1 a RN07.9 |
| Carga de dados | RF08. Carregar os dados tratados no PostgreSQL | RN08.1 a RN08.10 |
| Carga de dados | RF09. Verificar a situação da base | RN09.1 e RN09.2 |

---

## Consulta

### RF01. Buscar empresas por critérios

- **RN01.1.** Todos os filtros são opcionais e se combinam (a busca traz só os estabelecimentos que atendem a todos os informados). Os filtros disponíveis são: atividade econômica (CNAE principal ou secundário), UF, município, situação cadastral, matriz ou filial, porte, faixa de capital social, período de início da atividade, optante do Simples ou do MEI, natureza jurídica.
- **RN01.2.** Sem filtro de situação cadastral, a busca traz só estabelecimentos ativos. Quem quiser outras situações precisa pedi-las.
- **RN01.3.** Sem filtro de matriz ou filial, a busca traz os dois tipos.
- **RN01.4.** Cada estabelecimento é um resultado. Uma empresa com 50 filiais aparece 50 vezes, e o filtro de matriz ou filial serve para restringir quando for o caso.
- **RN01.5.** O CNPJ completo é a junção de CNPJ básico, ordem e dígito verificador.
- **RN01.6.** O CNAE secundário é um campo com vários códigos separados por vírgula. Informados vários CNAEs secundários, basta o estabelecimento ter um deles (ou), e não todos.
- **RN01.7.** A ordenação é sempre por CNPJ, para a paginação não repetir nem perder itens, e não pode ser alterada pelo cliente.
- **RN01.8.** Toda listagem é paginada, e o tamanho máximo de página é configurável (RNF02). A resposta não traz o total de resultados, só se há próxima página.
- **RN01.9.** Os filtros usam só os códigos. No resultado, cada código com descrição (CNAE principal e secundários, município, país, motivo da situação cadastral, situação cadastral e matriz ou filial) sai como um objeto com as chaves `codigo` e `descricao`. Código ausente da tabela de apoio mantém o código e sai com descrição nula; campo sem código sai nulo.
- **RN01.10.** O item da busca não traz os dados da empresa, só o CNPJ básico dela, sem máscara, que leva à consulta da empresa (RN02.5). Os filtros sobre a empresa (porte, capital social, natureza jurídica, Simples/MEI) continuam valendo.

### RF02. Consultar estabelecimento e empresa por CNPJ

- **RN02.1.** O CNPJ completo, que identifica o estabelecimento, vai no caminho da URL, obrigatoriamente sem máscara, com 14 caracteres: 12 alfanuméricos (o formato com letras adotado pela Receita em 2026) e 2 dígitos verificadores numéricos. Letra minúscula vale como maiúscula. Ponto, traço ou espaço tornam o CNPJ inválido (`400`). A barra da máscara divide o caminho, então o pedido não casa com nenhuma rota (`404`).
- **RN02.2.** Os dígitos verificadores do CNPJ completo são conferidos antes de qualquer consulta ao banco. O CNPJ básico não tem dígito verificador próprio (RN02.6).
- **RN02.3.** Os códigos de CNAE, município, motivo e país (estabelecimento) e de natureza jurídica, qualificação do responsável e porte (empresa) vêm acompanhados da descrição. As opções do Simples e do MEI saem só com o código.
- **RN02.4.** A ausência de registro no Simples/MEI é comum e não é erro.
- **RN02.5.** Estabelecimento e empresa são consultados separadamente. O CNPJ completo identifica o estabelecimento, em `/estabelecimentos/{cnpj}`, e o CNPJ básico identifica a empresa, em `/empresas/{cnpjBasico}`. A resposta do estabelecimento tem o mesmo formato de um item da busca do RF01 e não traz a empresa, só o CNPJ básico dela. A consulta do estabelecimento é pelo CNPJ completo: filial inexistente é `404`, mesmo que a matriz exista. Empresa fora da base também é `404`.
- **RN02.6.** O CNPJ básico vai no caminho da URL, obrigatoriamente sem máscara, com 8 caracteres alfanuméricos. Letra minúscula vale como maiúscula. Ponto, traço ou espaço o tornam inválido (`400`), e um CNPJ completo no lugar dele também. Como não há dígito verificador, só o formato é conferido antes do banco, e caracteres repetidos são aceitos (`00000000` é um CNPJ básico real).

### RF03. Listar sócios de uma empresa

- **RN03.1.** Os sócios pertencem à empresa, não a um estabelecimento. Por isso a lista é consultada pela empresa (CNPJ básico), e não pelo CNPJ da matriz ou de uma filial.
- **RN03.2.** O tipo do sócio é pessoa jurídica, pessoa física ou estrangeiro.
- **RN03.3.** O CPF dos sócios pessoa física já vem mascarado da Receita, e a API o mantém assim, sem tentar reconstituí-lo nem aceitá-lo como filtro.
- **RN03.4.** A validação do CNPJ básico e os códigos de erro seguem a RN02.6. Empresa fora da base é `404`.
- **RN03.5.** A lista não é paginada, porque o quadro societário de uma empresa é curto, e sai ordenada pelo nome do sócio. Sem representante legal, o bloco do representante sai nulo.

### RF04. Consultar tabelas de códigos

- **RN04.1.** As tabelas disponíveis são CNAE, município, natureza jurídica, qualificação de sócio, país e motivo da situação cadastral.
- **RN04.2.** A listagem é paginada (RNF02), e a busca textual é opcional.
- **RN04.3.** Como essas tabelas mudam pouco, a API pode mantê-las em cache até a próxima carga (RF08). O cache é renovado por prazo, e a [decisão 0004](decisoes/0004-tabelas-de-codigos-em-cache-com-busca-em-memoria.md) explica a escolha.
- **RN04.4.** A busca textual ignora acentos e maiúsculas e traz as descrições que contêm o texto informado. Busca em branco não filtra.
- **RN04.5.** A ordenação é sempre pelo código e não pode ser alterada pelo cliente.

### RF05. Exportar resultado de busca em CSV

- **RN05.1.** Os filtros e o resultado são os mesmos do RF01, inclusive as regras de situação cadastral e de matriz ou filial (RN01.2 e RN01.3).
- **RN05.2.** O limite de exportação é configurável.
- **RN05.3.** O limite é conferido antes de gerar o arquivo.
- **RN05.4.** O CSV é gerado em UTF-8 e enviado em partes (streaming), sem carregar o resultado inteiro em memória.

---

## Carga de dados

### RF06. Atualizar a base com a competência mais recente

- **RN06.1.** O script roda todo dia e só trabalha quando há novidade, porque a Receita não tem dia fixo de publicação.
- **RN06.2.** A competência a processar é sempre a mais recente publicada, identificada pela pasta `AAAA-MM`.
- **RN06.3.** Uma competência só é aceita quando está completa (as 10 tabelas) e estável, ou seja, sem arquivo alterado nas últimas 3 horas.
- **RN06.4.** Antes de baixar, é preciso haver espaço em disco para cerca de 8 GB de ZIPs e 35 GB de CSVs.
- **RN06.5.** Cada arquivo só é aceito depois de validados o tamanho e o CRC. Um download corrompido nunca é usado ([decisão 0003](decisoes/0003-download-incremental-dos-arquivos-da-receita.md)).
- **RN06.6.** Sem mudança nos arquivos, nada é refeito, e se um arquivo mudou, só ele é baixado de novo (a atualização é idempotente, RNF05). A mudança é detectada como descrito na [decisão 0003](decisoes/0003-download-incremental-dos-arquivos-da-receita.md).
- **RN06.7.** A retenção mantém uma competência em `data/raw/` e duas em `data/output/`, e só remove pastas no formato `AAAA-MM`.
- **RN06.8.** Tudo é registrado em `data/logs/atualizar_receita.log`. O código de saída é `0` em sucesso, incluindo os casos em que não há nada a fazer, e `1` em falha de rede persistente ou falta de espaço.
- **RN06.9.** Execuções de teste (`--tables` ou `--limit`) não alteram o estado de conclusão nem a retenção.

### RF07. Tratar os arquivos de uma competência

- **RN07.1.** O ZIP é lido sem extração, e a tabela é identificada pelo nome do arquivo.
- **RN07.2.** Cada tabela recebe o cabeçalho que lhe corresponde.
- **RN07.3.** Registros quebrados em várias linhas são juntados.
- **RN07.4.** As datas ficam no formato `AAAAMMDD`.
- **RN07.5.** O capital social usa ponto como separador decimal, e os campos vazios viram `NULL`.
- **RN07.6.** A codificação e os acentos são corrigidos, mas só quando a correção é segura. Casos ambíguos, como `AM?LIA`, ficam como estão. O critério está na [decisão 0002](decisoes/0002-tratamento-dos-arquivos-da-receita.md).
- **RN07.7.** Uma execução interrompida nunca deixa um CSV incompleto com cara de pronto ([decisão 0002](decisoes/0002-tratamento-dos-arquivos-da-receita.md)).
- **RN07.8.** Registros rejeitados nunca interrompem o processamento e são sempre rastreáveis pela linha original.
- **RN07.9.** Um ZIP corrompido nunca gera dados truncados.

### RF08. Carregar os dados tratados no PostgreSQL

- **RN08.1.** O esquema deve existir antes da carga, criado a partir das entidades JPA.
- **RN08.2.** O esvaziamento das dez tabelas e o registro do início da carga acontecem juntos, ou nenhum dos dois. A carga em si não é uma transação única: cada arquivo entra inteiro ou não entra, e isso permite retomar uma carga interrompida sem refazer o que já entrou ([decisão 0001](decisoes/0001-carga-retomavel-com-estado-no-banco.md)).
- **RN08.3.** `estabelecimentos`, `socios` e `simples` dependem de `empresas`, mas os arquivos podem entrar em qualquer ordem. As chaves são recriadas e validadas no fim ([decisão 0001](decisoes/0001-carga-retomavel-com-estado-no-banco.md)).
- **RN08.4.** A competência nova substitui a anterior, e o banco guarda uma competência por vez. O esvaziamento acontece antes de qualquer carga, então a API nunca enxerga dados de duas competências misturados. Durante a carga, porém, ela enxerga só uma parte da nova (RN08.5).
- **RN08.5.** Enquanto a carga roda, as consultas não ficam bloqueadas, mas respondem sobre um banco incompleto e, nas tabelas grandes, sem chaves e índices: os resultados vêm parciais e as buscas lentas. Por isso a carga deve acontecer fora do horário de uso.
- **RN08.6.** Registro do Simples cujo CNPJ básico não existe em `empresas` é descartado antes de recriar a chave estrangeira. `estabelecimentos` e `socios` não passam por essa limpeza, porque a Receita não os publicou assim até hoje: se aparecerem, a recriação da chave falha e a carga para, com os dados mantidos.
- **RN08.7.** Os códigos das tabelas de apoio (município, CNAE, natureza, qualificação, país e motivo) são referências lógicas, sem chave estrangeira. A carga os mantém como vieram, e um código ausente da tabela de apoio não descarta o registro nem impede a carga.
- **RN08.8.** Os registros descartados ficam registrados por tabela em `carga_descartes`, e o log traz a quantidade e uma amostra dos CNPJs básicos.
- **RN08.9.** A conferência compara a contagem de cada tabela com o `relatorio_processamento.json`, que já desconta os rejeitados do RF07, somando os órfãos já descartados. Se alguma tabela divergir, a carga é interrompida antes de recriar chaves e índices e não é marcada como concluída, apontando a tabela e a diferença. Os dados já carregados permanecem, e só o `--force` recarrega do zero.
- **RN08.10.** O estado da carga fica gravado no próprio banco, e a competência e os arquivos carregados são identificados como descrito na [decisão 0001](decisoes/0001-carga-retomavel-com-estado-no-banco.md). O que fazer ao iniciar depende desse estado: mesma competência e mesmos arquivos com carga concluída, nada a fazer; carga incompleta, retoma pulando os arquivos já carregados; banco sem controle e com as contagens do relatório (carga manual anterior), adota sem recarregar; qualquer outro caso (competência nova, arquivo republicado ou `--force`), esvazia e carrega do zero.

### RF09. Verificar a situação da base

- **RN09.1.** A resposta não expõe caminhos internos do servidor nem dados de conexão (RNF06).
- **RN09.2.** Antes da primeira carga, a consulta não é um erro: a resposta informa que não há dados.
