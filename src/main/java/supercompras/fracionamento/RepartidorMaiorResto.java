package supercompras.fracionamento;

import java.math.BigInteger;
import java.util.ArrayList;
import java.util.HashMap;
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
        if (totalCentavos < 0) {
            throw new IllegalArgumentException("total de centavos não pode ser negativo");
        }
        if (pesos == null || pesos.isEmpty()) {
            throw new IllegalArgumentException("é preciso ao menos um participante");
        }
        BigInteger somaPesos = BigInteger.ZERO;
        for (Long peso : pesos.values()) {
            if (peso == null || peso < 0) {
                throw new IllegalArgumentException("os pesos não podem ser nulos ou negativos");
            }
            somaPesos = somaPesos.add(BigInteger.valueOf(peso));
        }
        if (somaPesos.signum() <= 0) {
            throw new IllegalArgumentException("a soma dos pesos precisa ser positiva");
        }

        BigInteger total = BigInteger.valueOf(totalCentavos);
        Map<String, Long> fatias = new LinkedHashMap<>();
        Map<String, BigInteger> restos = new HashMap<>();
        BigInteger distribuido = BigInteger.ZERO;
        for (Map.Entry<String, Long> e : pesos.entrySet()) {
            BigInteger[] quocienteEResto = total.multiply(BigInteger.valueOf(e.getValue()))
                    .divideAndRemainder(somaPesos);
            fatias.put(e.getKey(), quocienteEResto[0].longValueExact());
            distribuido = distribuido.add(quocienteEResto[0]);
            restos.put(e.getKey(), quocienteEResto[1]);
        }

        int sobra = total.subtract(distribuido).intValueExact();

        List<String> ordem = new ArrayList<>(pesos.keySet());
        ordem.sort((a, b) -> {
            int comparacaoPorResto = restos.get(b).compareTo(restos.get(a));
            return comparacaoPorResto != 0 ? comparacaoPorResto : a.compareTo(b);
        });

        for (int i = 0; i < sobra; i++) {
            String id = ordem.get(i);
            fatias.put(id, fatias.get(id) + 1);
        }

        return fatias;
    }
}
