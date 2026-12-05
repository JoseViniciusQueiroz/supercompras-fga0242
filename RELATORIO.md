# Relatório do grupo: Compras Coletivas de Supermercado

**Grupo:** _(nome do grupo)_
**Integrantes (8):** _(nome, matrícula, @usuário no Git)_

> Este relatório é o seu roteiro para a defesa oral. Preencha com **fatos verificáveis** (hashes de commit, nomes de testes). Ele não substitui o domínio individual do código.

## 1. Visão geral da arquitetura

_Em até 10 linhas: antes (o legado) e depois (suas classes e responsabilidades). Um diagrama simples é bem-vindo._

## 2. Code smells e refatorações

| # | Smell encontrado (nome do catálogo) | Onde estava | Refatoração aplicada (nome) | Teste que protegeu | Commit |
|---|---|---|---|---|---|
| 1 | Método Longo (*Long Method*) | `SistemaCompras.fecharRodada()`: ~90 linhas, e a soma das listas por SKU dividia o método com cotação, compra, frete e rateio | Extrair Classe (*Extract Class*) → `Lote`; Extrair Método (*Extract Method*) → `Lote.somarLista` | `LoteTest` (os 6 testes) | `32772bd` |
| 2 | Campo Público (*Public Field*) / Exposição de estrutura interna | `SistemaCompras.listas` era `public Map` mutável | Encapsular Campo (*Encapsulate Field*) + Extrair Classe (*Extract Class*) → `ListasPendentes`, que expõe só `registrar`, `todas()` (visão `unmodifiableMap`), `estaVazia()` e `limpar()` | `IdentificadorCompradorTest`, `ListaUnicaPorCompradorTest`, `LogDeRejeicaoTest` (31 testes verdes antes e depois, sem alterar testes) | `b0d5192` |
| 3 | Responsabilidades Misturadas (*Divergent Change*) | `receberLista` misturava impressão, validação e armazenamento | Extrair Classe → `ValidadorComprador` (RN-01), `ValidadorItens` (RN-02) e `ListasPendentes`; `receberLista` ficou só com a barricada e o log | os mesmos testes acima | `9d24f86`, `17aab2b`, `b0d5192` |
| 4 | Textos Mágicos (*Magic Strings*) | mensagens de rejeição escritas inline no `ValidadorItens` | Substituir Literal por Constante Nomeada (`MSG_SKU_INVALIDO`, `MSG_TAMANHO_INVALIDO` etc.) + Extrair Método (`copiarAteOLimite`) | `ItensDaListaTest`, `ListaHostilTest` | `bfe2f68` |
| 5 | Saída no console como log (`System.out`) | `receberLista` imprimia a entrada bruta com `System.out.println` | Substituir por `java.util.logging` (`LOG.warning`) com mensagem genérica | `LogDeRejeicaoTest` | `891b817` |
| 6 | SQL concatenado com dado do usuário | `PedidoRepositorioJdbc.buscarPorComprador` concatenava o ID no SQL | Substituir por consulta parametrizada com `PreparedStatement` | `PedidoRepositorioJdbcTest.buscarPorCompradorNaoExponePedidosComSqlInjection` | `71bf968`, `a48f893` |
| 7 | Exceção engolida (`printStackTrace`) | Falha SQL em `buscarPorComprador` era impressa e retornava lista vazia | Lançar `PersistenciaException` com a `SQLException` como causa | `BuscaPorCompradorSegurancaTest.buscaConverteFalhaSqlEmPersistenciaExceptionComCausa` | `a48f893`, `497c8c6` |
| 8 | Vazamento de recurso JDBC | `Statement` e `ResultSet` da busca não eram fechados | Aplicar `try-with-resources` a consultas e resultados | `BuscaPorCompradorSegurancaTest.buscaFechaTodosOsRecursosEDeixaAbertaAConexao`, `buscaFechaTodosOsRecursosQuandoConsultaFalha` | `a48f893`, `497c8c6` |
| 9 | Método Longo (*Long Method*) | `buscarPorComprador` mapeava pedidos, carregava itens e protegia mapas no mesmo método | Extrair Métodos (`mapearPedido`, `carregarItens`, `tornarMapasImutaveis`) | `PedidoRepositorioJdbcTest` (mesmos testes, sem alteração na refatoração) | `6bc6bc2` |

## 3. TDD: regra por regra

| Regra | Teste(s) que a especificam | Commit vermelho (`test:`) | Commit verde (`feat:`/`fix:`) | Refatoração posterior |
|---|---|---|---|---|
| RN-01 | `IdentificadorCompradorTest` (16 testes: nulo, vazio, limites 2/3/30/31, maiúscula, espaço, acento, `_`/`-` no início, `"ana\n"`, dígitos arábicos) | `ee118b8` (antes: caracterização `0dce650`) | `9d24f86` | `b0d5192` (extrai `ListasPendentes`) |
| RN-02 | `ListaUnicaPorCompradorTest`, `LogDeRejeicaoTest`, `ItensDaListaTest` (SKU, quantidade, tamanho, nulos), `ListaHostilTest` (sem rastro, mensagem e log sem o SKU, mapa alterado depois, `get()` mentiroso, valor que muda a cada leitura, mapa que falha, mapa infinito) | `1294904`, `35061a7`, `f50bee2`, `6186cd1`, `9af2d5b` (antes: caracterização `ae2b99d`) | `7b9fb0b`, `891b817`, `17aab2b`, `a341ad9` | `b0d5192`, `bfe2f68` |
| RN-03 | `LoteTest`: `loteEntregueNaCotacaoEImutavel`, `loteEntregueAoFreteEACompraTambemEImutavel`, `loteRecusaQualquerFormaDeAlteracao` | `737991d` | `7043e55` | `32772bd` (extrai a classe `Lote`) |
| RN-04 | | | | |
| RN-05 | | | | |
| RN-06 | | | | |
| RN-07 | | | | |
| RN-08 | | | | |
| RN-09 | | | | |
| RN-10 | (parcial, Dupla 1) `FecharRodadaSemListasTest`; (Mariiana) `PersistenciaRodadaTest`: ordenação, continuidade após falhas e agregação com contexto (integração final pendente) | `fa4d51f`, `0b2da53` | `345f026`, `67777d8` | `6bc6bc2` |
| RN-11 | (Dupla 1, log) `LogSeguroTest`; (Mariiana) `PedidoRepositorioJdbcTest` e `BuscaPorCompradorSegurancaTest`: ID inválido/injeção, falha SQL e recursos JDBC | `6792c03`, `71bf968` | `398fb98`, `a48f893` | `6bc6bc2`, `6e453b0` |
| RN-12 | (Miguel) `PedidoRepositorioJdbcTest`; (Mariiana) `PedidoRepositorioJdbcTest` e `BuscaPorCompradorSegurancaTest`: rollback, mapas imutáveis, causa SQL e fechamento de recursos | `818783f` | `0962718` | `6bc6bc2` |

**Caracterização antes do vermelho (RN-03).** Os commits `7418e51`, `9cd26fe` e `86994e7` registram o comportamento do legado (soma por SKU, mesmo lote para todos os mercados e o lote **mutável**). Eles nascem **verdes de propósito**: descrevem o que o código já faz e não fazem parte do ciclo vermelho → verde. O vermelho da RN-03 é o `737991d`, que descreve a regra e falha no legado. Os testes de soma (`somaQuantidadesDoMesmoSkuEntreCompradores`, `loteDeUmaUnicaListaTemAsMesmasQuantidadesDaLista` e `todosOsMercadosRecebemOMesmoLote`) continuaram passando depois da regra, porque `Map.equals` compara o conteúdo, não a classe do mapa.

## 4. Defesas: técnica, lugar, ataque e teste

| Técnica defensiva | Onde foi aplicada | Problema que evita | Teste que ataca a defesa | Custo / efeito colateral |
|---|---|---|---|---|
| Barricada | `SistemaCompras.receberLista` → `ListasPendentes.registrar`: tudo o que entra é validado ali; dali para dentro o código confia nos dados | Lixo e ataques entrando no sistema (ID ou SKU inválido, quantidade absurda, mapa hostil) | `IdentificadorCompradorTest`, `ItensDaListaTest`, `ListaHostilTest` | Validação em toda chamada (regex + cópia de até 20 itens): custo desprezível |
| Fail fast / pré-condição | `fecharRodada()` sem listas lança `IllegalStateException` antes de cotar | Rodada "vazia" cotando e comprando lote vazio | `FecharRodadaSemListasTest` | Nenhum |
| Asserção | | | | |
| Exceção com contexto | `PersistenciaRodada.salvar`: agrega falhas de persistência com protocolo e mercado | Falha de um pedido escondida ou interrompendo os salvamentos seguintes | `PersistenciaRodadaTest.continuaAposFalhasEAgregaExcecoesComContexto` | Execução continua para os demais pedidos; erros são propagados ao final |
| Cópia defensiva / imutabilidade | Lote entregue aos mercados em `cotarPrecosUnitarios`, `frete` e `comprar` (`Lote.quantidades()`, via `Collections.unmodifiableMap`) | O mercado é um sistema externo e não confiável. Com o `TreeMap` mutável e compartilhado, um mercado hostil alterava o lote que os mercados seguintes cotavam e compravam | `LoteTest`: `loteEntregueNaCotacaoEImutavel`, `loteEntregueAoFreteEACompraTambemEImutavel`, `loteRecusaQualquerFormaDeAlteracao` (dublê `MercadoDuble` em modo hostil) | Quase nenhum: é uma visão O(1), sem cópia. A proteção depende de o `TreeMap` interno não escapar da classe `Lote`. Não foi usado `Map.copyOf` porque ele não mantém a ordem dos SKUs |
| Cópia defensiva / imutabilidade (lista recebida) | `ValidadorItens.copiarEValidar`: lê o `entrySet()` uma vez (chave e valor lidos uma única vez), valida a **cópia** e guarda `Map.copyOf` | Chamador alterando o mapa depois do envio (até em outra thread) ou mapa malicioso (TOCTOU: o validado ≠ o guardado) | `ListaHostilTest`: `alterarOMapaDepoisDeEnviarNaoMudaOLote`, `mapaQueMenteNoGetNaoEngana`, `entradaQueMudaOValorACadaLeituraGuardaOValorValidado` | Uma cópia de até 20 entradas por lista |
| Cópia defensiva / imutabilidade (pedidos lidos) | `PedidoRepositorioJdbc.buscarPorComprador`: cópias defensivas não modificáveis de `itens` e `valoresPorSku` | Chamador alterando os mapas do pedido retornado | `PedidoRepositorioJdbcTest.pedidoBuscadoExponeMapasInmutables` | Uma cópia de cada mapa do pedido lido |
| `try-with-resources` | `PedidoRepositorioJdbc.buscarPorComprador`: `PreparedStatement` e `ResultSet` da busca e dos itens | Recurso JDBC vazando, inclusive quando a consulta falha | `BuscaPorCompradorSegurancaTest.buscaFechaTodosOsRecursosEDeixaAbertaAConexao`, `buscaFechaTodosOsRecursosQuandoConsultaFalha` | Fechamento automático dos recursos; a conexão permanece com o chamador |
| Consulta parametrizada | `PedidoRepositorioJdbc.buscarPorComprador`: `SQL_SELECT_PEDIDOS` e `SQL_SELECT_ITENS` com parâmetros | ID hostil interpretado como comando SQL ou alterando dados | `PedidoRepositorioJdbcTest.buscarPorCompradorNaoExponePedidosComSqlInjection`, `BuscaPorCompradorSegurancaTest.tentativaDeSqlHostilNaoAlteraPedidos` | Praticamente nenhum |
| Log seguro | `receberLista` registra `WARNING` com mensagem **genérica e constante** (nunca a entrada); `LogSeguro.limpar` neutraliza quebras de linha em textos externos (nome de mercado) | *Log injection* (forjar linhas falsas com `\n`) e vazamento de dado sensível no log | `LogDeRejeicaoTest.logNaoRepeteAEntradaBrutaNemQuebraLinha`, `ListaHostilTest.logDaRejeicaoNaoContemOSkuNemQuebraLinha`, `LogSeguroTest` | Mensagens menos detalhadas para quem depura (não dizem qual valor falhou) |

## 5. Onde NÃO aplicamos defesa (e por quê)

_Defesa em excesso também é defeito. Cite pelo menos três lugares onde o grupo decidiu **não** validar ou **não** capturar algo, com a justificativa._

- **(Dupla 1) `LogSeguro` não mexe em aspas, `;` ou SQL.** Ele só troca o que quebra linha. Proteger contra SQL é trabalho das consultas parametrizadas (RN-11, Dupla 4); "limpar" o nome aqui alteraria o dado sem ganho de segurança.
- **(Dupla 1) `ListasPendentes`, `Lote` e o resto do código não revalidam as listas.** A validação acontece uma vez, na barricada (`receberLista`); dentro dela os dados já são confiáveis e imutáveis. Revalidar seria custo e duplicação sem proteção extra.
- **(Dupla 1) `Error` nunca é capturado no `ValidadorItens`.** Só `RuntimeException` vinda do mapa vira `EntradaInvalidaException`; um `Error` é problema da JVM, não "entrada ruim", e precisa propagar.

## 6. Decisões difíceis e divergências do grupo

_Pelo menos duas decisões em que houve discordância, as alternativas e o critério usado._

- **(Dupla 1) Mapa que lança exceção durante a leitura.** Alternativas: deixar a exceção do mapa propagar, ou convertê-la em `EntradaInvalidaException`. Escolhemos converter: para quem chama o sistema, um mapa que falha é uma entrada inválida, e a RN-02 exige que entrada inválida lance `EntradaInvalidaException` sem deixar rastro.
- **(Dupla 1) Contar entradas lidas ou SKUs distintos para o limite de 20.** Contar SKUs distintos deixaria um mapa infinito que repete o mesmo SKU travar o sistema. Contamos **entradas lidas** e paramos na 21ª (`mapaInfinitoQueRepeteOMesmoSkuERejeitadoRapidamente`).

## 7. Limitações conhecidas

_O que o sistema ainda não protege. Honestidade vale ponto na defesa._

- **(Dupla 1)** `receberLista` não é sincronizado: duas threads enviando listas ao **mesmo** `SistemaCompras` ao mesmo tempo não são suportadas (a RN-02 trata o mapa recebido como não confiável, mas não exige um sistema concorrente).

## 8. Quem fez o quê

| Integrante | Principais contribuições (commits, testes, partes do código) |
|---|---|
| Mariiana (Git: Maryyscreuza) | RN-11: `PedidoRepositorioJdbcTest` e `BuscaPorCompradorSegurancaTest`; busca JDBC parametrizada, validação RN-01, tratamento de `SQLException` e fechamento de recursos. RN-12: mapas imutáveis nos pedidos retornados. RN-10: `PersistenciaRodada` e `PersistenciaRodadaTest` (integração final pendente). Commits: `71bf968`, `a48f893`, `818783f`, `0962718`, `0b2da53`, `67777d8`, `6bc6bc2`, `497c8c6`, `6e453b0`. |