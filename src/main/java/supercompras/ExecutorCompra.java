package supercompras;

import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.logging.Logger;

/** RN-08: tenta comprar nas cotações válidas, da mais barata para a mais cara (fail-over). */
final class ExecutorCompra {

    private static final Logger LOG = Logger.getLogger(ExecutorCompra.class.getName());

    private ExecutorCompra() {
    }

    static CompraRealizada comprar(List<CotacaoValida> cotacoesOrdenadas, Map<String, Integer> lote) {
        if (cotacoesOrdenadas.isEmpty()) {
            throw new SemCotacaoValidaException("Nenhum mercado apresentou cotação válida");
        }
        Map<String, Integer> loteImutavel = Map.copyOf(lote);
        // identidade, e não equals: um mercado hostil poderia sobrescrever equals
        Set<Mercado> jaTentados = Collections.newSetFromMap(new IdentityHashMap<>());
        int posicao = 0;
        for (CotacaoValida cotacao : cotacoesOrdenadas) {
            posicao++;
            if (!jaTentados.add(cotacao.mercado())) {
                continue;
            }
            Optional<String> protocolo = tentarComprar(cotacao, loteImutavel);
            if (protocolo.isPresent()) {
                return new CompraRealizada(cotacao, protocolo.get());
            }
            LOG.warning("Compra não realizada pelo mercado na posição " + posicao + "; tentando o próximo");
        }
        throw new CompraNaoRealizadaException("Nenhum mercado aceitou a compra");
    }

    /** Protocolo da compra aceita, ou vazio se ela falhou. Error não é capturado: propaga. */
    private static Optional<String> tentarComprar(CotacaoValida cotacao, Map<String, Integer> lote) {
        try {
            String protocolo = cotacao.mercado().comprar(lote, Map.copyOf(cotacao.precos()));
            return Optional.ofNullable(protocolo).filter(p -> !p.isBlank());
        } catch (MercadoIndisponivelException | RuntimeException e) {
            return Optional.empty();
        }
    }
}