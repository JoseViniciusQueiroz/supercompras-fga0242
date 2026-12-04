package supercompras.fracionamento;

import static org.junit.Assert.assertEquals;

import java.util.LinkedHashMap;
import java.util.Map;

import org.junit.Test;

/**
 * RN-07: fracionamento da conta entre os compradores.
 */
public class FracionadorTest {

    @Test
    public void reparteValorDeUmSkuProporcionalAQuantidade() {
        // Caso do apêndice: a linha do SKU vale 1000 centavos e ana/bia/caio
        // pediram 1/2/4 unidades. Pelo maior resto: 143, 286, 571.
        Map<String, Long> valorLinhaPorSku = new LinkedHashMap<>();
        valorLinhaPorSku.put("LEI-0001", 1000L);

        Map<String, Map<String, Integer>> listas = new LinkedHashMap<>();
        listas.put("ana", umSku("LEI-0001", 1));
        listas.put("bia", umSku("LEI-0001", 2));
        listas.put("caio", umSku("LEI-0001", 4));

        Map<String, Map<String, Long>> valores =
                Fracionador.repartirValoresPorSku(valorLinhaPorSku, listas);

        assertEquals(143L, (long) valores.get("ana").get("LEI-0001"));
        assertEquals(286L, (long) valores.get("bia").get("LEI-0001"));
        assertEquals(571L, (long) valores.get("caio").get("LEI-0001"));
    }

    @Test
    public void somaDosValoresDeUmSkuEhExatamenteALinhaDoLote() {
        // Dois SKUs, compradores diferentes em cada um. A soma dos valores de
        // cada SKU tem de bater exatamente com a linha do lote daquele SKU.
        Map<String, Long> valorLinhaPorSku = new LinkedHashMap<>();
        valorLinhaPorSku.put("LEI-0001", 1000L);
        valorLinhaPorSku.put("CAF-0002", 777L);

        Map<String, Map<String, Integer>> listas = new LinkedHashMap<>();
        Map<String, Integer> ana = new LinkedHashMap<>();
        ana.put("LEI-0001", 1);
        ana.put("CAF-0002", 3);
        listas.put("ana", ana);
        Map<String, Integer> bia = new LinkedHashMap<>();
        bia.put("LEI-0001", 2);
        listas.put("bia", bia);

        Map<String, Map<String, Long>> valores =
                Fracionador.repartirValoresPorSku(valorLinhaPorSku, listas);

        long somaLei = valores.get("ana").get("LEI-0001") + valores.get("bia").get("LEI-0001");
        assertEquals(1000L, somaLei);
        // CAF-0002 só a ana pediu, então recebe a linha inteira.
        assertEquals(777L, (long) valores.get("ana").get("CAF-0002"));
    }

    private static Map<String, Integer> umSku(String sku, int quantidade) {
        Map<String, Integer> m = new LinkedHashMap<>();
        m.put(sku, quantidade);
        return m;
    }

    @Test
    public void reparteFreteProporcionalAoSubtotalNaoIgualmente() {
        // Subtotais diferentes: ana 300, bia 600 (total 900). Frete de 100
        // centavos repartido pelo subtotal da 33 e 67, e NAO 50/50 (que seria o
        // bug do legado, que dividia o frete igualmente entre os compradores).
        Map<String, Long> subtotais = new LinkedHashMap<>();
        subtotais.put("ana", 300L);
        subtotais.put("bia", 600L);

        Map<String, Long> frete = Fracionador.repartirFrete(100L, subtotais);

        assertEquals(33L, (long) frete.get("ana"));
        assertEquals(67L, (long) frete.get("bia"));
    }

    @Test
    public void somaDoFreteRepartidoEhExatamenteOFreteDoLote() {
        Map<String, Long> subtotais = new LinkedHashMap<>();
        subtotais.put("ana", 300L);
        subtotais.put("bia", 600L);
        subtotais.put("caio", 101L);

        Map<String, Long> frete = Fracionador.repartirFrete(100L, subtotais);

        long soma = frete.values().stream().mapToLong(Long::longValue).sum();
        assertEquals(100L, soma);
    }
}
