package supercompras;

import java.util.Collection;
import java.util.Collections;
import java.util.Map;
import java.util.TreeMap;

/**
 * RN-03: o lote é a soma, por SKU, das quantidades de todas as listas
 * pendentes, entregue aos mercados como mapa imutável.
 */
final class Lote {

    private final Map<String, Integer> quantidades;

    private Lote(Map<String, Integer> quantidades) {
        this.quantidades = Collections.unmodifiableMap(quantidades);
    }

    static Lote somar(Collection<Map<String, Integer>> listas) {
        Map<String, Integer> soma = new TreeMap<>();
        for (Map<String, Integer> lista : listas) {
            somarLista(soma, lista);
        }
        return new Lote(soma);
    }

    private static void somarLista(Map<String, Integer> soma, Map<String, Integer> lista) {
        for (String sku : lista.keySet()) {
            if (soma.containsKey(sku)) {
                soma.put(sku, soma.get(sku) + lista.get(sku));
            } else {
                soma.put(sku, lista.get(sku));
            }
        }
    }

    /** Visão imutável: qualquer alteração lança UnsupportedOperationException. */
    Map<String, Integer> quantidades() {
        return quantidades;
    }
}
