package supercompras;

import java.math.BigDecimal;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;

import supercompras.fracionamento.Dinheiro;

public class Pedido {
    private String id;
    private String compradorId;
    private String mercado;
    private String protocolo;
    private Map<String, Integer> itens = Collections.emptyMap();
    private Map<String, BigDecimal> valoresPorSku = Collections.emptyMap();
    private BigDecimal subtotal = Dinheiro.deCentavos(0);
    private BigDecimal frete = Dinheiro.deCentavos(0);
    private BigDecimal total = Dinheiro.deCentavos(0);

    public Pedido() {
    }

    public Pedido(
            String id,
            String compradorId,
            String mercado,
            String protocolo,
            Map<String, Integer> itens,
            Map<String, BigDecimal> valoresPorSku,
            BigDecimal subtotal,
            BigDecimal frete,
            BigDecimal total) {
        this.id = id;
        this.compradorId = compradorId;
        this.mercado = mercado;
        this.protocolo = protocolo;
        setItens(itens);
        setValoresPorSku(valoresPorSku);
        setSubtotal(subtotal);
        setFrete(frete);
        setTotal(total);
    }

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public String getCompradorId() { return compradorId; }
    public void setCompradorId(String compradorId) { this.compradorId = compradorId; }
    public String getMercado() { return mercado; }
    public void setMercado(String mercado) { this.mercado = mercado; }
    public String getProtocolo() { return protocolo; }
    public void setProtocolo(String protocolo) { this.protocolo = protocolo; }
    public Map<String, Integer> getItens() { return itens; }
    public void setItens(Map<String, Integer> itens) {
        this.itens = Collections.unmodifiableMap(new LinkedHashMap<>(Objects.requireNonNull(itens)));
    }
    public Map<String, BigDecimal> getValoresPorSku() { return valoresPorSku; }
    public void setValoresPorSku(Map<String, BigDecimal> valores) {
        Map<String, BigDecimal> normalizados = new LinkedHashMap<>();
        Objects.requireNonNull(valores).forEach(
                (sku, valor) -> normalizados.put(sku, Dinheiro.arredondar(valor)));
        this.valoresPorSku = Collections.unmodifiableMap(normalizados);
    }
    public BigDecimal getSubtotal() { return subtotal; }
    public void setSubtotal(BigDecimal subtotal) { this.subtotal = Dinheiro.arredondar(subtotal); }
    public BigDecimal getFrete() { return frete; }
    public void setFrete(BigDecimal frete) { this.frete = Dinheiro.arredondar(frete); }
    public BigDecimal getTotal() { return total; }
    public void setTotal(BigDecimal total) { this.total = Dinheiro.arredondar(total); }
}
