package supercompras.fracionamento;

import java.math.BigDecimal;
import java.math.RoundingMode;

/**
 * Valores monetários (RN-09).
 *
 * <p>Esqueleto do ciclo vermelho: o corpo entra no commit "feat:" seguinte.
 */
public final class Dinheiro {

    private Dinheiro() {
    }

    public static BigDecimal arredondar(BigDecimal valor) {
        return valor.setScale(2, RoundingMode.HALF_EVEN);
    }

    public static long paraCentavos(BigDecimal valor) {
        return arredondar(valor).movePointRight(2).longValueExact();
    }

    public static BigDecimal deCentavos(long centavos) {
        return BigDecimal.valueOf(centavos).movePointLeft(2);
    }

}
