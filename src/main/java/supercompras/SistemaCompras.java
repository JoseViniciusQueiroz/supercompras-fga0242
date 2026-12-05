package supercompras;

import java.math.BigDecimal;
import java.util.*;

import supercompras.fracionamento.Dinheiro;
import supercompras.fracionamento.Fracionador;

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
        // junta todas as listas
        Map<String, Integer> lote = new TreeMap<>();
        for (String c : listas.keySet()) {
            Map<String, Integer> l = listas.get(c);
            for (String sku : l.keySet()) {
                if (lote.containsKey(sku)) {
                    lote.put(sku, lote.get(sku) + l.get(sku));
                } else {
                    lote.put(sku, l.get(sku));
                }
            }
        }
        // pede cotacao pra todo mundo
        Mercado vencedor = null;
        BigDecimal melhorTotal = null;
        Map<String, BigDecimal> melhorPrecos = null;
        for (Mercado m : mercados) {
            try {
                Map<String, BigDecimal> precos = m.cotarPrecosUnitarios(lote);
                if (precos == null) {
                    continue;
                }
                BigDecimal total = BigDecimal.ZERO;
                for (String sku : lote.keySet()) {
                    BigDecimal p = precos.get(sku);
                    if (p == null) {
                        throw new IllegalArgumentException("cotação ausente para o SKU " + sku);
                    }
                    BigDecimal valorLinha = Dinheiro.arredondar(
                            p.multiply(BigDecimal.valueOf(lote.get(sku))));
                    total = total.add(valorLinha);
                }
                // frete a gente soma depois
                if (melhorTotal == null
                        || total.compareTo(melhorTotal) < 0
                        || (total.compareTo(melhorTotal) == 0
                                && m.nome().compareTo(vencedor.nome()) < 0)) {
                    melhorTotal = total;
                    vencedor = m;
                    melhorPrecos = new LinkedHashMap<>(precos);
                }
            } catch (Exception e) {
                System.out.println("erro no mercado " + m.nome() + ": " + e.getMessage());
                continue;
            }
        }
        if (vencedor == null) {
            throw new SemCotacaoValidaException("Nenhum mercado apresentou uma cotação válida.");
        }
        // compra
        String protocolo;
        try {
            protocolo = vencedor.comprar(lote, melhorPrecos);
        } catch (MercadoIndisponivelException e) {
            throw new CompraNaoRealizadaException(
                    "O mercado vencedor não confirmou a compra: " + e.getMessage());
        }
        if (protocolo == null || protocolo.isBlank()) {
            throw new CompraNaoRealizadaException("O mercado vencedor retornou um protocolo inválido.");
        }

        BigDecimal freteLote;
        try {
            freteLote = vencedor.frete(lote);
        } catch (MercadoIndisponivelException e) {
            throw new IllegalStateException("Não foi possível obter o frete do mercado vencedor.", e);
        }

        Map<String, Map<String, Integer>> listasParaFracionar = new LinkedHashMap<>();
        listas.forEach((compradorId, itens) ->
                listasParaFracionar.put(compradorId, new LinkedHashMap<>(itens)));
        List<Pedido> pedidos = Fracionador.fracionar(
                listasParaFracionar,
                new LinkedHashMap<>(melhorPrecos),
                freteLote,
                vencedor.nome(),
                protocolo);

        long totalLoteCentavos = 0;
        for (Pedido pedido : pedidos) {
            totalLoteCentavos = Math.addExact(
                    totalLoteCentavos, Dinheiro.paraCentavos(pedido.getTotal()));
            repo.salvar(pedido);
        }
        listas.clear();
        return new ResultadoRodada(
                vencedor.nome(),
                protocolo,
                Dinheiro.deCentavos(totalLoteCentavos),
                pedidos);
    }
}
