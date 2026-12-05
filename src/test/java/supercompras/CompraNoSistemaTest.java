package supercompras;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

import org.junit.Test;

/** RN-08 de ponta a ponta: a compra com fail-over pelo SistemaCompras (API pública). */
public class CompraNoSistemaTest {

    private static final Map<String, Integer> LISTA = Map.of("LEI-0001", 2);

    private final PedidoRepositorioEmMemoria repo = new PedidoRepositorioEmMemoria();

    private SistemaCompras sistemaCom(Mercado... mercados) {
        SistemaCompras sistema = new SistemaCompras(List.of(mercados), repo);
        sistema.receberLista("ana", LISTA);
        return sistema;
    }

    private static MercadoDuble barato() {
        return new MercadoDuble("mercado-a", "2.50", "1.00");   
    }

    private static MercadoDuble caro() {
        return new MercadoDuble("mercado-b", "3.00", "1.00");   
    }

    @Test
    public void compraNoMaisBaratoENaoTentaOsOutros() {
        MercadoDuble a = barato();
        MercadoDuble b = caro();

        ResultadoRodada resultado = sistemaCom(a, b).fecharRodada();

        assertEquals("mercado-a", resultado.getMercadoVencedor());
        assertEquals(1, a.compras());
        assertEquals(0, b.compras());
    }

    @Test
    public void quandoOMaisBaratoRecusaCompraNoSeguinte() {
        MercadoDuble a = barato().falhandoNaCompraCom(new MercadoIndisponivelException("fora do ar"));
        MercadoDuble b = caro();

        ResultadoRodada resultado = sistemaCom(a, b).fecharRodada();

        assertEquals("mercado-b", resultado.getMercadoVencedor());
        assertEquals("PROTO-mercado-b", resultado.getProtocolo());
        assertEquals(new BigDecimal("7.00"), resultado.getTotalLote());
        assertEquals("mercado-b", resultado.getPedidos().get(0).getMercado());
        assertEquals("PROTO-mercado-b-ana", resultado.getPedidos().get(0).getId());
    }

    @Test
    public void protocoloEmBrancoDoMaisBaratoContaComoFalha() {
        MercadoDuble a = barato().devolvendoProtocolo("   ");
        MercadoDuble b = caro();

        ResultadoRodada resultado = sistemaCom(a, b).fecharRodada();

        assertEquals("PROTO-mercado-b", resultado.getProtocolo());
    }

    @Test
    public void semCotacaoValidaLancaSemCotacaoValidaException() {
        MercadoDuble a = barato().falhandoNaCotacaoCom(new MercadoIndisponivelException("fora do ar"));
        try {
            sistemaCom(a).fecharRodada();
            fail("deveria lançar SemCotacaoValidaException");
        } catch (SemCotacaoValidaException esperada) {
            assertEquals(0, a.compras());
        }
    }

    @Test
    public void listasContinuamPendentesDepoisDeSemCotacaoValida() {
        SistemaCompras sistema = sistemaCom(
                barato().falhandoNaCotacaoCom(new MercadoIndisponivelException("fora do ar")));
        try {
            sistema.fecharRodada();
            fail("deveria lançar SemCotacaoValidaException");
        } catch (SemCotacaoValidaException esperada) {
            // ok
        }
        try {
            sistema.fecharRodada();   
            fail("deveria lançar SemCotacaoValidaException de novo");
        } catch (SemCotacaoValidaException esperada) {
            // ok: a lista da ana continua pendente
        }
    }

    @Test
    public void todosRecusamLancaCompraNaoRealizadaENadaESalvo() {
        MercadoDuble a = barato().falhandoNaCompraCom(new MercadoIndisponivelException("fora do ar"));
        MercadoDuble b = caro().devolvendoProtocoloNulo();
        try {
            sistemaCom(a, b).fecharRodada();
            fail("deveria lançar CompraNaoRealizadaException");
        } catch (CompraNaoRealizadaException esperada) {
            assertEquals(1, a.compras());
            assertEquals(1, b.compras());
            assertTrue(repo.buscarPorComprador("ana").isEmpty());
        }
    }

    @Test
    public void listasContinuamPendentesDepoisDeCompraNaoRealizada() {
        SistemaCompras sistema = sistemaCom(
                barato().falhandoNaCompraCom(new MercadoIndisponivelException("fora do ar")));
        try {
            sistema.fecharRodada();
            fail("deveria lançar CompraNaoRealizadaException");
        } catch (CompraNaoRealizadaException esperada) {
            // ok
        }
        try {
            sistema.fecharRodada();
            fail("deveria lançar CompraNaoRealizadaException de novo");
        } catch (CompraNaoRealizadaException esperada) {
        }
    }

    @Test(expected = InternalError.class)
    public void errorNaCompraPropaga() {
        sistemaCom(barato().falhandoNaCompraCom(new InternalError("jvm"))).fecharRodada();
    }
}