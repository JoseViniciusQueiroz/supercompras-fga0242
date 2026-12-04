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

## 3. TDD: regra por regra

| Regra | Teste(s) que a especificam | Commit vermelho (`test:`) | Commit verde (`feat:`/`fix:`) | Refatoração posterior |
|---|---|---|---|---|
| RN-01 | | | | |
| RN-02 | | | | |
| RN-03 | `LoteTest`: `loteEntregueNaCotacaoEImutavel`, `loteEntregueAoFreteEACompraTambemEImutavel`, `loteRecusaQualquerFormaDeAlteracao` | `737991d` | `7043e55` | `32772bd` (extrai a classe `Lote`) |
| RN-04 | | | | |
| RN-05 | | | | |
| RN-06 | | | | |
| RN-07 | | | | |
| RN-08 | | | | |
| RN-09 | | | | |
| RN-10 | | | | |
| RN-11 | | | | |
| RN-12 | | | | |

**Caracterização antes do vermelho (RN-03).** Os commits `7418e51`, `9cd26fe` e `86994e7` registram o comportamento do legado (soma por SKU, mesmo lote para todos os mercados e o lote **mutável**). Eles nascem **verdes de propósito**: descrevem o que o código já faz e não fazem parte do ciclo vermelho → verde. O vermelho da RN-03 é o `737991d`, que descreve a regra e falha no legado. Os testes de soma (`somaQuantidadesDoMesmoSkuEntreCompradores`, `loteDeUmaUnicaListaTemAsMesmasQuantidadesDaLista` e `todosOsMercadosRecebemOMesmoLote`) continuaram passando depois da regra, porque `Map.equals` compara o conteúdo, não a classe do mapa.

## 4. Defesas: técnica, lugar, ataque e teste

| Técnica defensiva | Onde foi aplicada | Problema que evita | Teste que ataca a defesa | Custo / efeito colateral |
|---|---|---|---|---|
| Barricada | | | | |
| Fail fast / pré-condição | | | | |
| Asserção | | | | |
| Exceção com contexto | | | | |
| Cópia defensiva / imutabilidade | Lote entregue aos mercados em `cotarPrecosUnitarios`, `frete` e `comprar` (`Lote.quantidades()`, via `Collections.unmodifiableMap`) | O mercado é um sistema externo e não confiável. Com o `TreeMap` mutável e compartilhado, um mercado hostil alterava o lote que os mercados seguintes cotavam e compravam | `LoteTest`: `loteEntregueNaCotacaoEImutavel`, `loteEntregueAoFreteEACompraTambemEImutavel`, `loteRecusaQualquerFormaDeAlteracao` (dublê `MercadoDuble` em modo hostil) | Quase nenhum: é uma visão O(1), sem cópia. A proteção depende de o `TreeMap` interno não escapar da classe `Lote`. Não foi usado `Map.copyOf` porque ele não mantém a ordem dos SKUs |
| `try-with-resources` | | | | |
| Consulta parametrizada | | | | |
| Log seguro | | | | |

## 5. Onde NÃO aplicamos defesa (e por quê)

_Defesa em excesso também é defeito. Cite pelo menos três lugares onde o grupo decidiu **não** validar ou **não** capturar algo, com a justificativa._

## 6. Decisões difíceis e divergências do grupo

_Pelo menos duas decisões em que houve discordância, as alternativas e o critério usado._

## 7. Limitações conhecidas

_O que o sistema ainda não protege. Honestidade vale ponto na defesa._

## 8. Quem fez o quê

| Integrante | Principais contribuições (commits, testes, partes do código) |
|---|---|
| | |
