package supercompras;

import java.math.BigDecimal;
import java.util.*;

/**
 * Compras coletivas de supermercado.
 * (código legado: funciona "na maioria dos casos")
 */
public class SistemaCompras {
    public List<Mercado> mercados;
    public PedidoRepositorio repo;
    public Map<String, Map<String, Integer>> listas = new LinkedHashMap<>();
    static int contador = 0;

    public SistemaCompras(List<Mercado> mercados, PedidoRepositorio repo) {
        this.mercados = mercados;
        this.repo = repo;
    }

    // recebe a lista de um comprador
    public void receberLista(String compradorId, Map<String, Integer> itens) {
        System.out.println("Recebendo lista de " + compradorId + " com itens " + itens);
        if (itens == null) {
            return;
        }
        listas.put(compradorId, itens);
    }

    // fecha a rodada: cota, compra e divide
    public ResultadoRodada fecharRodada() {
        contador++;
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
        listas.clear();
        return r;
    }

    // RN-05: vence o menor total. RN-06: no empate, vence o menor nome (o validado na cotação).
    private static CotacaoValida maisBarata(List<CotacaoValida> cotacoes, Map<String, Integer> lote) {
        CotacaoValida melhor = null;
        BigDecimal melhorTotal = null;
        for (CotacaoValida cotacao : cotacoes) {
            BigDecimal total = cotacao.total(lote);
            if (melhorTotal == null || total.compareTo(melhorTotal) < 0
                    || total.compareTo(melhorTotal) == 0 && cotacao.nome().compareTo(melhor.nome()) < 0) {
                melhor = cotacao;
                melhorTotal = total;
            }
        }
        return melhor;
    }
}
