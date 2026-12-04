package supercompras;

import static org.junit.Assert.fail;

import java.util.List;

import org.junit.Before;
import org.junit.Test;

/**
 * Caracterização: registra o que o legado faz HOJE com uma lista nula.
 * Será apagado na RN-02, quando a lista nula passar a ser rejeitada.
 */
public class ListaNulaCaracterizacaoTest {

    private SistemaCompras sistema;

    @Before
    public void criaSistema() {
        MercadoDuble mercado = new MercadoDuble("mercado-a", "2.50", "1.00");
        sistema = new SistemaCompras(List.of(mercado), new PedidoRepositorioEmMemoria());
    }

    @Test
    public void legadoIgnoraListaNulaSemReclamar() {
        sistema.receberLista("ana", null);

        try {
            sistema.fecharRodada();
            fail("A lista nula não deveria ter ficado pendente");
        } catch (IllegalStateException esperada) {
            // nada ficou guardado: a lista foi ignorada
        }
    }
}
