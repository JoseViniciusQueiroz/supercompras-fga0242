package supercompras;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;

import supercompras.fracionamento.Dinheiro;

public class ResultadoRodada {
    public String mercadoVencedor;
    public String protocolo;
    public BigDecimal totalLote;
    public List<Pedido> pedidos = new ArrayList<>();

    public ResultadoRodada() {
    }

    public ResultadoRodada(
            String mercadoVencedor,
            String protocolo,
            BigDecimal totalLote,
            List<Pedido> pedidos) {
        this.mercadoVencedor = mercadoVencedor;
        this.protocolo = protocolo;
        this.totalLote = Dinheiro.arredondar(totalLote);
        this.pedidos = ordenarPedidos(pedidos);
    }

    public String getMercadoVencedor() { return mercadoVencedor; }
    public String getProtocolo() { return protocolo; }
    public BigDecimal getTotalLote() { return totalLote; }
    public List<Pedido> getPedidos() {
        return Collections.unmodifiableList(ordenarPedidos(pedidos));
    }

    private static List<Pedido> ordenarPedidos(List<Pedido> pedidos) {
        List<Pedido> copia = new ArrayList<>(Objects.requireNonNull(pedidos));
        copia.sort(Comparator.comparing(Pedido::getCompradorId));
        return copia;
    }
}
