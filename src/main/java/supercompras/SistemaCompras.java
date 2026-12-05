package supercompras;

import java.math.BigDecimal;
import java.util.*;
import java.util.logging.Logger;

import supercompras.fracionamento.Fracionador;

/**
 * Compras coletivas de supermercado.
 * (código legado: funciona "na maioria dos casos")
 */
public class SistemaCompras {
    public List<Mercado> mercados;
    public PedidoRepositorio repo;
    private final ListasPendentes pendentes = new ListasPendentes();
    static int contador = 0;

    private static final Logger LOG = Logger.getLogger(SistemaCompras.class.getName());

    public SistemaCompras(List<Mercado> mercados, PedidoRepositorio repo) {
        this.mercados = mercados;
        this.repo = repo;
    }

    // recebe a lista de um comprador
    public void receberLista(String compradorId, Map<String, Integer> itens) {
        try {
            pendentes.registrar(compradorId, itens);
        } catch (EntradaInvalidaException e) {
            LOG.warning("Lista rejeitada: " + e.getMessage());
            throw e;
        }
    }

    // fecha a rodada: cota, compra e divide
    public ResultadoRodada fecharRodada() {
        if (pendentes.estaVazia()) {
            throw new IllegalStateException("Não há listas pendentes para fechar a rodada");
        }
        contador++;
        Map<String, Map<String, Integer>> listas = pendentes.todas();
        Map<String, Integer> lote = Lote.somar(listas.values()).quantidades();
        CotacaoValida melhor = maisBarata(Cotador.cotar(mercados, lote), lote);
        Mercado vencedor = melhor.mercado();
        // compra (legado: a RN-08 liga o ExecutorCompra aqui)
        String protocolo = null;
        try {
            protocolo = vencedor.comprar(lote, melhor.precos());
        } catch (Exception e) {
            e.printStackTrace();
        }
        // divide entre os compradores (RN-07/RN-09)
        List<Pedido> pedidos = Fracionador.fracionar(
                new LinkedHashMap<>(listas),
                new LinkedHashMap<>(melhor.precos()),
                melhor.frete(),
                melhor.nome(),
                protocolo);
        for (Pedido pedido : pedidos) {
            repo.salvar(pedido);
        }
        pendentes.limpar();
        return new ResultadoRodada(melhor.nome(), protocolo, melhor.total(lote), pedidos);
    }

    // Sem cotação válida devolve null, como antes: a RN-08 troca isso por SemCotacaoValidaException.
    private static CotacaoValida maisBarata(List<CotacaoValida> cotacoes, Map<String, Integer> lote) {
        return cotacoes.stream().min(CotacaoValida.porTotalENome(lote)).orElse(null);
    }
}