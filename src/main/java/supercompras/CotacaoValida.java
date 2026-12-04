package supercompras;

import java.math.BigDecimal;
import java.util.Map;

/**
 * RN-04: cotação de um mercado que passou em todas as condições de validade.
 * Os preços são a cópia feita no instante da cotação, só com os SKUs do lote.
 */
record CotacaoValida(Mercado mercado, Map<String, BigDecimal> precos, BigDecimal frete) {
}
