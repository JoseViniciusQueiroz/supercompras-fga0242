package supercompras;

import java.util.List;
import java.util.Map;
import java.util.Optional;

/** RN-08: tenta comprar nas cotações válidas, da mais barata para a mais cara (fail-over). */
final class ExecutorCompra {

    private ExecutorCompra() {
    }

    static CompraRealizada comprar(List<CotacaoValida> cotacoesOrdenadas, Map<String, Integer> lote) {
        if (cotacoesOrdenadas.isEmpty()) {
            throw new SemCotacaoValidaException("Nenhum mercado apresentou cotação válida");
        }
        for (CotacaoValida cotacao : cotacoesOrdenadas) {
            Optional<String> protocolo = tentarComprar(cotacao, lote);
            if (protocolo.isPresent()) {
                return new CompraRealizada(cotacao, protocolo.get());
            }
        }
        throw new CompraNaoRealizadaException("Nenhum mercado aceitou a compra");
    }

    /** Protocolo da compra aceita, ou vazio se ela falhou. Error não é capturado: propaga. */
    private static Optional<String> tentarComprar(CotacaoValida cotacao, Map<String, Integer> lote) {
        try {
            String protocolo = cotacao.mercado().comprar(lote, cotacao.precos());
            return Optional.ofNullable(protocolo).filter(p -> !p.isBlank());
        } catch (MercadoIndisponivelException | RuntimeException e) {
            return Optional.empty();
        }
    }
}
