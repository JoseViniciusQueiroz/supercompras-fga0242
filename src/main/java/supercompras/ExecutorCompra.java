package supercompras;

import java.util.List;
import java.util.Map;

/** RN-08: tenta comprar nas cotações válidas, da mais barata para a mais cara (fail-over). */
final class ExecutorCompra {

    private ExecutorCompra() {
    }

    static CompraRealizada comprar(List<CotacaoValida> cotacoesOrdenadas, Map<String, Integer> lote) {
        if (cotacoesOrdenadas.isEmpty()) {
            throw new SemCotacaoValidaException("Nenhum mercado apresentou cotação válida");
        }
        for (CotacaoValida cotacao : cotacoesOrdenadas) {
            String protocolo = tentarComprar(cotacao, lote);
            if (protocolo != null) {
                return new CompraRealizada(cotacao, protocolo);
            }
        }
        throw new CompraNaoRealizadaException("Nenhum mercado aceitou a compra");
    }

    /** Devolve o protocolo, ou null se a compra falhou. Error não é capturado: propaga. */
    private static String tentarComprar(CotacaoValida cotacao, Map<String, Integer> lote) {
        try {
            String protocolo = cotacao.mercado().comprar(lote, cotacao.precos());
            return (protocolo == null || protocolo.isBlank()) ? null : protocolo;
        } catch (MercadoIndisponivelException | RuntimeException e) {
            return null;
        }
    }
}
