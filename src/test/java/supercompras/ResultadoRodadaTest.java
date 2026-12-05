package supercompras;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertThrows;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import org.junit.Test;

public class ResultadoRodadaTest {

    @Test
    public void copiaPedidosOrdenaPorCompradorEDevolveListaImutavel() {
        List<Pedido> pedidos = new ArrayList<>();
        pedidos.add(pedido("bia"));
        pedidos.add(pedido("ana"));

        ResultadoRodada resultado =
                new ResultadoRodada("Mercado", "PROTO-1", new BigDecimal("2"), pedidos);
        pedidos.clear();

        assertEquals(2, resultado.getPedidos().size());
        assertEquals("ana", resultado.getPedidos().get(0).getCompradorId());
        assertEquals("bia", resultado.getPedidos().get(1).getCompradorId());
        assertEquals(new BigDecimal("2.00"), resultado.getTotalLote());
        assertThrows(UnsupportedOperationException.class, () -> resultado.getPedidos().clear());
    }

    private static Pedido pedido(String compradorId) {
        return new Pedido(
                "PROTO-1-" + compradorId,
                compradorId,
                "Mercado",
                "PROTO-1",
                Map.of(),
                Map.of(),
                BigDecimal.ZERO,
                BigDecimal.ZERO,
                BigDecimal.ZERO);
    }
}
