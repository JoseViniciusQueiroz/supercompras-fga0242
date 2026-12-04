package supercompras;

import static org.junit.Assert.assertEquals;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

import org.junit.Test;

public class TotalMercadoTest {

    private static final String SKU = "LEI-0001";
    private static final String OUTRO_SKU = "ARR-0001";
    private static final String FRETE_GRATIS = "0.00";
    // 0,125 é exato em binário: o resultado não depende de imprecisão do double.
    private static final String PRECO_COM_MEIO_CENTAVO = "0.125";

    @Test
    public void totalDoLoteSomaItensEFrete() {
        MercadoDuble mercado = new MercadoDuble("mercado-a", "2.50", "1.00");

        ResultadoRodada resultado = fecharRodadaCom(Map.of("ana", 2), mercado);

        assertValor("6.00", resultado.getTotalLote());
    }

    // escolha do vencedor

    @Test
    public void freteEntraNoTotalParaEscolherOVencedor() {
        MercadoDuble itensBaratosFreteCaro = new MercadoDuble("mercado-a", "2.50", "10.00");
        MercadoDuble itensCarosFreteGratis = new MercadoDuble("mercado-b", "3.00", FRETE_GRATIS);

        ResultadoRodada resultado = fecharRodadaCom(Map.of("ana", 2), itensBaratosFreteCaro, itensCarosFreteGratis);

        assertEquals("mercado-b", resultado.getMercadoVencedor());
        assertValor("6.00", resultado.getTotalLote());
    }

    // arredondamento HALF_EVEN

    @Test
    public void meioCentavoArredondaParaBaixoQuandoOVizinhoPorBaixoEPar() {
        MercadoDuble mercado = new MercadoDuble("mercado-a", PRECO_COM_MEIO_CENTAVO, FRETE_GRATIS);

        ResultadoRodada resultado = fecharRodadaCom(Map.of("ana", 1), mercado);

        assertValor("0.12", resultado.getTotalLote());
    }

    // 1,015 não é exato em double (vira 1,01499...): o cálculo tem que ser feito em BigDecimal.
    @Test
    public void meioCentavoArredondaParaCimaQuandoOVizinhoPorCimaEPar() {
        MercadoDuble mercado = new MercadoDuble("mercado-a", "1.015", FRETE_GRATIS);

        ResultadoRodada resultado = fecharRodadaCom(Map.of("ana", 1), mercado);

        assertValor("1.02", resultado.getTotalLote());
    }

    @Test
    public void freteTambemEArredondado() {
        MercadoDuble mercado = new MercadoDuble("mercado-a", "1.00", PRECO_COM_MEIO_CENTAVO);

        ResultadoRodada resultado = fecharRodadaCom(Map.of("ana", 1), mercado);

        assertValor("1.12", resultado.getTotalLote());
    }

    // arredondamento linha a linha

    @Test
    public void precoEMultiplicadoPelaQuantidadeAntesDeArredondar() {
        MercadoDuble mercado = new MercadoDuble("mercado-a", "1.995", FRETE_GRATIS);

        ResultadoRodada resultado = fecharRodadaCom(Map.of("ana", 3), mercado);

        assertValor("5.98", resultado.getTotalLote());
    }

    @Test
    public void arredondaALinhaDoLoteENaoAParteDeCadaComprador() {
        MercadoDuble mercado = new MercadoDuble("mercado-a", PRECO_COM_MEIO_CENTAVO, FRETE_GRATIS);

        ResultadoRodada resultado = fecharRodadaCom(Map.of("ana", 1, "bia", 1), mercado);

        assertValor("0.25", resultado.getTotalLote());
    }

    @Test
    public void arredondaCadaSkuSeparadoENaoASoma() {
        MercadoDuble mercado = new MercadoDuble("mercado-a", PRECO_COM_MEIO_CENTAVO, FRETE_GRATIS);
        SistemaCompras sistema = new SistemaCompras(List.of(mercado), new PedidoRepositorioEmMemoria());
        sistema.receberLista("ana", Map.of(SKU, 1, OUTRO_SKU, 1));

        ResultadoRodada resultado = sistema.fecharRodada();

        assertValor("0.24", resultado.getTotalLote());
    }

    // Compara sem a escala: a escala 2 de todo valor exposto é da RN-09.
    private static void assertValor(String esperado, BigDecimal valor) {
        assertEquals(new BigDecimal(esperado).stripTrailingZeros(), valor.stripTrailingZeros());
    }

    private static ResultadoRodada fecharRodadaCom(Map<String, Integer> quantidadePorComprador, Mercado... mercados) {
        SistemaCompras sistema = new SistemaCompras(List.of(mercados), new PedidoRepositorioEmMemoria());
        quantidadePorComprador.forEach((comprador, quantidade) -> sistema.receberLista(comprador, Map.of(SKU, quantidade)));
        return sistema.fecharRodada();
    }
}
