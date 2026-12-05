package supercompras;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Proxy;
import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.junit.Test;

public class BuscaPorCompradorSegurancaTest {

    @Test
    public void buscaConverteFalhaSqlEmPersistenciaExceptionComCausa() throws Exception {
        try (Connection conexao = novoBanco()) {
            PedidoRepositorioJdbc repositorio = new PedidoRepositorioJdbc(conexao);
            try (Statement statement = conexao.createStatement()) {
                statement.execute("DROP TABLE pedido");
            }

            try {
                repositorio.buscarPorComprador("ana");
                fail("A falha SQL deve ser propagada como PersistenciaException");
            } catch (PersistenciaException esperada) {
                assertTrue(esperada.getCause() instanceof SQLException);
            }
        }
    }

    @Test
    public void tentativaDeSqlHostilNaoAlteraPedidos() throws Exception {
        try (Connection conexao = novoBanco()) {
            PedidoRepositorioJdbc repositorio = new PedidoRepositorioJdbc(conexao);
            repositorio.salvar(pedido("ana"));

            try {
                repositorio.buscarPorComprador("ana'; DELETE FROM pedido; --");
            } catch (EntradaInvalidaException esperada) {
                // A validação RN-01 pode recusar a entrada antes de chegar ao banco.
            }

            assertEquals(1, repositorio.buscarPorComprador("ana").size());
        }
    }

    @Test
    public void buscaFechaTodosOsRecursosEDeixaAbertaAConexao() throws Exception {
        try (Connection real = novoBanco()) {
            new PedidoRepositorioJdbc(real).salvar(pedido("ana"));
            List<AutoCloseable> abertos = new ArrayList<>();
            List<Object> fechados = new ArrayList<>();
            Connection espia = espiar(real, abertos, fechados);
            PedidoRepositorioJdbc repositorio = new PedidoRepositorioJdbc(espia);
            abertos.clear();
            fechados.clear();

            repositorio.buscarPorComprador("ana");

            assertRecursosFechados(abertos, fechados);
            assertTrue("A conexão pertence ao chamador", !real.isClosed());
        }
    }

    @Test
    public void buscaFechaTodosOsRecursosQuandoConsultaFalha() throws Exception {
        try (Connection real = novoBanco()) {
            PedidoRepositorioJdbc repositorioReal = new PedidoRepositorioJdbc(real);
            repositorioReal.salvar(pedido("ana"));
            List<AutoCloseable> abertos = new ArrayList<>();
            List<Object> fechados = new ArrayList<>();
            Connection espia = espiar(real, abertos, fechados);
            PedidoRepositorioJdbc repositorio = new PedidoRepositorioJdbc(espia);
            abertos.clear();
            fechados.clear();
            try (Statement statement = real.createStatement()) {
                statement.execute("DROP TABLE pedido_item");
            }

            try {
                repositorio.buscarPorComprador("ana");
                fail("A falha ao consultar itens deve ser propagada");
            } catch (PersistenciaException esperada) {
                assertTrue(esperada.getCause() instanceof SQLException);
            }

            assertRecursosFechados(abertos, fechados);
            assertTrue("A conexão pertence ao chamador", !real.isClosed());
        }
    }

    private static Connection novoBanco() throws SQLException {
        return DriverManager.getConnection("jdbc:h2:mem:busca_segura_" + System.nanoTime() + ";DB_CLOSE_DELAY=-1");
    }

    private static Pedido pedido(String comprador) {
        Pedido pedido = new Pedido();
        pedido.setId("P-1-" + comprador);
        pedido.setCompradorId(comprador);
        pedido.setMercado("Mercado Bom");
        pedido.setProtocolo("P-1");
        Map<String, Integer> itens = new HashMap<>();
        itens.put("LEI-0001", 2);
        pedido.setItens(itens);
        Map<String, BigDecimal> valores = new HashMap<>();
        valores.put("LEI-0001", new BigDecimal("5.00"));
        pedido.setValoresPorSku(valores);
        pedido.setSubtotal(new BigDecimal("5.00"));
        pedido.setFrete(new BigDecimal("1.00"));
        pedido.setTotal(new BigDecimal("6.00"));
        return pedido;
    }

    private static Connection espiar(
            Connection real, List<AutoCloseable> abertos, List<Object> fechados) {
        return (Connection) Proxy.newProxyInstance(
                Connection.class.getClassLoader(),
                new Class<?>[] { Connection.class },
                (proxy, metodo, argumentos) -> {
                    if ("close".equals(metodo.getName())) {
                        throw new AssertionError("O repositório não deve fechar a conexão");
                    }
                    Object resultado = invocar(metodo, real, argumentos);
                    if (resultado instanceof Statement) {
                        return embrulhar(resultado, metodo.getReturnType(), abertos, fechados);
                    }
                    return resultado;
                });
    }

    private static Object embrulhar(
            Object real, Class<?> tipo, List<AutoCloseable> abertos, List<Object> fechados) {
        Object[] proxy = new Object[1];
        proxy[0] = Proxy.newProxyInstance(
                tipo.getClassLoader(),
                new Class<?>[] { tipo },
                (alvo, metodo, argumentos) -> {
                    if ("close".equals(metodo.getName())) {
                        fechados.add(alvo);
                    }
                    Object resultado = invocar(metodo, real, argumentos);
                    if (resultado instanceof ResultSet) {
                        return embrulhar(resultado, ResultSet.class, abertos, fechados);
                    }
                    return resultado;
                });
        abertos.add((AutoCloseable) proxy[0]);
        return proxy[0];
    }

    private static Object invocar(java.lang.reflect.Method metodo, Object alvo, Object[] argumentos)
            throws Throwable {
        try {
            return metodo.invoke(alvo, argumentos);
        } catch (InvocationTargetException erro) {
            throw erro.getCause();
        }
    }

    private static void assertRecursosFechados(List<AutoCloseable> abertos, List<Object> fechados) {
        assertTrue("A busca deve abrir recursos JDBC", !abertos.isEmpty());
        for (AutoCloseable recurso : abertos) {
            assertTrue("Recurso JDBC não fechado: " + recurso, fechados.stream().anyMatch(f -> f == recurso));
        }
    }
}
