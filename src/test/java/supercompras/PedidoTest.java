package supercompras;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertThrows;

import java.math.BigDecimal;
import java.util.LinkedHashMap;
import java.util.Map;

import org.junit.Test;

public class PedidoTest {

    @Test
    public void copiaMapasEExpõeValoresMonetariosComEscalaDois() {
        Map<String, Integer> itens = new LinkedHashMap<>();
        itens.put("LEI-0001", 1);
        Map<String, BigDecimal> valores = new LinkedHashMap<>();
        valores.put("LEI-0001", new BigDecimal("1.235"));

        Pedido pedido = new Pedido(
                "PROTO-1-ana",
                "ana",
                "Mercado",
                "PROTO-1",
                itens,
                valores,
                new BigDecimal("1.005"),
                BigDecimal.ZERO,
                new BigDecimal("1.235"));

        itens.put("CAF-0002", 2);
        valores.put("LEI-0001", new BigDecimal("9.99"));

        assertEquals(Map.of("LEI-0001", 1), pedido.getItens());
        assertEquals(Map.of("LEI-0001", new BigDecimal("1.24")), pedido.getValoresPorSku());
        assertEquals(new BigDecimal("1.00"), pedido.getSubtotal());
        assertEquals(new BigDecimal("0.00"), pedido.getFrete());
        assertEquals(new BigDecimal("1.24"), pedido.getTotal());
        assertThrows(UnsupportedOperationException.class, () -> pedido.getItens().put("CAF-0002", 1));
        assertThrows(UnsupportedOperationException.class,
                () -> pedido.getValoresPorSku().put("CAF-0002", BigDecimal.ONE));
    }
}
