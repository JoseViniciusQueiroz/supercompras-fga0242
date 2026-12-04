package supercompras;

import static org.junit.Assert.assertEquals;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

import org.junit.Test;

public class TotalMercadoTest {

    private static final String SKU = "LEI-0001";
    private static final String FRETE_GRATIS = "0.00";
    // 0,125 é exato em binário: o resultado não depende de imprecisão do double.
    private static final String PRECO_COM_MEIO_CENTAVO = "0.125";

    @Test
    public void totalDoLoteSomaItensEFrete() {
        MercadoDuble mercado = new MercadoDuble("mercado-a", "2.50", "1.00");

        ResultadoRodada resultado = fecharRodadaCom(Map.of("ana", 2), mercado);

        assertValor("6.00", resultado.getTotalLote());
    }

    @Test
    public void legadoEscolheOVencedorSemConsiderarOFrete() {
        MercadoDuble itensBaratosFreteCaro = new MercadoDuble("mercado-a", "2.50", "10.00");
        MercadoDuble itensCarosFreteGratis = new MercadoDuble("mercado-b", "3.00", FRETE_GRATIS);

        ResultadoRodada resultado = fecharRodadaCom(Map.of("ana", 2), itensBaratosFreteCaro, itensCarosFreteGratis);

        assertEquals("mercado-a", resultado.getMercadoVencedor());
        assertValor("15.00", resultado.getTotalLote());
    }

    @Test
    public void legadoArredondaMeioCentavoParaCima() {
        MercadoDuble mercado = new MercadoDuble("mercado-a", PRECO_COM_MEIO_CENTAVO, FRETE_GRATIS);

        ResultadoRodada resultado = fecharRodadaCom(Map.of("ana", 1), mercado);

        assertValor("0.13", resultado.getTotalLote());
    }

    @Test
    public void legadoArredondaPorCompradorEmVezDeArredondarALinhaDoLote() {
        MercadoDuble mercado = new MercadoDuble("mercado-a", PRECO_COM_MEIO_CENTAVO, FRETE_GRATIS);

        ResultadoRodada resultado = fecharRodadaCom(Map.of("ana", 1, "bia", 1), mercado);

        assertValor("0.26", resultado.getTotalLote());
    }

    // compareTo ignora a escala: a escala 2 de todo valor exposto é da RN-09.
    private static void assertValor(String esperado, BigDecimal valor) {
        assertEquals("valor " + valor, 0, new BigDecimal(esperado).compareTo(valor));
    }

    private static ResultadoRodada fecharRodadaCom(Map<String, Integer> quantidadePorComprador, Mercado... mercados) {
        SistemaCompras sistema = new SistemaCompras(List.of(mercados), new PedidoRepositorioEmMemoria());
        quantidadePorComprador.forEach((comprador, quantidade) -> sistema.receberLista(comprador, Map.of(SKU, quantidade)));
        return sistema.fecharRodada();
    }
}
