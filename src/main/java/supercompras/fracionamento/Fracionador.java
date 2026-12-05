package supercompras.fracionamento;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

import supercompras.Pedido;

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
            Map<String, Long> fatias = repartirLinhaDoSku(sku, linha.getValue(), listas);
            for (Map.Entry<String, Long> fatia : fatias.entrySet()) {
                valoresPorComprador.get(fatia.getKey()).put(sku, fatia.getValue());
            }
        }

        return valoresPorComprador;
    }

    private static Map<String, Long> repartirLinhaDoSku(
            String sku, long valorDaLinha, Map<String, Map<String, Integer>> listas) {
        Map<String, Long> quantidades = new TreeMap<>();
        for (Map.Entry<String, Map<String, Integer>> lista : listas.entrySet()) {
            Integer quantidade = lista.getValue().get(sku);
            if (quantidade != null) {
                quantidades.put(lista.getKey(), (long) quantidade);
            }
        }
        if (quantidades.isEmpty()) {
            return new LinkedHashMap<>();
        }
        return RepartidorMaiorResto.repartir(valorDaLinha, quantidades);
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

    /**
     * Monta os pedidos do lote, repartindo cada linha por quantidade e o frete
     * proporcionalmente aos subtotais.
     */
    public static List<Pedido> fracionar(
            Map<String, Map<String, Integer>> listas,
            Map<String, BigDecimal> precosUnitarios,
            BigDecimal frete,
            String mercado,
            String protocolo) {
        List<Pedido> pedidos = new ArrayList<>();
        if (listas.isEmpty()) {
            return pedidos;
        }

        Map<String, Long> valoresLinhaPorSku = new LinkedHashMap<>();
        Map<String, Long> quantidadePorSku = new LinkedHashMap<>();
        for (Map<String, Integer> itens : listas.values()) {
            for (Map.Entry<String, Integer> item : itens.entrySet()) {
                quantidadePorSku.merge(item.getKey(), item.getValue().longValue(), Math::addExact);
            }
        }
        for (Map.Entry<String, Long> item : quantidadePorSku.entrySet()) {
            BigDecimal preco = precosUnitarios.get(item.getKey());
            if (preco == null) {
                throw new IllegalArgumentException("cotação ausente para o SKU " + item.getKey());
            }
            long valorLinha = Dinheiro.paraCentavos(preco.multiply(BigDecimal.valueOf(item.getValue())));
            valoresLinhaPorSku.put(item.getKey(), valorLinha);
        }

        Map<String, Map<String, Long>> valoresEmCentavosPorComprador =
                repartirValoresPorSku(valoresLinhaPorSku, listas);
        Map<String, Long> subtotaisCentavos = new LinkedHashMap<>();
        for (String compradorId : listas.keySet()) {
            subtotaisCentavos.put(compradorId, 0L);
        }
        for (Map.Entry<String, Map<String, Long>> comprador : valoresEmCentavosPorComprador.entrySet()) {
            long subtotal = comprador.getValue().values().stream()
                    .mapToLong(Long::longValue)
                    .reduce(0L, Math::addExact);
            subtotaisCentavos.put(comprador.getKey(), subtotal);
        }

        long freteCentavos = Dinheiro.paraCentavos(frete);
        Map<String, Long> fretesCentavos;
        if (freteCentavos == 0) {
            fretesCentavos = new LinkedHashMap<>();
            for (String compradorId : listas.keySet()) {
                fretesCentavos.put(compradorId, 0L);
            }
        } else {
            fretesCentavos = repartirFrete(freteCentavos, subtotaisCentavos);
        }

        for (Map.Entry<String, Map<String, Integer>> lista : listas.entrySet()) {
            String compradorId = lista.getKey();
            long subtotalCentavos = subtotaisCentavos.get(compradorId);
            long parteFreteCentavos = fretesCentavos.get(compradorId);
            Map<String, BigDecimal> valoresPorSku = new LinkedHashMap<>();
            valoresEmCentavosPorComprador.get(compradorId).forEach(
                    (sku, centavos) -> valoresPorSku.put(sku, Dinheiro.deCentavos(centavos)));
            pedidos.add(new Pedido(
                    protocolo + "-" + compradorId,
                    compradorId,
                    mercado,
                    protocolo,
                    lista.getValue(),
                    valoresPorSku,
                    Dinheiro.deCentavos(subtotalCentavos),
                    Dinheiro.deCentavos(parteFreteCentavos),
                    Dinheiro.deCentavos(Math.addExact(subtotalCentavos, parteFreteCentavos))));
        }

        pedidos.sort(Comparator.comparing(Pedido::getCompradorId));
        return pedidos;
    }
}
