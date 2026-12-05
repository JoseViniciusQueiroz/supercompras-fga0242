package supercompras;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

import java.lang.reflect.Proxy;
import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicBoolean;

import org.junit.Test;

public class PedidoRepositorioJdbcTest {

    private Pedido criarPedido(String comprador, String mercado, String protocolo) {
        Pedido p = new Pedido();
        p.setId(protocolo + "-" + comprador);
        p.setCompradorId(comprador);
        p.setMercado(mercado);
        p.setProtocolo(protocolo);
        Map<String, Integer> itens = new LinkedHashMap<>();
        itens.put("LEI-0001", 2);
        Map<String, BigDecimal> valores = new LinkedHashMap<>();
        valores.put("LEI-0001", new BigDecimal("5.00"));
        p.setItens(itens);
        p.setValoresPorSku(valores);
        p.setSubtotal(new BigDecimal("5.00"));
        p.setFrete(new BigDecimal("1.00"));
        p.setTotal(new BigDecimal("6.00"));
        return p;
    }

    @Test
    public void caracterizaSalvarEBuscarCaminhoFeliz() throws Exception {
        try (Connection c = DriverManager.getConnection("jdbc:h2:mem:caract_repo;DB_CLOSE_DELAY=-1")) {
            PedidoRepositorioJdbc repo = new PedidoRepositorioJdbc(c);
            Pedido pedido = criarPedido("ana", "Mercado Bom", "P-1");

            repo.salvar(pedido);
            List<Pedido> encontrados = repo.buscarPorComprador("ana");

            assertEquals(1, encontrados.size());
            Pedido lido = encontrados.get(0);
            assertEquals("P-1-ana", lido.getId());
            assertEquals("Mercado Bom", lido.getMercado());
            assertEquals(Integer.valueOf(2), lido.getItens().get("LEI-0001"));
            assertEquals(new BigDecimal("6.00"), lido.getTotal());
        }
    }

    @Test
    public void buscarPorCompradorRejeitaIdentificadorInvalido() throws Exception {
        try (Connection c = DriverManager.getConnection("jdbc:h2:mem:rn11_id_invalido;DB_CLOSE_DELAY=-1")) {
            PedidoRepositorioJdbc repo = new PedidoRepositorioJdbc(c);

            try {
                repo.buscarPorComprador("Ana");
                fail("Deveria rejeitar identificador de comprador invalido");
            } catch (EntradaInvalidaException esperado) {
                assertTrue(esperado.getMessage().contains("comprador"));
            }
        }
    }

    @Test
    public void buscarPorCompradorNaoExponePedidosComSqlInjection() throws Exception {
        try (Connection c = DriverManager.getConnection("jdbc:h2:mem:rn11_busca_injection;DB_CLOSE_DELAY=-1")) {
            PedidoRepositorioJdbc repo = new PedidoRepositorioJdbc(c);
            repo.salvar(criarPedido("ana", "Mercado A", "P-1"));
            repo.salvar(criarPedido("bia", "Mercado B", "P-2"));

            try {
                List<Pedido> encontrados = repo.buscarPorComprador("' OR '1'='1");
                assertTrue("A tentativa de injecao nao deve retornar pedidos", encontrados.isEmpty());
            } catch (EntradaInvalidaException esperado) {
                assertTrue(esperado.getMessage().contains("comprador"));
            }
        }
    }

    @Test
    public void pedidoBuscadoExponeMapasInmutables() throws Exception {
        try (Connection c = DriverManager.getConnection("jdbc:h2:mem:rn12_mapas_imutaveis;DB_CLOSE_DELAY=-1")) {
            PedidoRepositorioJdbc repo = new PedidoRepositorioJdbc(c);
            repo.salvar(criarPedido("ana", "Mercado Bom", "P-1"));
            Pedido encontrado = repo.buscarPorComprador("ana").get(0);

            try {
                encontrado.getItens().put("LEI-0002", 1);
                fail("Mapa de itens deveria ser imutavel");
            } catch (UnsupportedOperationException esperado) {
            }

            try {
                encontrado.getValoresPorSku().put("LEI-0002", new BigDecimal("2.00"));
                fail("Mapa de valores deveria ser imutavel");
            } catch (UnsupportedOperationException esperado) {
            }
        }
    }

    @Test
    public void construtorLancaPersistenciaExceptionEFechaStatementQuandoSqlFalha() {
        SQLException erroSql = new SQLException("falha ao criar tabela");
        AtomicBoolean statementFechado = new AtomicBoolean(false);

        Statement stmtProxy = (Statement) Proxy.newProxyInstance(
                Statement.class.getClassLoader(),
                new Class<?>[] { Statement.class },
                (proxy, method, args) -> {
                    if ("execute".equals(method.getName())) {
                        throw erroSql;
                    }
                    if ("close".equals(method.getName())) {
                        statementFechado.set(true);
                        return null;
                    }
                    return null;
                });

        Connection connProxy = (Connection) Proxy.newProxyInstance(
                Connection.class.getClassLoader(),
                new Class<?>[] { Connection.class },
                (proxy, method, args) -> {
                    if ("createStatement".equals(method.getName())) {
                        return stmtProxy;
                    }
                    return null;
                });

        try {
            new PedidoRepositorioJdbc(connProxy);
            fail("Deveria lancar PersistenciaException quando falha ao criar esquema");
        } catch (PersistenciaException e) {
            assertSame(erroSql, e.getCause());
            assertTrue("Statement deveria ser fechado mesmo em falha", statementFechado.get());
        }
    }

    @Test
    public void salvarPersisteLiteralmenteNomeDeMercadoComAspasEComandoSql() throws Exception {
        String mercadoHostil = "Mercado 'Bom'; DROP TABLE pedido; --";
        try (Connection c = DriverManager.getConnection("jdbc:h2:mem:rn11_salvar;DB_CLOSE_DELAY=-1")) {
            PedidoRepositorioJdbc repo = new PedidoRepositorioJdbc(c);
            Pedido pedido = criarPedido("bia", mercadoHostil, "P-2");

            repo.salvar(pedido);
            List<Pedido> encontrados = repo.buscarPorComprador("bia");

            assertEquals(1, encontrados.size());
            assertEquals(mercadoHostil, encontrados.get(0).getMercado());
        }
    }

    @Test
    public void salvarFazRollbackERestauraAutoCommitQuandoItemFalha() throws Exception {
        try (Connection c = DriverManager.getConnection("jdbc:h2:mem:rn12_rollback;DB_CLOSE_DELAY=-1")) {
            PedidoRepositorioJdbc repo = new PedidoRepositorioJdbc(c);
            Pedido pedido = criarPedido("caio", "Mercado Bom", "P-3");
            // SKU maior que VARCHAR(20) forca erro SQL ao inserir em pedido_item
            Map<String, Integer> itensComSkuLongo = new LinkedHashMap<>(pedido.getItens());
            itensComSkuLongo.put("SKU-MUITO-LONGO-PARA-TABELA-123", 1);
            pedido.setItens(itensComSkuLongo);

            try {
                repo.salvar(pedido);
                fail("Deveria lancar PersistenciaException ao falhar item");
            } catch (PersistenciaException esperado) {
                assertTrue(esperado.getCause() instanceof SQLException);
            }

            assertFalse("Conexao nao pode ser fechada pelo repositorio", c.isClosed());
            assertTrue("autoCommit deve voltar para true apos falha", c.getAutoCommit());
            assertEquals("Nao deve sobrar pedido orfao apos rollback", 0, repo.buscarPorComprador("caio").size());
        }
    }

    @Test
    public void salvarPreservaAutoCommitFalseOriginal() throws Exception {
        try (Connection c = DriverManager.getConnection("jdbc:h2:mem:rn12_autocommit_false;DB_CLOSE_DELAY=-1")) {
            PedidoRepositorioJdbc repo = new PedidoRepositorioJdbc(c);
            c.setAutoCommit(false);

            repo.salvar(criarPedido("duda", "Mercado Bom", "P-4"));

            assertFalse("autoCommit deve permanecer false como estava antes", c.getAutoCommit());
            assertEquals(1, repo.buscarPorComprador("duda").size());
        }
    }
}
