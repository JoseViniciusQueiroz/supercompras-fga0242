package supercompras;

import java.math.BigDecimal;
import java.util.Comparator;
import java.util.Map;

import supercompras.fracionamento.Dinheiro;

/**
 * RN-04: cotação de um mercado que passou em todas as condições de validade.
 * O nome é o lido e validado na cotação; os preços são a cópia feita no mesmo
 * instante, só com os SKUs do lote.
 */
record CotacaoValida(Mercado mercado, String nome, Map<String, BigDecimal> precos, BigDecimal frete) {

    /** RN-05 e RN-06: menor total primeiro; no empate, menor nome (String.compareTo). */
    static Comparator<CotacaoValida> porTotalENome(Map<String, Integer> lote) {
        return Comparator.comparing((CotacaoValida cotacao) -> cotacao.total(lote))
                .thenComparing(CotacaoValida::nome);
    }

    /**
     * RN-05: soma de arredondar(preço × quantidade do lote) por SKU, mais arredondar(frete).
     * O arredondamento é linha a linha, não sobre a soma.
     */
    BigDecimal total(Map<String, Integer> lote) {
        BigDecimal total = Dinheiro.arredondar(frete);
        for (Map.Entry<String, Integer> item : lote.entrySet()) {
            total = total.add(valorDaLinha(item.getKey(), item.getValue()));
        }
        return total;
    }

    private BigDecimal valorDaLinha(String sku, int quantidade) {
        return Dinheiro.arredondar(precos.get(sku).multiply(BigDecimal.valueOf(quantidade)));
    }
}
