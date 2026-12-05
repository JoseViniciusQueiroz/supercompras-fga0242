package supercompras;

import static org.junit.Assert.assertEquals;

import java.util.List;
import java.util.Map;

import org.junit.Test;

public class DesempateTest {

    private static final String FRETE = "1.00";
    private static final String PRECO = "2.50";
    private static final String PRECO_MAIOR = "3.00";

    @Test
    public void menorTotalVenceMesmoComNomeMaior() {
        MercadoDuble barato = new MercadoDuble("mercado-z", PRECO, FRETE);
        MercadoDuble caro = new MercadoDuble("mercado-a", PRECO_MAIOR, FRETE);

        ResultadoRodada resultado = fecharRodadaCom(caro, barato);

        assertEquals("mercado-z", resultado.getMercadoVencedor());
    }

    @Test
    public void empateComOMenorNomeInformadoPrimeiroVenceOMenorNome() {
        MercadoDuble mercadoA = new MercadoDuble("mercado-a", PRECO, FRETE);
        MercadoDuble mercadoB = new MercadoDuble("mercado-b", PRECO, FRETE);

        ResultadoRodada resultado = fecharRodadaCom(mercadoA, mercadoB);

        assertEquals("mercado-a", resultado.getMercadoVencedor());
        assertEquals(mercadoA.protocolo(), resultado.getProtocolo());
    }

    // 1,004 e 1,001 viram 1,00: o empate é no total já arredondado (RN-05).
    @Test
    public void empateEComparadoNoTotalJaArredondado() {
        MercadoDuble mercadoA = new MercadoDuble("mercado-a", "1.004", "0.00");
        MercadoDuble mercadoB = new MercadoDuble("mercado-b", "1.001", "0.00");

        ResultadoRodada resultado = fecharRodadaCom(Map.of("LEI-0001", 1), mercadoA, mercadoB);

        assertEquals("mercado-a", resultado.getMercadoVencedor());
    }

    // ERRADO: a ordem em que os mercados foram informados não importa; vence o menor nome().
    @Test
    public void legadoDesempataPelaOrdemEmQueOsMercadosForamInformados() {
        MercadoDuble mercadoB = new MercadoDuble("mercado-b", PRECO, FRETE);
        MercadoDuble mercadoA = new MercadoDuble("mercado-a", PRECO, FRETE);

        ResultadoRodada resultado = fecharRodadaCom(mercadoB, mercadoA);

        assertEquals("mercado-b", resultado.getMercadoVencedor());
        assertEquals(1, mercadoB.compras());
        assertEquals(0, mercadoA.compras());
    }

    // ERRADO: com três empatados, o legado fica com o primeiro informado, não com o menor nome().
    @Test
    public void legadoComTresEmpatadosVenceOPrimeiroInformado() {
        MercadoDuble mercadoC = new MercadoDuble("mercado-c", PRECO, FRETE);
        MercadoDuble mercadoA = new MercadoDuble("mercado-a", PRECO, FRETE);
        MercadoDuble mercadoB = new MercadoDuble("mercado-b", PRECO, FRETE);

        ResultadoRodada resultado = fecharRodadaCom(mercadoC, mercadoA, mercadoB);

        assertEquals("mercado-c", resultado.getMercadoVencedor());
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
