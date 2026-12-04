package supercompras;

import static org.junit.Assert.assertEquals;

import java.util.List;
import java.util.Map;

import org.junit.Test;

/**
 * Testes de caracterização:
 */
public class ReceberListaCaracterizacaoTest {

    @Test
    public void legadoAceitaIdDeCompradorComLetraMaiuscula() {
        MercadoDuble mercado = new MercadoDuble("mercado-a", "2.50", "1.00");
        SistemaCompras sistema = new SistemaCompras(List.of(mercado), new PedidoRepositorioEmMemoria());

        sistema.receberLista("Ana", Map.of("LEI-0001", 2));
        ResultadoRodada resultado = sistema.fecharRodada();

        assertEquals("Ana", resultado.getPedidos().get(0).getCompradorId());
    }
}