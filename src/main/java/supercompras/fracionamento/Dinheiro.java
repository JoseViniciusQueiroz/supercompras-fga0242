package supercompras.fracionamento;

import java.math.BigDecimal;
import java.math.RoundingMode;

/**
 * Valores monetários (RN-09).
 *
 * <p>Centraliza a escala (2 casas) e o modo de arredondamento (HALF_EVEN)
 * exigidos pelas RN-05 e RN-09, para que nenhuma outra classe repita esses
 * números soltos.
 */
public final class Dinheiro {

    /** Escala exata de todo valor monetário exposto (RN-09). */
    private static final int ESCALA_MONETARIA = 2;

    /** Modo de arredondamento do dinheiro (RN-05). */
    private static final RoundingMode ARREDONDAMENTO = RoundingMode.HALF_EVEN;

    private Dinheiro() {
    }

    public static BigDecimal arredondar(BigDecimal valor) {
        return valor.setScale(ESCALA_MONETARIA, ARREDONDAMENTO);
    }

    public static long paraCentavos(BigDecimal valor) {
        return arredondar(valor).movePointRight(ESCALA_MONETARIA).longValueExact();
    }

    public static BigDecimal deCentavos(long centavos) {
        return BigDecimal.valueOf(centavos).movePointLeft(ESCALA_MONETARIA);
    }

}
