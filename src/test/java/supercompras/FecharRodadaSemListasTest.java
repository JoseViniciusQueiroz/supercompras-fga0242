package supercompras;

import java.util.List;
import java.util.Map;

import org.junit.Before;
import org.junit.Test;

/** RN-10: fechar a rodada sem listas pendentes lança IllegalStateException. */
public class FecharRodadaSemListasTest {

    private SistemaCompras sistema;

    @Before
    public void criaSistema() {
        MercadoDuble mercado = new MercadoDuble("mercado-a", "2.50", "1.00");
        sistema = new SistemaCompras(List.of(mercado), new PedidoRepositorioEmMemoria());
    }

    @Test(expected = IllegalStateException.class)
    public void semNenhumaListaLancaIllegalState() {
        sistema.fecharRodada();
    }

    @Test(expected = IllegalStateException.class)
    public void logoAposRodadaBemSucedidaLancaIllegalState() {
        sistema.receberLista("ana", Map.of("LEI-0001", 2));
        sistema.fecharRodada();

        sistema.fecharRodada();  
    }

    @Test(expected = IllegalStateException.class)
    public void listaRejeitadaNaoContaComoPendente() {
        try {
            sistema.receberLista("Ana", Map.of("LEI-0001", 2));
        } catch (EntradaInvalidaException esperada) {
            // ok
        }
        sistema.fecharRodada();   
    }
}