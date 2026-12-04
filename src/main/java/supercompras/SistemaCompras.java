package supercompras;

import java.math.BigDecimal;
import java.util.*;

import supercompras.fracionamento.Dinheiro;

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
        // pede cotacao pra todo mundo
        Mercado vencedor = null;
        BigDecimal melhorTotal = null;
        Map<String, BigDecimal> melhorPrecos = null;
        BigDecimal melhorFrete = null;
        for (CotacaoValida cotacao : Cotador.cotar(mercados, lote)) {
            // RN-05: arredonda linha a linha (preço x quantidade do lote) e o frete
            BigDecimal total = Dinheiro.arredondar(cotacao.frete());
            for (String sku : lote.keySet()) {
                BigDecimal linha = cotacao.precos().get(sku).multiply(BigDecimal.valueOf(lote.get(sku)));
                total = total.add(Dinheiro.arredondar(linha));
            }
            if (melhorTotal == null || total.compareTo(melhorTotal) < 0) {
                melhorTotal = total;
                vencedor = cotacao.mercado();
                melhorPrecos = cotacao.precos();
                melhorFrete = cotacao.frete();
            }
        }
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
        r.totalLote = melhorTotal;
        listas.clear();
        return r;
    }
}
