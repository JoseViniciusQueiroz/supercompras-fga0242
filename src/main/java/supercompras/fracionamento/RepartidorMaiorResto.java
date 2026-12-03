package supercompras.fracionamento;

import java.util.Map;

/**
 * Reparte um total inteiro (em centavos) entre participantes, proporcionalmente
 * a pesos, pelo método do maior resto (RN-07).
 *
 * <p>Esqueleto do ciclo vermelho: o corpo entra no commit "feat:" seguinte.
 */
public final class RepartidorMaiorResto {

    private RepartidorMaiorResto() {
    }

    /**
     * Reparte {@code totalCentavos} entre as chaves de {@code pesos}, cada uma
     * recebendo uma fatia proporcional ao seu peso. A soma das fatias é
     * exatamente {@code totalCentavos}.
     */
    public static Map<String, Long> repartir(long totalCentavos, Map<String, Long> pesos) {
        return null;
    }
}
