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

    @Test
    public void ordemEmQueOsMercadosForamInformadosNaoImporta() {
        MercadoDuble mercadoB = new MercadoDuble("mercado-b", PRECO, FRETE);
        MercadoDuble mercadoA = new MercadoDuble("mercado-a", PRECO, FRETE);

        ResultadoRodada resultado = fecharRodadaCom(mercadoB, mercadoA);

        assertEquals("mercado-a", resultado.getMercadoVencedor());
        assertEquals(mercadoA.protocolo(), resultado.getProtocolo());
        assertEquals(1, mercadoA.compras());
        assertEquals(0, mercadoB.compras());
    }

    @Test
    public void comTresEmpatadosVenceOMenorNome() {
        MercadoDuble mercadoC = new MercadoDuble("mercado-c", PRECO, FRETE);
        MercadoDuble mercadoA = new MercadoDuble("mercado-a", PRECO, FRETE);
        MercadoDuble mercadoB = new MercadoDuble("mercado-b", PRECO, FRETE);

        ResultadoRodada resultado = fecharRodadaCom(mercadoC, mercadoA, mercadoB);

        assertEquals("mercado-a", resultado.getMercadoVencedor());
    }

    // Só os empatados no menor total disputam o nome: o "mercado-a", mais caro, fica de fora.
    @Test
    public void desempateSoEntreOsDeMenorTotal() {
        MercadoDuble caroComMenorNome = new MercadoDuble("mercado-a", PRECO_MAIOR, FRETE);
        MercadoDuble mercadoC = new MercadoDuble("mercado-c", PRECO, FRETE);
        MercadoDuble mercadoB = new MercadoDuble("mercado-b", PRECO, FRETE);

        ResultadoRodada resultado = fecharRodadaCom(caroComMenorNome, mercadoC, mercadoB);

        assertEquals("mercado-b", resultado.getMercadoVencedor());
    }

    // 1,001 é menor que 1,004 antes de arredondar, mas os dois totais são 1,00: decide o nome.
    @Test
    public void empateNoTotalArredondadoIgnoraADiferencaAntesDeArredondar() {
        MercadoDuble mercadoB = new MercadoDuble("mercado-b", "1.001", "0.00");
        MercadoDuble mercadoA = new MercadoDuble("mercado-a", "1.004", "0.00");

        ResultadoRodada resultado = fecharRodadaCom(Map.of("LEI-0001", 1), mercadoB, mercadoA);

        assertEquals("mercado-a", resultado.getMercadoVencedor());
    }

    // String.compareTo compara os códigos dos caracteres: 'M' (77) vem antes de 'm' (109).
    @Test
    public void nomeEComparadoComStringCompareToEMaiusculaVemAntes() {
        MercadoDuble minusculo = new MercadoDuble("mercado-a", PRECO, FRETE);
        MercadoDuble maiusculo = new MercadoDuble("Mercado-B", PRECO, FRETE);

        ResultadoRodada resultado = fecharRodadaCom(minusculo, maiusculo);

        assertEquals("Mercado-B", resultado.getMercadoVencedor());
    }

    // String.compareTo não é ordem "natural" de números: "mercado-10" vem antes de "mercado-9".
    @Test
    public void nomeEComparadoCaractereACaractereENaoPeloNumero() {
        MercadoDuble mercado9 = new MercadoDuble("mercado-9", PRECO, FRETE);
        MercadoDuble mercado10 = new MercadoDuble("mercado-10", PRECO, FRETE);

        ResultadoRodada resultado = fecharRodadaCom(mercado9, mercado10);

        assertEquals("mercado-10", resultado.getMercadoVencedor());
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
