package supercompras.fracionamento;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.TreeMap;

/**
 * Fraciona a conta do lote entre os compradores (RN-07).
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

        Map<String, Map<String, Long>> valoresPorComprador = new LinkedHashMap<>();
        for (String comprador : listas.keySet()) {
            valoresPorComprador.put(comprador, new LinkedHashMap<>());
        }

        for (Map.Entry<String, Long> linha : valorLinhaPorSku.entrySet()) {
            String sku = linha.getKey();
            long valorDaLinha = linha.getValue();

            // Quem pediu este SKU, e quanto. A ordem (alfabética) torna o
            // desempate do maior resto determinístico.
            Map<String, Long> quantidades = new TreeMap<>();
            for (Map.Entry<String, Map<String, Integer>> lista : listas.entrySet()) {
                Integer quantidade = lista.getValue().get(sku);
                if (quantidade != null) {
                    quantidades.put(lista.getKey(), (long) (int) quantidade);
                }
            }

            if (quantidades.isEmpty()) {
                continue;
            }

            Map<String, Long> fatias = RepartidorMaiorResto.repartir(valorDaLinha, quantidades);
            for (Map.Entry<String, Long> fatia : fatias.entrySet()) {
                valoresPorComprador.get(fatia.getKey()).put(sku, fatia.getValue());
            }
        }

        return valoresPorComprador;
    }

    /**
     * Reparte o frete do mercado vencedor (em centavos) entre os compradores,
     * proporcionalmente ao subtotal de cada um (método do maior resto, RN-07).
     *
     * @param freteCentavos        frete total do lote, em centavos
     * @param subtotalPorComprador subtotal de cada comprador, em centavos
     * @return comprador -> parte do frete, em centavos
     */
    public static Map<String, Long> repartirFrete(
            long freteCentavos, Map<String, Long> subtotalPorComprador) {
        Map<String, Long> pesos = new TreeMap<>(subtotalPorComprador);
        return RepartidorMaiorResto.repartir(freteCentavos, pesos);
    }
}
