package supercompras;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.fail;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

import org.junit.Test;

/** RN-08: compra na cotação mais barata e, se a compra falhar, tenta a próxima (fail-over). */
public class ExecutorCompraTest {

    private static final Map<String, Integer> LOTE = Map.of("LEI-0001", 2);

    private final MercadoDuble mercadoA = new MercadoDuble("mercado-a", "2.50", "1.00");
    private final MercadoDuble mercadoB = new MercadoDuble("mercado-b", "2.50", "1.00");

    // ---------- caminho feliz ----------

    @Test
    public void compraNoPrimeiroEPara() {
        CompraRealizada compra = comprarEmAeDepoisB();

        assertEquals("PROTO-mercado-a", compra.protocolo());
        assertEquals(1, mercadoA.compras());
        assertEquals(0, mercadoB.compras());
    }

    @Test
    public void devolveACotacaoVencedora() {
        CotacaoValida cotacaoDeA = cotacao(mercadoA);

        CompraRealizada compra = ExecutorCompra.comprar(List.of(cotacaoDeA, cotacao(mercadoB)), LOTE);

        assertSame(cotacaoDeA, compra.cotacao());
    }

    // ---------- fail-over ----------

    @Test
    public void failOverQuandoPrimeiroEstaIndisponivel() {
        mercadoA.falhandoNaCompraCom(new MercadoIndisponivelException("fora do ar"));
        assertCompraFeitaEmB();
    }

    @Test
    public void failOverQuandoPrimeiroLancaRuntimeException() {
        mercadoA.falhandoNaCompraCom(new IllegalStateException("defeito no mercado"));
        assertCompraFeitaEmB();
    }

    @Test
    public void protocoloNuloContaComoFalha() {
        mercadoA.devolvendoProtocoloNulo();
        assertCompraFeitaEmB();
    }

    @Test
    public void protocoloVazioContaComoFalha() {
        mercadoA.devolvendoProtocolo("");
        assertCompraFeitaEmB();
    }

    @Test
    public void protocoloEmBrancoContaComoFalha() {
        mercadoA.devolvendoProtocolo("  \t ");
        assertCompraFeitaEmB();
    }

    // ---------- nenhuma compra ----------

    @Test(expected = SemCotacaoValidaException.class)
    public void semCotacoesLancaSemCotacaoValida() {
        ExecutorCompra.comprar(List.of(), LOTE);
    }

    @Test
    public void todasFalhamLancaCompraNaoRealizada() {
        mercadoA.falhandoNaCompraCom(new MercadoIndisponivelException("fora do ar"));
        mercadoB.devolvendoProtocoloNulo();

        try {
            comprarEmAeDepoisB();
            fail("deveria lançar CompraNaoRealizadaException");
        } catch (CompraNaoRealizadaException esperada) {
            assertEquals(1, mercadoA.compras());
            assertEquals(1, mercadoB.compras());
        }
    }

    @Test
    public void errorPropagaENaoTentaOProximo() {
        mercadoA.falhandoNaCompraCom(new InternalError("falha da JVM"));

        try {
            comprarEmAeDepoisB();
            fail("o Error deveria ter propagado");
        } catch (InternalError esperado) {
            assertEquals(0, mercadoB.compras());
        }
    }

    // ---------- auxiliares ----------

    private CompraRealizada comprarEmAeDepoisB() {
        return ExecutorCompra.comprar(List.of(cotacao(mercadoA), cotacao(mercadoB)), LOTE);
    }

    private void assertCompraFeitaEmB() {
        CompraRealizada compra = comprarEmAeDepoisB();

        assertEquals("PROTO-mercado-b", compra.protocolo());
        assertSame(mercadoB, compra.cotacao().mercado());
        assertEquals(1, mercadoA.compras());
    }

    /** Monta à mão a cotação que o Cotador (RN-04) devolveria para o lote. */
    private static CotacaoValida cotacao(MercadoDuble mercado) {
        return new CotacaoValida(mercado, mercado.nome(), Map.of("LEI-0001", new BigDecimal("2.50")), new BigDecimal("1.00"));
    }
}