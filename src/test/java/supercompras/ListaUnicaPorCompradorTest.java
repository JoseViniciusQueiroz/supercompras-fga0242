package supercompras;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.fail;

import java.util.List;
import java.util.Map;

import org.junit.Before;
import org.junit.Test;

/** RN-02: cada comprador pode enviar uma única lista por rodada. */
public class ListaUnicaPorCompradorTest {

    private MercadoDuble mercado;
    private SistemaCompras sistema;

    @Before
    public void criaSistema() {
        mercado = new MercadoDuble("mercado-a", "2.50", "1.00");
        sistema = new SistemaCompras(List.of(mercado), new PedidoRepositorioEmMemoria());
    }

    @Test
    public void rejeitaSegundaListaDoMesmoCompradorNaRodada() {
        sistema.receberLista("ana", Map.of("LEI-0001", 2));
        try {
            sistema.receberLista("ana", Map.of("ARR-0001", 5));
            fail("deveria rejeitar a segunda lista");
        } catch (EntradaInvalidaException esperada) {
            // ok
        }
    }

    @Test
    public void segundaListaRejeitadaNaoAlteraAPrimeira() {
        sistema.receberLista("ana", Map.of("LEI-0001", 2));
        try {
            sistema.receberLista("ana", Map.of("ARR-0001", 5));
        } catch (EntradaInvalidaException esperada) {
            // ok
        }
        sistema.fecharRodada();

        assertEquals(Map.of("LEI-0001", 2), mercado.lotesCotados().get(0));
    }

    @Test
    public void compradoresDiferentesPodemEnviarListasNaMesmaRodada() {
        sistema.receberLista("ana", Map.of("LEI-0001", 2));
        sistema.receberLista("bia", Map.of("LEI-0001", 3));
        sistema.fecharRodada();

        assertEquals(Map.of("LEI-0001", 5), mercado.lotesCotados().get(0));
    }

    @Test
    public void mesmoCompradorPodeEnviarNovaListaNaRodadaSeguinte() {
        sistema.receberLista("ana", Map.of("LEI-0001", 2));
        sistema.fecharRodada();

        sistema.receberLista("ana", Map.of("ARR-0001", 1));
        sistema.fecharRodada();

        assertEquals(Map.of("ARR-0001", 1), mercado.lotesCotados().get(1));
    }
}