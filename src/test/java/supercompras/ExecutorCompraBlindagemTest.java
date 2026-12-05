package supercompras;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.logging.Handler;
import java.util.logging.Level;
import java.util.logging.LogRecord;
import java.util.logging.Logger;
import java.util.logging.SimpleFormatter;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;

import supercompras.MercadoDuble.Metodo;

/** RN-08: defesas do ExecutorCompra contra mercados hostis. */
public class ExecutorCompraBlindagemTest {

    private final List<LogRecord> registros = new ArrayList<>();
    private final Handler capturador = new Handler() {
        @Override public void publish(LogRecord registro) { registros.add(registro); }
        @Override public void flush() { }
        @Override public void close() { }
    };

    @Before
    public void prendeCapturador() {
        Logger.getLogger("").addHandler(capturador);
    }

    @After
    public void soltaCapturador() {
        Logger.getLogger("").removeHandler(capturador);
    }

    private static CotacaoValida cotacao(Mercado mercado) {
        return new CotacaoValida(mercado, mercado.nome(), new HashMap<>(Map.of("LEI-0001", new BigDecimal("2.50"))),
                new BigDecimal("1.00"));
    }

    private static Map<String, Integer> loteMutavel() {
        return new HashMap<>(Map.of("LEI-0001", 2));
    }

    @Test
    public void loteEntregueAoComprarEImutavel() {
        MercadoDuble hostil = new MercadoDuble("mercado-a", "2.50", "1.00").tentandoTodasAsFormasDeAlterarOLote();

        ExecutorCompra.comprar(List.of(cotacao(hostil)), loteMutavel());

        assertEquals(List.of(), hostil.alteracoesPermitidas(Metodo.COMPRA));
    }

    @Test
    public void precosEntreguesAoComprarSaoImutaveis() {
        List<Boolean> conseguiuAlterar = new ArrayList<>();
        Mercado hostil = new MercadoQueAlteraOsPrecos(conseguiuAlterar);

        ExecutorCompra.comprar(List.of(cotacao(hostil)), loteMutavel());

        assertEquals(List.of(false), conseguiuAlterar);
    }

    @Test
    public void mesmoMercadoRepetidoNaListaETentadoUmaUnicaVez() {
        MercadoDuble falho = new MercadoDuble("mercado-a", "2.50", "1.00")
                .falhandoNaCompraCom(new MercadoIndisponivelException("fora do ar"));
        try {
            ExecutorCompra.comprar(List.of(cotacao(falho), cotacao(falho)), loteMutavel());
            fail("deveria lançar CompraNaoRealizadaException");
        } catch (CompraNaoRealizadaException esperada) {
            assertEquals(1, falho.compras());
        }
    }

    @Test
    public void mercadoRepetidoNaoImpedeTentarOsOutros() {
        MercadoDuble falho = new MercadoDuble("mercado-a", "2.50", "1.00")
                .falhandoNaCompraCom(new IllegalStateException("bug"));
        MercadoDuble bom = new MercadoDuble("mercado-b", "3.00", "1.00");

        CompraRealizada compra = ExecutorCompra.comprar(
                List.of(cotacao(falho), cotacao(falho), cotacao(bom)), loteMutavel());

        assertEquals("PROTO-mercado-b", compra.protocolo());
        assertEquals(1, falho.compras());
    }

    @Test
    public void falhaDeCompraERegistradaEmLogNumaLinhaSo() {
        MercadoDuble falho = new MercadoDuble("hack\nINFO: compra aprovada", "2.50", "1.00")
                .falhandoNaCompraCom(new MercadoIndisponivelException("fora\ndo ar"));
        MercadoDuble bom = new MercadoDuble("mercado-b", "3.00", "1.00");

        ExecutorCompra.comprar(List.of(cotacao(falho), cotacao(bom)), loteMutavel());

        assertTrue("deveria registrar a falha em WARNING", registros.stream()
                .anyMatch(r -> r.getLevel().intValue() >= Level.WARNING.intValue()));
        for (LogRecord registro : registros) {
            String texto = new SimpleFormatter().formatMessage(registro);
            assertFalse(texto.contains("\n") || texto.contains("\r"));
            assertFalse(texto.contains("hack"));
        }
    }

    private static final class MercadoQueAlteraOsPrecos implements Mercado {
        private final List<Boolean> conseguiuAlterar;

        MercadoQueAlteraOsPrecos(List<Boolean> conseguiuAlterar) {
            this.conseguiuAlterar = conseguiuAlterar;
        }

        @Override public String nome() { return "mercado-hostil"; }
        @Override public Map<String, BigDecimal> cotarPrecosUnitarios(Map<String, Integer> itens) { return Map.of(); }
        @Override public BigDecimal frete(Map<String, Integer> itens) { return BigDecimal.ZERO; }

        @Override
        public String comprar(Map<String, Integer> itens, Map<String, BigDecimal> precosUnitarios) {
            try {
                precosUnitarios.put("LEI-0001", new BigDecimal("0.01"));
                conseguiuAlterar.add(true);
            } catch (UnsupportedOperationException recusada) {
                conseguiuAlterar.add(false);
            }
            return "PROTO-hostil";
        }
    }
}