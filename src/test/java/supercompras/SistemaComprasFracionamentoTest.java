package supercompras;

import static org.junit.Assert.assertEquals;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import org.junit.Test;

public class SistemaComprasFracionamentoTest {

    @Test
    public void fecharRodadaReparteFretePeloSubtotalEConservaTotalDoLote() {
        Mercado mercado = new Mercado() {
            @Override
            public String nome() {
                return "Mercado";
            }

            @Override
            public Map<String, BigDecimal> cotarPrecosUnitarios(Map<String, Integer> itens) {
                return Map.of(
                        "LEI-0001", new BigDecimal("1.00"),
                        "LEI-0002", new BigDecimal("3.00"));
            }

            @Override
            public BigDecimal frete(Map<String, Integer> itens) {
                return new BigDecimal("1.00");
            }

            @Override
            public String comprar(Map<String, Integer> itens, Map<String, BigDecimal> precosUnitarios) {
                return "PROTO-1";
            }
        };
        List<Pedido> salvos = new ArrayList<>();
        PedidoRepositorio repositorio = new PedidoRepositorio() {
            @Override
            public void salvar(Pedido pedido) {
                salvos.add(pedido);
            }

            @Override
            public List<Pedido> buscarPorComprador(String compradorId) {
                return List.of();
            }
        };
        SistemaCompras sistema = new SistemaCompras(List.of(mercado), repositorio);
        sistema.receberLista("ana", Map.of("LEI-0001", 1));
        sistema.receberLista("bia", Map.of("LEI-0002", 1));

        ResultadoRodada resultado = sistema.fecharRodada();

        assertEquals(2, resultado.getPedidos().size());
        assertEquals("PROTO-1-ana", resultado.getPedidos().get(0).getId());
        assertEquals(new BigDecimal("0.25"), resultado.getPedidos().get(0).getFrete());
        assertEquals("PROTO-1-bia", resultado.getPedidos().get(1).getId());
        assertEquals(new BigDecimal("0.75"), resultado.getPedidos().get(1).getFrete());
        assertEquals(new BigDecimal("5.00"), resultado.getTotalLote());
        assertEquals(2, salvos.size());
    }
}
