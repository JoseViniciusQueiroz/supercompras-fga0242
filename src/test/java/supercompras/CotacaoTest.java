package supercompras;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertThrows;

import java.util.List;
import java.util.Map;

import org.junit.Test;


public class CotacaoTest {

    private static final String FRETE = "1.00";
    private static final String PRECO_MENOR = "2.50";
    private static final String PRECO_MAIOR = "3.00";

    @Test
    public void mercadoIndisponivelNaCotacaoNaoVence() {
        MercadoDuble indisponivel = new MercadoDuble("mercado-a", PRECO_MENOR, FRETE)
                .falhandoNaCotacaoCom(new MercadoIndisponivelException("fora do ar"));
        MercadoDuble disponivel = new MercadoDuble("mercado-b", PRECO_MAIOR, FRETE);

        ResultadoRodada resultado = fecharRodadaCom(indisponivel, disponivel);

        assertEquals("mercado-b", resultado.getMercadoVencedor());
    }

    @Test
    public void runtimeExceptionNaCotacaoNaoVence() {
        MercadoDuble quebrado = new MercadoDuble("mercado-a", PRECO_MENOR, FRETE)
                .falhandoNaCotacaoCom(new IllegalStateException("bug do mercado"));
        MercadoDuble disponivel = new MercadoDuble("mercado-b", PRECO_MAIOR, FRETE);

        ResultadoRodada resultado = fecharRodadaCom(quebrado, disponivel);

        assertEquals("mercado-b", resultado.getMercadoVencedor());
    }

    @Test
    public void cotacaoNulaNaoVence() {
        MercadoDuble semCotacao = new MercadoDuble("mercado-a", PRECO_MENOR, FRETE).devolvendoCotacaoNula();
        MercadoDuble disponivel = new MercadoDuble("mercado-b", PRECO_MAIOR, FRETE);

        ResultadoRodada resultado = fecharRodadaCom(semCotacao, disponivel);

        assertEquals("mercado-b", resultado.getMercadoVencedor());
    }

    // ERRADO: Error é problema da JVM e deveria propagar; o legado captura Throwable.
    @Test
    public void legadoEngoleErrorDaCotacaoECompraDeOutroMercado() {
        MercadoDuble comErro = new MercadoDuble("mercado-a", PRECO_MENOR, FRETE)
                .falhandoNaCotacaoCom(new InternalError("falha simulada da JVM"));
        MercadoDuble disponivel = new MercadoDuble("mercado-b", PRECO_MAIOR, FRETE);

        ResultadoRodada resultado = fecharRodadaCom(comErro, disponivel);

        assertEquals("mercado-b", resultado.getMercadoVencedor());
    }

    // ERRADO: SKU ausente é "não temos o item" e desqualifica; o legado soma como preço zero,
    // compra do mercado incompleto e quebra com NullPointerException ao ratear o SKU sem preço.
    @Test
    public void legadoCompraDeMercadoSemUmSkuEQuebraNoRateio() {
        MercadoDuble incompleto = new MercadoDuble("mercado-a", PRECO_MENOR, FRETE).semPrecoPara("ARR-0001");
        MercadoDuble completo = new MercadoDuble("mercado-b", PRECO_MAIOR, FRETE);

        assertThrows(NullPointerException.class,
                () -> fecharRodadaCom(Map.of("LEI-0001", 2, "ARR-0001", 1), incompleto, completo));
        assertEquals(1, incompleto.compras());
        assertEquals(0, completo.compras());
    }

    // ERRADO: o preço mínimo é 0,01; o legado aceita preço zero.
    @Test
    public void legadoAceitaPrecoZero() {
        MercadoDuble precoZero = new MercadoDuble("mercado-a", "0.00", FRETE);
        MercadoDuble disponivel = new MercadoDuble("mercado-b", PRECO_MAIOR, FRETE);

        ResultadoRodada resultado = fecharRodadaCom(precoZero, disponivel);

        assertEquals("mercado-a", resultado.getMercadoVencedor());
    }

    // ERRADO: mercado sem nome deveria ser desqualificado; o legado o deixa vencer.
    @Test
    public void legadoAceitaMercadoSemNome() {
        MercadoDuble semNome = new MercadoDuble(null, PRECO_MENOR, FRETE);
        MercadoDuble disponivel = new MercadoDuble("mercado-b", PRECO_MAIOR, FRETE);

        ResultadoRodada resultado = fecharRodadaCom(semNome, disponivel);

        assertNull(resultado.getMercadoVencedor());
    }

    // ERRADO: o frete faz parte da cotação de cada mercado; o legado só consulta o do vencedor.
    @Test
    public void legadoSoConsultaOFreteDoVencedor() {
        MercadoDuble vencedor = new MercadoDuble("mercado-a", PRECO_MENOR, FRETE);
        MercadoDuble perdedor = new MercadoDuble("mercado-b", PRECO_MAIOR, FRETE);

        fecharRodadaCom(vencedor, perdedor);

        assertEquals(1, vencedor.consultasDeFrete());
        assertEquals(0, perdedor.consultasDeFrete());
    }

    // ERRADO: frete nulo deveria desqualificar o mercado; o legado quebra com NullPointerException.
    @Test
    public void legadoQuebraComFreteNulo() {
        MercadoDuble freteNulo = new MercadoDuble("mercado-a", PRECO_MENOR, FRETE).comFreteNulo();
        MercadoDuble disponivel = new MercadoDuble("mercado-b", PRECO_MAIOR, FRETE);

        assertThrows(NullPointerException.class, () -> fecharRodadaCom(freteNulo, disponivel));
    }

    private static ResultadoRodada fecharRodadaCom(Mercado... mercados) {
        return fecharRodadaCom(Map.of("LEI-0001", 2), mercados);
    }

    private static ResultadoRodada fecharRodadaCom(Map<String, Integer> lista, Mercado... mercados) {
        SistemaCompras sistema = new SistemaCompras(List.of(mercados), new PedidoRepositorioEmMemoria());
        sistema.receberLista("ana", lista);
        return sistema.fecharRodada();
    }
}
