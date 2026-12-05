package supercompras;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

public class PedidoRepositorioJdbc implements PedidoRepositorio {
    private static final String SQL_CREATE_PEDIDO =
            "CREATE TABLE IF NOT EXISTS pedido (id VARCHAR(200) PRIMARY KEY, comprador_id VARCHAR(100), "
            + "mercado VARCHAR(200), protocolo VARCHAR(200), subtotal DECIMAL(19,2), frete DECIMAL(19,2), total DECIMAL(19,2))";
    private static final String SQL_CREATE_ITEM =
            "CREATE TABLE IF NOT EXISTS pedido_item (pedido_id VARCHAR(200), sku VARCHAR(20), "
            + "quantidade INT, valor DECIMAL(19,2))";
    private static final String SQL_INSERT_PEDIDO =
            "INSERT INTO pedido (id, comprador_id, mercado, protocolo, subtotal, frete, total) VALUES (?, ?, ?, ?, ?, ?, ?)";
    private static final String SQL_INSERT_ITEM =
            "INSERT INTO pedido_item (pedido_id, sku, quantidade, valor) VALUES (?, ?, ?, ?)";
    private static final String SQL_SELECT_PEDIDOS =
            "SELECT id, comprador_id, mercado, protocolo, subtotal, frete, total FROM pedido WHERE comprador_id = ?";
    private static final String SQL_SELECT_ITENS =
            "SELECT sku, quantidade, valor FROM pedido_item WHERE pedido_id = ?";

    private final Connection conexao;

    public PedidoRepositorioJdbc(Connection conexao) {
        this.conexao = Objects.requireNonNull(conexao, "Conexao nao pode ser nula");
        try (Statement s = this.conexao.createStatement()) {
            s.execute(SQL_CREATE_PEDIDO);
            s.execute(SQL_CREATE_ITEM);
        } catch (SQLException e) {
            throw new PersistenciaException("Falha ao criar esquema do repositorio", e);
        }
    }

    public void salvar(Pedido p) {
        Objects.requireNonNull(p, "Pedido nao pode ser nulo");
        boolean autoCommitOriginal = lerAutoCommit();
        try {
            if (autoCommitOriginal) {
                conexao.setAutoCommit(false);
            }
            inserirPedido(p);
            inserirItens(p);
            conexao.commit();
        } catch (SQLException e) {
            fazerRollback(e);
            throw new PersistenciaException("Falha ao salvar pedido", e);
        } finally {
            restaurarAutoCommit(autoCommitOriginal);
        }
    }

    private boolean lerAutoCommit() {
        try {
            return conexao.getAutoCommit();
        } catch (SQLException e) {
            throw new PersistenciaException("Falha ao consultar autoCommit da conexao", e);
        }
    }

    private void inserirPedido(Pedido p) throws SQLException {
        try (PreparedStatement ps = conexao.prepareStatement(SQL_INSERT_PEDIDO)) {
            ps.setString(1, p.getId());
            ps.setString(2, p.getCompradorId());
            ps.setString(3, p.getMercado());
            ps.setString(4, p.getProtocolo());
            ps.setBigDecimal(5, p.getSubtotal());
            ps.setBigDecimal(6, p.getFrete());
            ps.setBigDecimal(7, p.getTotal());
            ps.executeUpdate();
        }
    }

    private void inserirItens(Pedido p) throws SQLException {
        try (PreparedStatement ps = conexao.prepareStatement(SQL_INSERT_ITEM)) {
            for (Map.Entry<String, Integer> e : p.getItens().entrySet()) {
                ps.setString(1, p.getId());
                ps.setString(2, e.getKey());
                ps.setInt(3, e.getValue());
                ps.setBigDecimal(4, p.getValoresPorSku().get(e.getKey()));
                ps.executeUpdate();
            }
        }
    }

    private void fazerRollback(SQLException erroOriginal) {
        try {
            conexao.rollback();
        } catch (SQLException rollbackEx) {
            erroOriginal.addSuppressed(rollbackEx);
        }
    }

    private void restaurarAutoCommit(boolean autoCommitOriginal) {
        try {
            if (conexao.getAutoCommit() != autoCommitOriginal) {
                conexao.setAutoCommit(autoCommitOriginal);
            }
        } catch (SQLException ignored) {
            // nao sobrescreve excecao principal se a conexao ja falhou
        }
    }

    public List<Pedido> buscarPorComprador(String compradorId) {
        ValidadorComprador.validar(compradorId);
        List<Pedido> pedidos = new ArrayList<>();
        try (PreparedStatement consultaPedidos = conexao.prepareStatement(SQL_SELECT_PEDIDOS)) {
            consultaPedidos.setString(1, compradorId);
            try (ResultSet resultadosPedidos = consultaPedidos.executeQuery()) {
                while (resultadosPedidos.next()) {
                    Pedido pedido = mapearPedido(resultadosPedidos);
                    carregarItens(pedido);
                    tornarMapasImutaveis(pedido);
                    pedidos.add(pedido);
                }
            }
        } catch (SQLException e) {
            throw new PersistenciaException("Falha ao buscar pedidos do comprador", e);
        }
        return pedidos;
    }

    private Pedido mapearPedido(ResultSet resultado) throws SQLException {
        Pedido pedido = new Pedido();
        pedido.setId(resultado.getString("id"));
        pedido.setCompradorId(resultado.getString("comprador_id"));
        pedido.setMercado(resultado.getString("mercado"));
        pedido.setProtocolo(resultado.getString("protocolo"));
        pedido.setSubtotal(resultado.getBigDecimal("subtotal"));
        pedido.setFrete(resultado.getBigDecimal("frete"));
        pedido.setTotal(resultado.getBigDecimal("total"));
        return pedido;
    }

    private void carregarItens(Pedido pedido) throws SQLException {
        try (PreparedStatement consultaItens = conexao.prepareStatement(SQL_SELECT_ITENS)) {
            consultaItens.setString(1, pedido.getId());
            try (ResultSet resultadosItens = consultaItens.executeQuery()) {
                while (resultadosItens.next()) {
                    String sku = resultadosItens.getString("sku");
                    pedido.getItens().put(sku, resultadosItens.getInt("quantidade"));
                    pedido.getValoresPorSku().put(sku, resultadosItens.getBigDecimal("valor"));
                }
            }
        }
    }

    private void tornarMapasImutaveis(Pedido pedido) {
        pedido.setItens(Collections.unmodifiableMap(new LinkedHashMap<>(pedido.getItens())));
        pedido.setValoresPorSku(Collections.unmodifiableMap(new LinkedHashMap<>(pedido.getValoresPorSku())));
    }
}
