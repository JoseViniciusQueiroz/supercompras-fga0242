package supercompras;

import java.math.BigDecimal;
import java.util.*;
import java.util.logging.Logger;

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
        Map<String, BigDecimal> melhorPrecos = melhor.precos();
        BigDecimal melhorFrete = melhor.frete();
        // compra
        String protocolo = null;
        try {
            protocolo = vencedor.comprar(lote, melhorPrecos);
        } catch (Exception e) {
            e.printStackTrace();
        }
        ResultadoRodada r = new ResultadoRodada();
        r.mercadoVencedor = vencedor.nome();
        r.protocolo = protocolo;
        // divide entre os compradores
        for (String c : listas.keySet()) {
            Map<String, Integer> l = listas.get(c);
            Pedido p = new Pedido();
            p.setId(protocolo + "-" + c);
            p.setCompradorId(c);
            p.setMercado(vencedor.nome());
            p.setProtocolo(protocolo);
            p.setItens(l);
            double sub = 0;
            Map<String, BigDecimal> valores = new HashMap<>();
            for (String sku : l.keySet()) {
                double v = melhorPrecos.get(sku).doubleValue() * l.get(sku);
                v = Math.round(v * 100) / 100.0;
                valores.put(sku, BigDecimal.valueOf(v));
                sub += v;
            }
            p.setValoresPorSku(valores);
            p.setSubtotal(BigDecimal.valueOf(sub));
            double f = melhorFrete.doubleValue() / listas.size();
            p.setFrete(BigDecimal.valueOf(Math.round(f * 100) / 100.0));
            p.setTotal(BigDecimal.valueOf(Math.round((sub + f) * 100) / 100.0));
            r.pedidos.add(p);
            repo.salvar(p);
        }
        r.totalLote = melhor.total(lote);
        pendentes.limpar();
        return r;
    }

    // Sem cotação válida devolve null, como antes: a RN-08 troca isso por SemCotacaoValidaException.
    private static CotacaoValida maisBarata(List<CotacaoValida> cotacoes, Map<String, Integer> lote) {
        return cotacoes.stream().min(CotacaoValida.porTotalENome(lote)).orElse(null);
    }
}