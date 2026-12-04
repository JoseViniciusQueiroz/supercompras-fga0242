package supercompras;

import static org.junit.Assert.fail;

import java.util.List;
import java.util.Map;

import org.junit.Before;
import org.junit.Test;

/** RN-01: identificador de comprador no formato [a-z0-9][a-z0-9_.-]{2,29}. */
public class IdentificadorCompradorTest {

    private static final Map<String, Integer> LISTA_VALIDA = Map.of("LEI-0001", 2);

    private SistemaCompras sistema;

    @Before
    public void criaSistema() {
        MercadoDuble mercado = new MercadoDuble("mercado-a", "2.50", "1.00");
        sistema = new SistemaCompras(List.of(mercado), new PedidoRepositorioEmMemoria());
    }

    // ---------- inválidos ----------

    @Test public void rejeitaIdNulo()                     { assertRejeita(null); }
    @Test public void rejeitaIdVazio()                    { assertRejeita(""); }
    @Test public void rejeitaIdComMenosDe3Caracteres()    { assertRejeita("ab"); }
    @Test public void rejeitaIdComMaisDe30Caracteres()    { assertRejeita("a".repeat(31)); }
    @Test public void rejeitaLetraMaiuscula()             { assertRejeita("Ana"); }
    @Test public void rejeitaEspaco()                     { assertRejeita("ana silva"); }
    @Test public void rejeitaAcento()                     { assertRejeita("joão"); }
    @Test public void rejeitaIdComecandoComSublinhado()   { assertRejeita("_ana"); }
    @Test public void rejeitaIdComecandoComHifen()        { assertRejeita("-ana"); }
    @Test public void rejeitaQuebraDeLinhaNoFinal()       { assertRejeita("ana\n"); }
    @Test public void rejeitaDigitosDeOutroAlfabeto()     { assertRejeita("٣٤٥"); }

    // ---------- válidos ----------

    @Test public void aceitaIdSimples()                   { sistema.receberLista("ana", LISTA_VALIDA); }
    @Test public void aceitaIdComTodosOsSimbolos()        { sistema.receberLista("a.b-c_1", LISTA_VALIDA); }
    @Test public void aceitaIdSoComDigitos()              { sistema.receberLista("123", LISTA_VALIDA); }
    @Test public void aceitaIdCom3Caracteres()            { sistema.receberLista("abc", LISTA_VALIDA); }
    @Test public void aceitaIdCom30Caracteres()           { sistema.receberLista("a".repeat(30), LISTA_VALIDA); }

    private void assertRejeita(String id) {
        try {
            sistema.receberLista(id, LISTA_VALIDA);
            fail("deveria rejeitar o identificador");
        } catch (EntradaInvalidaException esperada) {
        }
    }
}