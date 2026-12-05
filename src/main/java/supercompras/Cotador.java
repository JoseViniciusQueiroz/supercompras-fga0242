package supercompras;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.logging.Logger;

/**
 * RN-04: cota o lote em cada mercado e desqualifica quem não cumpre todas as
 * condições de validade.
 */
final class Cotador {

    private static final Logger LOG = Logger.getLogger(Cotador.class.getName());
    private static final BigDecimal PRECO_MINIMO = new BigDecimal("0.01");

    private Cotador() {
    }

    /** Cotações válidas, na ordem em que os mercados foram informados. */
    static List<CotacaoValida> cotar(List<Mercado> mercados, Map<String, Integer> lote) {
        List<CotacaoValida> validas = new ArrayList<>();
        for (Mercado mercado : mercados) {
            cotar(mercado, lote).ifPresent(validas::add);
        }
        return validas;
    }

    // Error não é capturado: problema da JVM não é "mercado ruim" e deve propagar.
    private static Optional<CotacaoValida> cotar(Mercado mercado, Map<String, Integer> lote) {
        String nome = null;
        Optional<Map<String, BigDecimal>> precos;
        BigDecimal frete;
        try {
            nome = mercado.nome();
            // copia antes do frete: o mercado pode alterar o mapa que devolveu
            precos = copiaDosPrecosDoLote(mercado.cotarPrecosUnitarios(lote), lote);
            frete = mercado.frete(lote);
        } catch (MercadoIndisponivelException | RuntimeException e) {
            LOG.warning("Mercado desqualificado: falha ao cotar ou ao consultar o frete ("
                    + LogSeguro.limpar(nome) + ")");
            return Optional.empty();
        }
        if (!nomeValido(nome) || precos.isEmpty() || !precosValidos(precos.get()) || !freteValido(frete)) {
            LOG.warning("Mercado desqualificado: cotação inválida (" + LogSeguro.limpar(nome) + ")");
            return Optional.empty();
        }
        return Optional.of(new CotacaoValida(mercado, nome, precos.get(), frete));
    }

    // Cada preço é lido uma única vez: a validação roda sobre a cópia, não sobre o mapa do mercado.
    private static Optional<Map<String, BigDecimal>> copiaDosPrecosDoLote(Map<String, BigDecimal> cotados,
            Map<String, Integer> lote) {
        if (cotados == null) {
            return Optional.empty();
        }
        Map<String, BigDecimal> copia = new HashMap<>();
        for (String sku : lote.keySet()) {
            copia.put(sku, cotados.get(sku));
        }
        return Optional.of(copia);
    }

    private static boolean nomeValido(String nome) {
        return nome != null && !nome.isBlank();
    }

    private static boolean precosValidos(Map<String, BigDecimal> precos) {
        for (BigDecimal preco : precos.values()) {
            if (preco == null || preco.compareTo(PRECO_MINIMO) < 0) {
                return false;
            }
        }
        return true;
    }

    private static boolean freteValido(BigDecimal frete) {
        return frete != null && frete.signum() >= 0;
    }
}