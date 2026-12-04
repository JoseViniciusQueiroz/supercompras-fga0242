package supercompras.fracionamento;

import java.util.Map;

/**
 * Fraciona a conta do lote entre os compradores (RN-07).
 *
 * <p>Esqueleto do ciclo vermelho: o corpo entra no commit "feat:" seguinte.
 */
public final class Fracionador {

    private Fracionador() {
    }

    /**
     * Para cada SKU, reparte o valor da linha do lote (em centavos) entre os
     * compradores, proporcionalmente à quantidade que cada um pediu daquele SKU
     * (método do maior resto, RN-07).
     *
     * @param valorLinhaPorSku valor total de cada SKU no lote, em centavos
     * @param listas           o que cada comprador pediu: comprador -> (SKU -> quantidade)
     * @return comprador -> (SKU -> valor em centavos)
     */
    public static Map<String, Map<String, Long>> repartirValoresPorSku(
            Map<String, Long> valorLinhaPorSku,
            Map<String, Map<String, Integer>> listas) {
        return null;
    }
}
