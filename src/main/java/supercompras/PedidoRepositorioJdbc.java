package supercompras;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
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
        List<Pedido> r = new ArrayList<>();
        try {
            Statement s = conexao.createStatement();
            ResultSet rs = s.executeQuery("SELECT * FROM pedido WHERE comprador_id = '" + compradorId + "'");
            while (rs.next()) {
                String pedidoId = rs.getString("id");
                String idComprador = rs.getString("comprador_id");
                String mercado = rs.getString("mercado");
                String protocolo = rs.getString("protocolo");
                BigDecimal subtotal = rs.getBigDecimal("subtotal");
                BigDecimal frete = rs.getBigDecimal("frete");
                BigDecimal total = rs.getBigDecimal("total");
                Map<String, Integer> itens = new LinkedHashMap<>();
                Map<String, BigDecimal> valoresPorSku = new LinkedHashMap<>();
                Statement s2 = conexao.createStatement();
                ResultSet ri = s2.executeQuery("SELECT * FROM pedido_item WHERE pedido_id = '" + pedidoId + "'");
                while (ri.next()) {
                    String sku = ri.getString("sku");
                    itens.put(sku, ri.getInt("quantidade"));
                    valoresPorSku.put(sku, ri.getBigDecimal("valor"));
                }
                r.add(new Pedido(
                        pedidoId, idComprador, mercado, protocolo, itens, valoresPorSku, subtotal, frete, total));
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return r;
    }
}