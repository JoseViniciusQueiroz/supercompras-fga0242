package supercompras.fracionamento;

import static org.junit.Assert.assertEquals;

import java.math.BigDecimal;

import org.junit.Test;

/**
 * RN-09: todo valor monetário exposto é BigDecimal com escala exatamente 2.
 * RN-05: o arredondamento é HALF_EVEN, aplicado linha a linha.
 *
 * <p>Os valores são construídos a partir de String, e nunca de double: o
 * construtor BigDecimal(double) guardaria o valor binário mais próximo, que
 * não é exatamente 0.125, e o teste deixaria de testar o empate.
 */
public class DinheiroTest {

    @Test
    public void arredondaEmpateParaBaixoQuandoOVizinhoParEhMenor() {
        // 0.125 fica exatamente entre 0.12 e 0.13. HALF_EVEN escolhe o par: 0.12.
        // HALF_UP devolveria 0.13, então este caso separa os dois modos.
        assertEquals(new BigDecimal("0.12"), Dinheiro.arredondar(new BigDecimal("0.125")));
    }

    @Test
    public void arredondaEmpateParaCimaQuandoOVizinhoParEhMaior() {
        // 0.135 fica entre 0.13 e 0.14. O par é 0.14.
        assertEquals(new BigDecimal("0.14"), Dinheiro.arredondar(new BigDecimal("0.135")));
    }

    @Test
    public void arredondaPrecoComMaisDeDuasCasasSemEmpate() {
        // RN-04: o preço do mercado pode ter qualquer número de casas decimais.
        assertEquals(new BigDecimal("1.23"), Dinheiro.arredondar(new BigDecimal("1.2349")));
    }

    @Test
    public void completaAEscalaDeUmValorInteiro() {
        // assertEquals usa BigDecimal.equals, que compara também a escala:
        // 5 não é igual a 5.00. É isso que prova a escala exatamente 2 da RN-09.
        assertEquals(new BigDecimal("5.00"), Dinheiro.arredondar(new BigDecimal("5")));
    }

    @Test
    public void converteReaisParaCentavosEDeVolta() {
        long centavos = Dinheiro.paraCentavos(new BigDecimal("12.34"));

        assertEquals(1234L, centavos);
        assertEquals(new BigDecimal("12.34"), Dinheiro.deCentavos(centavos));
    }

    @Test
    public void converteParaCentavosComHalfEven() {
        assertEquals(1234L, Dinheiro.paraCentavos(new BigDecimal("12.345")));
        assertEquals(1236L, Dinheiro.paraCentavos(new BigDecimal("12.355")));
    }
}
