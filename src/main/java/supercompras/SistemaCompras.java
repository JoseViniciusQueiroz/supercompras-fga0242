package supercompras;

import java.util.*;
import java.util.logging.Logger;

import supercompras.fracionamento.Fracionador;

/**
 * Compras coletivas de supermercado: recebe as listas (barricada), junta o lote,
 * cota, compra com fail-over, divide a conta entre os compradores e salva os pedidos.
 */
public class SistemaCompras {
    private final List<Mercado> mercados;
    private final PedidoRepositorio repo;
    private final ListasPendentes pendentes = new ListasPendentes();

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
        Map<String, Map<String, Integer>> listas = pendentes.todas();
        Map<String, Integer> lote = Lote.somar(listas.values()).quantidades();
        List<CotacaoValida> cotacoes = new ArrayList<>(Cotador.cotar(mercados, lote));
        cotacoes.sort(CotacaoValida.porTotalENome(lote));               // RN-05 e RN-06
        CompraRealizada compra = ExecutorCompra.comprar(cotacoes, lote); // RN-08 (fail-over)
        CotacaoValida vencedora = compra.cotacao();
        List<Pedido> pedidos = Fracionador.fracionar(                    // RN-07 e RN-09
                new LinkedHashMap<>(listas),
                new LinkedHashMap<>(vencedora.precos()),
                vencedora.frete(),
                vencedora.nome(),
                compra.protocolo());
        pendentes.limpar();   // compra confirmada: a rodada termina aqui (RN-10)
        new PersistenciaRodada(repo).salvar(pedidos);                     // RN-10
        return new ResultadoRodada(vencedora.nome(), compra.protocolo(), vencedora.total(lote), pedidos);
    }
}