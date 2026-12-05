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
| 6 | Método Longo / Responsabilidades misturadas | `SistemaCompras.fecharRodada()`: depois da RN-04, a cotação (chamadas ao mercado, cópia dos preços, validação e log) ocupava ~40 linhas do método | Extrair Classe (*Extract Class*) → `Cotador`; Extrair Método (*Extract Method*) → `copiaDosPrecosDoLote`, `nomeValido`, `precosValidos`, `freteValido` | `CotacaoTest` (os 21 testes) | `d952c45` |
| 7 | Aglomerado de Dados (*Data Clumps*) | Mercado, preços e frete andavam juntos em variáveis soltas, dentro do laço (`m`, `precos`, `frete`) e fora dele (`vencedor`, `melhorPrecos`, `melhorFrete`) | Introduzir Objeto Parâmetro (*Introduce Parameter Object*) → `record CotacaoValida` (dentro do laço; fora dele, ver item 11) | `CotacaoTest` | `d952c45` |
| 8 | `null` como sinal | A ausência de cotação era sinalizada com `precos = null` | Substituir `null` por `Optional` | `CotacaoTest.cotacaoNulaNaoVence` | `d952c45` |
| 9 | Variável de controle (*Control Flag*) | `boolean valida` alterado dentro do laço de validação dos preços | Substituir Variável de Controle por Retorno (*Replace Control Flag with Break/Return*) → `Cotador.precosValidos` | `CotacaoTest` (testes de preço) | `d952c45` |
| 10 | Inveja de Recursos (*Feature Envy*) | `SistemaCompras.fecharRodada()`: depois da RN-05, o cálculo do total (frete + Σ linhas arredondadas) usava só os dados da `CotacaoValida` | Mover Método (*Move Method*) → `CotacaoValida.total(lote)`; Extrair Método (*Extract Method*) → `CotacaoValida.valorDaLinha` | `TotalMercadoTest` (os 8 testes) | `dc698e2` |
| 11 | Aglomerado de Dados (*Data Clumps*) e Método Longo | `vencedor`, `melhorPrecos`, `melhorFrete` e `melhorTotal` eram atualizados juntos no laço de escolha do vencedor, dentro de `fecharRodada()` | Extrair Método (*Extract Method*) → `SistemaCompras.maisBarata`, que devolve uma única `CotacaoValida` | `TotalMercadoTest`, `CotacaoTest` | `dc698e2` |
| 12 | Condicional Complexa (*Complex Conditional*) e sentinela `null` | `SistemaCompras.maisBarata`: depois da RN-06, um laço com `melhor`/`melhorTotal` começando em `null` e uma condição de três partes (`null`, total menor, total igual e nome menor), que calculava `total.compareTo` duas vezes | Decompor Condicional (*Decompose Conditional*) em um `Comparator` nomeado → `CotacaoValida.porTotalENome(lote)`; Substituir Laço por Pipeline (*Replace Loop with Pipeline*) → `stream().min(...)` | `DesempateTest` (os 9 testes), `TotalMercadoTest` | `5d15f52` |

## 3. TDD: regra por regra

| Regra | Teste(s) que a especificam | Commit vermelho (`test:`) | Commit verde (`feat:`/`fix:`) | Refatoração posterior |
|---|---|---|---|---|
| RN-01 | `IdentificadorCompradorTest` (16 testes: nulo, vazio, limites 2/3/30/31, maiúscula, espaço, acento, `_`/`-` no início, `"ana\n"`, dígitos arábicos) | `ee118b8` (antes: caracterização `0dce650`) | `9d24f86` | `b0d5192` (extrai `ListasPendentes`) |
| RN-02 | `ListaUnicaPorCompradorTest`, `LogDeRejeicaoTest`, `ItensDaListaTest` (SKU, quantidade, tamanho, nulos), `ListaHostilTest` (sem rastro, mensagem e log sem o SKU, mapa alterado depois, `get()` mentiroso, valor que muda a cada leitura, mapa que falha, mapa infinito) | `1294904`, `35061a7`, `f50bee2`, `6186cd1`, `9af2d5b` (antes: caracterização `ae2b99d`) | `7b9fb0b`, `891b817`, `17aab2b`, `a341ad9` | `b0d5192`, `bfe2f68` |
| RN-03 | `LoteTest`: `loteEntregueNaCotacaoEImutavel`, `loteEntregueAoFreteEACompraTambemEImutavel`, `loteRecusaQualquerFormaDeAlteracao` | `737991d` | `7043e55` | `32772bd` (extrai a classe `Lote`) |
| RN-04 | `CotacaoTest`: `errorNaCotacaoPropaga`, `errorNoFretePropaga`, `mercadoIndisponivelNoFreteDesqualifica`, `runtimeExceptionNoFreteDesqualifica`, `freteDeCadaMercadoEConsultadoUmaVez`, `mercadoSemNomeEDesqualificado`, `mercadoComNomeEmBrancoEDesqualificado`, `mercadoSemPrecoParaUmSkuDoLoteEDesqualificado`, `precoZeroDesqualifica`, `precoAbaixoDeUmCentavoDesqualifica`, `precoNegativoDesqualifica`, `precoDeUmCentavoEValido`, `precoParaSkuForaDoLoteEIgnorado`, `precosValemNoInstanteEmQueOMercadoOsDevolve`, `freteNuloDesqualifica`, `freteNegativoDesqualifica`, `freteZeroEValido`, `desqualificacaoERegistradaEmLogEmUmaLinha` | `c3dd630` | `0bb80d0` | `d952c45` (extrai `Cotador` e `CotacaoValida`) |
| RN-05 | `TotalMercadoTest`: `totalDoLoteSomaItensEFrete`, `freteEntraNoTotalParaEscolherOVencedor`, `meioCentavoArredondaParaBaixoQuandoOVizinhoPorBaixoEPar`, `meioCentavoArredondaParaCimaQuandoOVizinhoPorCimaEPar`, `freteTambemEArredondado`, `precoEMultiplicadoPelaQuantidadeAntesDeArredondar`, `arredondaALinhaDoLoteENaoAParteDeCadaComprador`, `arredondaCadaSkuSeparadoENaoASoma` | `5ce513a` | `c2f7e14` | `dc698e2` (move o total para `CotacaoValida`) |
| RN-06 | `DesempateTest`: `ordemEmQueOsMercadosForamInformadosNaoImporta`, `comTresEmpatadosVenceOMenorNome`, `desempateSoEntreOsDeMenorTotal`, `empateNoTotalArredondadoIgnoraADiferencaAntesDeArredondar`, `nomeEComparadoComStringCompareToEMaiusculaVemAntes`, `nomeEComparadoCaractereACaractereENaoPeloNumero` | `ad6d950` | `74dbf36` | `5d15f52` (extrai a ordem para `CotacaoValida.porTotalENome`) |
| RN-07 | | | | |
| RN-08 | | | | |
| RN-09 | | | | |
| RN-10 | (parcial, Dupla 1) `FecharRodadaSemListasTest`: sem listas, logo após rodada bem-sucedida, lista rejeitada não conta | `fa4d51f` | `345f026` | |
| RN-11 | (parcial, Dupla 1, log) `LogSeguroTest`: `\n`, `\r`, controles, `\u2028`/`\u2029`, texto com aspas e SQL intacto, `null`, texto longo | `6792c03` | `398fb98` | |
| RN-12 | | | | |

**Caracterização antes do vermelho (RN-03).** Os commits `7418e51`, `9cd26fe` e `86994e7` registram o comportamento do legado (soma por SKU, mesmo lote para todos os mercados e o lote **mutável**). Eles nascem **verdes de propósito**: descrevem o que o código já faz e não fazem parte do ciclo vermelho → verde. O vermelho da RN-03 é o `737991d`, que descreve a regra e falha no legado. Os testes de soma (`somaQuantidadesDoMesmoSkuEntreCompradores`, `loteDeUmaUnicaListaTemAsMesmasQuantidadesDaLista` e `todosOsMercadosRecebemOMesmoLote`) continuaram passando depois da regra, porque `Map.equals` compara o conteúdo, não a classe do mapa.

**Caracterização antes do vermelho (RN-04).** O commit `f103a0d` registra a cotação do legado com 9 testes verdes. Três deles já correspondiam à regra e foram mantidos: `mercadoIndisponivelNaCotacaoNaoVence`, `runtimeExceptionNaCotacaoNaoVence` e `cotacaoNulaNaoVence`. Os outros seis registravam comportamentos errados: o legado engolia `Error` (`catch (Throwable)`), comprava de mercado sem preço para um SKU, aceitava preço zero e mercado sem nome, só consultava o frete do vencedor (depois da compra) e quebrava com frete nulo. No vermelho `c3dd630`, esses seis foram **invertidos** e passaram a descrever a regra.

**Caracterização antes do vermelho (RN-05).** O commit `5500775` registra o total do legado com 4 testes verdes. `totalDoLoteSomaItensEFrete` já correspondia à regra e foi mantido. Os outros três registravam comportamentos errados: o legado escolhia o vencedor **sem o frete**, arredondava meio centavo **para cima** (`Math.round` em `double`, não HALF_EVEN) e arredondava a **parte de cada comprador** em vez da linha do lote. No vermelho `5ce513a`, esses três foram **invertidos**, e entraram 4 testes novos: `1,015` (que não é exato em `double` e obriga o cálculo em `BigDecimal`), frete arredondado, preço × quantidade antes de arredondar e cada SKU arredondado separadamente. Os testes comparam o valor sem a escala, porque a escala 2 é da RN-09.

**Caracterização antes do vermelho (RN-06).** O commit `f580b8f` registra o desempate do legado com 5 testes verdes. Três já correspondiam à regra e foram mantidos: `menorTotalVenceMesmoComNomeMaior`, `empateComOMenorNomeInformadoPrimeiroVenceOMenorNome` (o legado acerta por coincidência, porque o menor nome veio primeiro) e `empateEComparadoNoTotalJaArredondado`. Os outros dois registravam o comportamento errado: no empate, vencia o **primeiro mercado informado**. No vermelho `ad6d950`, esses dois foram **invertidos** (`ordemEmQueOsMercadosForamInformadosNaoImporta`, `comTresEmpatadosVenceOMenorNome`), e entraram 4 testes novos: o desempate só entre os de menor total, o empate decidido no total **já arredondado** e dois casos de `String.compareTo` que não são a ordem "intuitiva" (`'M'` vem antes de `'m'`, e `"mercado-10"` vem antes de `"mercado-9"`).

**Frete consultado uma vez.** O legado chamava `vencedor.frete(lote)` só depois da compra, engolindo qualquer exceção. Na RN-04, o frete faz parte da validade da cotação: ele é consultado uma vez por mercado, durante a cotação, e o valor do vencedor é reaproveitado no rateio (`freteDeCadaMercadoEConsultadoUmaVez`).

## 4. Defesas: técnica, lugar, ataque e teste

| Técnica defensiva | Onde foi aplicada | Problema que evita | Teste que ataca a defesa | Custo / efeito colateral |
|---|---|---|---|---|
| Barricada | `SistemaCompras.receberLista` → `ListasPendentes.registrar`: tudo o que entra é validado ali; dali para dentro o código confia nos dados | Lixo e ataques entrando no sistema (ID ou SKU inválido, quantidade absurda, mapa hostil) | `IdentificadorCompradorTest`, `ItensDaListaTest`, `ListaHostilTest` | Validação em toda chamada (regex + cópia de até 20 itens): custo desprezível |
| Barricada (fronteira com o mercado) | `Cotador.cotar`: nada que o mercado devolve chega ao resto do sistema sem passar pela validação da RN-04 (nome, preços de todos os SKUs do lote ≥ 0,01, frete ≥ 0) | Mercado sem nome, sem um item, com preço zero/negativo ou frete nulo/negativo vencia a cotação e quebrava a compra ou o rateio | `CotacaoTest`: `mercadoSemNomeEDesqualificado`, `mercadoSemPrecoParaUmSkuDoLoteEDesqualificado`, `precoZeroDesqualifica`, `precoNegativoDesqualifica`, `freteNuloDesqualifica`, `freteNegativoDesqualifica` | Um mercado com um único SKU problemático é descartado por inteiro, como manda a regra |
| Captura seletiva de exceções | `Cotador.cotar`: `catch (MercadoIndisponivelException \| RuntimeException e)` | O legado capturava `Throwable` e escondia falhas da JVM (`OutOfMemoryError` etc.) como se fossem "mercado ruim" | `CotacaoTest`: `errorNaCotacaoPropaga`, `errorNoFretePropaga`, `runtimeExceptionNoFreteDesqualifica` | Um `Error` interrompe a rodada inteira, de propósito |
| Fail fast / pré-condição | `fecharRodada()` sem listas lança `IllegalStateException` antes de cotar | Rodada "vazia" cotando e comprando lote vazio | `FecharRodadaSemListasTest` | Nenhum |
| Asserção | | | | |
| Exceção com contexto | | | | |
| Cópia defensiva / imutabilidade | Lote entregue aos mercados em `cotarPrecosUnitarios`, `frete` e `comprar` (`Lote.quantidades()`, via `Collections.unmodifiableMap`) | O mercado é um sistema externo e não confiável. Com o `TreeMap` mutável e compartilhado, um mercado hostil alterava o lote que os mercados seguintes cotavam e compravam | `LoteTest`: `loteEntregueNaCotacaoEImutavel`, `loteEntregueAoFreteEACompraTambemEImutavel`, `loteRecusaQualquerFormaDeAlteracao` (dublê `MercadoDuble` em modo hostil) | Quase nenhum: é uma visão O(1), sem cópia. A proteção depende de o `TreeMap` interno não escapar da classe `Lote`. Não foi usado `Map.copyOf` porque ele não mantém a ordem dos SKUs |
| Cópia defensiva / imutabilidade (lista recebida) | `ValidadorItens.copiarEValidar`: lê o `entrySet()` uma vez (chave e valor lidos uma única vez), valida a **cópia** e guarda `Map.copyOf` | Chamador alterando o mapa depois do envio (até em outra thread) ou mapa malicioso (TOCTOU: o validado ≠ o guardado) | `ListaHostilTest`: `alterarOMapaDepoisDeEnviarNaoMudaOLote`, `mapaQueMenteNoGetNaoEngana`, `entradaQueMudaOValorACadaLeituraGuardaOValorValidado` | Uma cópia de até 20 entradas por lista |
| Cópia defensiva | Preços cotados (`Cotador.copiaDosPrecosDoLote`), copiados logo que o mercado os devolve, antes de chamar `frete`, e só para os SKUs do lote | O mercado podia alterar o próprio mapa de preços depois da cotação e mudar o valor cobrado no rateio. Cada preço é lido **uma única vez** e a validação roda sobre a cópia, então um mapa que devolve valores diferentes a cada `get` não passa na validação com um valor e entrega outro | `CotacaoTest`: `precosValemNoInstanteEmQueOMercadoOsDevolve`, `precoParaSkuForaDoLoteEIgnorado` | Uma cópia O(n) por mercado, onde n é o número de SKUs do lote |
| `try-with-resources` | | | | |
| Consulta parametrizada | | | | |
| Log seguro | `receberLista` registra `WARNING` com mensagem **genérica e constante** (nunca a entrada); `LogSeguro.limpar` neutraliza quebras de linha em textos externos (nome de mercado) | *Log injection* (forjar linhas falsas com `\n`) e vazamento de dado sensível no log | `LogDeRejeicaoTest.logNaoRepeteAEntradaBrutaNemQuebraLinha`, `ListaHostilTest.logDaRejeicaoNaoContemOSkuNemQuebraLinha`, `LogSeguroTest` | Mensagens menos detalhadas para quem depura (não dizem qual valor falhou) |
| Log da desqualificação (RN-04) | `Cotador.cotar`: `java.util.logging` (`WARNING`), mensagem fixa, sem dados do mercado | O legado usava `System.out` e concatenava `m.nome()`, um valor externo que pode conter quebra de linha (*log injection*) e que podia lançar exceção dentro do próprio `catch` | `CotacaoTest.desqualificacaoERegistradaEmLogEmUmaLinha` | O log não diz qual mercado foi desqualificado (ver seção 7) |

## 5. Onde NÃO aplicamos defesa (e por quê)

_Defesa em excesso também é defeito. Cite pelo menos três lugares onde o grupo decidiu **não** validar ou **não** capturar algo, com a justificativa._

- **(Dupla 1) `LogSeguro` não mexe em aspas, `;` ou SQL.** Ele só troca o que quebra linha. Proteger contra SQL é trabalho das consultas parametrizadas (RN-11, Dupla 4); "limpar" o nome aqui alteraria o dado sem ganho de segurança.
- **(Dupla 1) `ListasPendentes`, `Lote` e o resto do código não revalidam as listas.** A validação acontece uma vez, na barricada (`receberLista`); dentro dela os dados já são confiáveis e imutáveis. Revalidar seria custo e duplicação sem proteção extra.
- **(Dupla 1) `Error` nunca é capturado no `ValidadorItens`.** Só `RuntimeException` vinda do mapa vira `EntradaInvalidaException`; um `Error` é problema da JVM, não "entrada ruim", e precisa propagar.
- **`Error` na cotação e no frete (RN-04).** O `Cotador` não captura `Error`: é um problema da JVM, não do mercado, e tratá-lo como "mercado desqualificado" esconderia a falha e deixaria o sistema seguir em estado incerto.
- **Chaves extras no mapa de preços (RN-04).** Um SKU que não está no lote não é motivo para desqualificar o mercado: ele é simplesmente ignorado, porque a cópia percorre só os SKUs do lote.
- **Arredondamento do preço unitário (RN-04).** O preço pode ter qualquer número de casas decimais e não é arredondado na cotação. Arredondar aqui erraria centavos na RN-05, que arredonda `preço × quantidade`.

## 6. Decisões difíceis e divergências do grupo

_Pelo menos duas decisões em que houve discordância, as alternativas e o critério usado._

- **(Dupla 1) Mapa que lança exceção durante a leitura.** Alternativas: deixar a exceção do mapa propagar, ou convertê-la em `EntradaInvalidaException`. Escolhemos converter: para quem chama o sistema, um mapa que falha é uma entrada inválida, e a RN-02 exige que entrada inválida lance `EntradaInvalidaException` sem deixar rastro.
- **(Dupla 1) Contar entradas lidas ou SKUs distintos para o limite de 20.** Contar SKUs distintos deixaria um mapa infinito que repete o mesmo SKU travar o sistema. Contamos **entradas lidas** e paramos na 21ª (`mapaInfinitoQueRepeteOMesmoSkuERejeitadoRapidamente`).
- **Onde guardar o nome validado (RN-06): no `feat:` ou no `refactor:`.** As duas opções foram levantadas. Desempatar com `mercado.nome()` lido de novo seria o menor diff, mas um mercado hostil que devolvesse `null` na segunda chamada faria o `compareTo` lançar `NullPointerException` dentro de `fecharRodada()`. Guardar o nome só no `refactor:` mudaria o comportamento, o que um commit de refatoração não pode fazer. Critério: o `feat:` não pode introduzir defeito. O nome validado entrou no `feat:` `74dbf36`, como um componente a mais da `CotacaoValida`.

## 7. Limitações conhecidas

_O que o sistema ainda não protege. Honestidade vale ponto na defesa._

- **(Dupla 1)** `receberLista` não é sincronizado: duas threads enviando listas ao **mesmo** `SistemaCompras` ao mesmo tempo não são suportadas (a RN-02 trata o mapa recebido como não confiável, mas não exige um sistema concorrente).
- **Log da desqualificação sem o nome do mercado (RN-04).** O nome é um valor externo e não confiável. Quando o `LogSeguro` (RN-11) estiver na `main`, ele pode ser incluído com `LogSeguro.limpar(nome)`.
- **Preços mutáveis dentro da `CotacaoValida`.** O mapa copiado é um `HashMap` comum, e é ele que vai para `comprar(...)`. A RN-08 exige que esses preços sejam imutáveis. Essa mudança deve entrar com o teste da RN-08.
- **Nenhuma cotação válida.** `fecharRodada()` ainda lança `NullPointerException` quando todos os mercados são desqualificados. A RN-08 troca isso por `SemCotacaoValidaException`.
- **Pedidos ainda em `double`.** `getTotalLote()` já é o total do vencedor (RN-05) em `BigDecimal`, mas os valores de cada pedido ainda são calculados em `double` e divididos por igual. Por isso a soma dos pedidos pode não bater com o `totalLote` até a RN-07 (maior resto) entrar.
- **Nome do vencedor lido de novo no resultado.** Desde a RN-06, o desempate usa o nome validado e guardado na `CotacaoValida`. O resultado e os pedidos, porém, ainda chamam `vencedor.nome()`. Um mercado que devolve nomes diferentes a cada chamada passa na validação com um nome e aparece no resultado com outro. A troca por `CotacaoValida.nome()` precisa de um teste próprio, junto com a montagem do resultado (RN-09).
- **Nome que muda entre chamadas, sem teste.** Nenhum teste ataca um mercado cujo `nome()` muda a cada chamada. A defesa existe (o nome é lido uma vez, na cotação), mas não está provada por um teste.

## 8. Quem fez o quê

| Integrante | Principais contribuições (commits, testes, partes do código) |
|---|---|
| | |