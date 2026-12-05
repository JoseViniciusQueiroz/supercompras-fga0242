package supercompras;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import org.junit.Test;

public class PersistenciaRodadaTest {

    @Test
    public void salvaPedidosEmOrdemCrescenteDeCompradorId() {
        List<String> ordemSalva = new ArrayList<>();
        PedidoRepositorio repositorio = repositorioQueRegistra(ordemSalva);
        List<Pedido> pedidos = Arrays.asList(pedido("zoe", "P-3"), pedido("ana", "P-1"), pedido("bia", "P-2"));

        new PersistenciaRodada(repositorio).salvar(pedidos);

        assertEquals(Arrays.asList("ana", "bia", "zoe"), ordemSalva);
    }

    @Test
    public void continuaAposFalhasEAgregaExcecoesComContexto() {
        List<String> ordemTentada = new ArrayList<>();
        PersistenciaException primeiraFalha = new PersistenciaException("falha 1", new IllegalStateException());
        PersistenciaException segundaFalha = new PersistenciaException("falha 2", new IllegalArgumentException());
        PedidoRepositorio repositorio = new PedidoRepositorio() {
            @Override
            public void salvar(Pedido pedido) {
                ordemTentada.add(pedido.getCompradorId());
                if ("ana".equals(pedido.getCompradorId())) {
                    throw primeiraFalha;
                }
                if ("zoe".equals(pedido.getCompradorId())) {
                    throw segundaFalha;
                }
            }

            @Override
            public List<Pedido> buscarPorComprador(String compradorId) {
                return List.of();
            }
        };
        List<Pedido> pedidos = Arrays.asList(
                pedido("zoe", "PROTO-3"),
                pedido("bia", "PROTO-2"),
                pedido("ana", "PROTO-1"));

        try {
            new PersistenciaRodada(repositorio).salvar(pedidos);
            fail("Deveria agregar as falhas de persistencia");
        } catch (PersistenciaException esperada) {
            assertEquals(Arrays.asList("ana", "bia", "zoe"), ordemTentada);
            assertSame(primeiraFalha, esperada.getCause());
            assertEquals(1, esperada.getSuppressed().length);
            assertSame(segundaFalha, esperada.getSuppressed()[0]);
            assertTrue(esperada.getMessage().contains("PROTO-1"));
            assertTrue(esperada.getMessage().contains("Mercado ana"));
            assertTrue(esperada.getMessage().contains("PROTO-3"));
            assertTrue(esperada.getMessage().contains("Mercado zoe"));
        }
    }

    private static PedidoRepositorio repositorioQueRegistra(List<String> ordemSalva) {
        return new PedidoRepositorio() {
            @Override
            public void salvar(Pedido pedido) {
                ordemSalva.add(pedido.getCompradorId());
            }

            @Override
            public List<Pedido> buscarPorComprador(String compradorId) {
                return List.of();
            }
        };
    }

    private static Pedido pedido(String compradorId, String protocolo) {
        Pedido pedido = new Pedido();
        pedido.setCompradorId(compradorId);
        pedido.setProtocolo(protocolo);
        pedido.setMercado("Mercado " + compradorId);
        return pedido;
    }
}
