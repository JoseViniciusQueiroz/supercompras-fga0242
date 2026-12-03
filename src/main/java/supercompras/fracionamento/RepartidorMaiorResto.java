package supercompras.fracionamento;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Reparte um total inteiro (em centavos) entre participantes, proporcionalmente
 * a pesos, pelo método do maior resto (RN-07).
 */
public final class RepartidorMaiorResto {

    private RepartidorMaiorResto() {
    }

    /**
     * Reparte {@code totalCentavos} entre as chaves de {@code pesos}, cada uma
     * recebendo uma fatia proporcional ao seu peso. A soma das fatias é
     * exatamente {@code totalCentavos}.
     *
     * <p>Cada participante recebe a parte inteira de (total x peso / somaPesos).
     * Os centavos que sobram são entregues um a um, começando pelo maior resto.
     */
    public static Map<String, Long> repartir(long totalCentavos, Map<String, Long> pesos) {
        long somaPesos = pesos.values().stream().mapToLong(Long::longValue).sum();

        Map<String, Long> fatias = new LinkedHashMap<>();
        long distribuido = 0;
        for (Map.Entry<String, Long> e : pesos.entrySet()) {
            long parteInteira = (totalCentavos * e.getValue()) / somaPesos;
            fatias.put(e.getKey(), parteInteira);
            distribuido += parteInteira;
        }

        long sobra = totalCentavos - distribuido;

        List<String> ordem = new ArrayList<>(pesos.keySet());
        ordem.sort((a, b) -> {
            long restoA = (totalCentavos * pesos.get(a)) % somaPesos;
            long restoB = (totalCentavos * pesos.get(b)) % somaPesos;
            int comparacaoPorResto = Long.compare(restoB, restoA);
            return comparacaoPorResto != 0 ? comparacaoPorResto : a.compareTo(b);
        });

        for (int i = 0; i < sobra; i++) {
            String id = ordem.get(i);
            fatias.put(id, fatias.get(id) + 1);
        }

        return fatias;
    }
}
