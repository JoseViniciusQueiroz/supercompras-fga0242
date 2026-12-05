package supercompras;

import java.util.ArrayList;
import java.util.List;

/** Dublê de {@link PedidoRepositorio}: guarda os pedidos numa lista, sem banco. */
class PedidoRepositorioEmMemoria implements PedidoRepositorio {

    private final List<Pedido> pedidos = new ArrayList<>();

    @Override
    public void salvar(Pedido pedido) {
        pedidos.add(pedido);
    }

    @Override
    public List<Pedido> buscarPorComprador(String compradorId) {
        List<Pedido> pedidosDoComprador = new ArrayList<>();
        for (Pedido pedido : pedidos) {
            if (compradorId.equals(pedido.getCompradorId())) {
                pedidosDoComprador.add(pedido);
            }
        }
        return pedidosDoComprador;
    }
}
