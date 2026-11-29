package supercompras;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;

import java.util.List;
import java.util.Map;

import org.junit.Test;

/**
 * Testes de CARACTERIZAÇÃO: registram o que o legado faz HOJE ao montar o lote,
 * para proteger a refatoração. Devem passar no código legado.
 */
public class LoteCaracterizacaoTest {

    @Test
    public void somaQuantidadesDoMesmoSkuEntreCompradores() {
        MercadoDuble mercado = new MercadoDuble("mercado-a", "2.50", "1.00");
        SistemaCompras sistema = new SistemaCompras(List.of(mercado), new PedidoRepositorioEmMemoria());

        sistema.receberLista("ana", Map.of("LEI-0001", 2, "ARR-0001", 1));
        sistema.receberLista("bia", Map.of("LEI-0001", 3));
        sistema.fecharRodada();

        assertEquals(Map.of("ARR-0001", 1, "LEI-0001", 5), mercado.lotesCotados().get(0));
    }

    @Test
    public void loteDeUmaUnicaListaTemAsMesmasQuantidadesDaLista() {
        MercadoDuble mercado = new MercadoDuble("mercado-a", "2.50", "1.00");
        SistemaCompras sistema = new SistemaCompras(List.of(mercado), new PedidoRepositorioEmMemoria());

        sistema.receberLista("ana", Map.of("LEI-0001", 4, "CAF-0002", 7));
        sistema.fecharRodada();

        assertEquals(Map.of("LEI-0001", 4, "CAF-0002", 7), mercado.lotesCotados().get(0));
    }

    @Test
    public void todosOsMercadosRecebemOMesmoLote() {
        MercadoDuble mercadoA = new MercadoDuble("mercado-a", "2.50", "1.00");
        MercadoDuble mercadoB = new MercadoDuble("mercado-b", "3.00", "1.00");
        SistemaCompras sistema = new SistemaCompras(List.of(mercadoA, mercadoB), new PedidoRepositorioEmMemoria());

        sistema.receberLista("ana", Map.of("LEI-0001", 2));
        sistema.receberLista("bia", Map.of("LEI-0001", 3));
        sistema.fecharRodada();

        assertEquals(Map.of("LEI-0001", 5), mercadoA.lotesCotados().get(0));
        assertEquals(Map.of("LEI-0001", 5), mercadoB.lotesCotados().get(0));
    }

    /**
     * Comportamento ERRADO do legado: o lote é entregue mutável, então um mercado consegue
     * alterá-lo e a alteração chega ao próximo mercado. Será corrigido pela RN-03.
     */
    @Test
    public void legadoPermiteQueMercadoAltereOLote() {
        MercadoDuble mercadoHostil = new MercadoDuble("mercado-a", "2.50", "1.00").alterandoOLoteRecebido();
        MercadoDuble mercadoSeguinte = new MercadoDuble("mercado-b", "3.00", "1.00");
        SistemaCompras sistema = new SistemaCompras(List.of(mercadoHostil, mercadoSeguinte),
                new PedidoRepositorioEmMemoria());

        sistema.receberLista("ana", Map.of("LEI-0001", 2));
        sistema.fecharRodada();

        assertFalse(mercadoHostil.alteracaoDoLoteFoiBloqueada());
        assertEquals(Map.of("LEI-0001", 2, MercadoDuble.SKU_INSERIDO, 1), mercadoSeguinte.lotesCotados().get(0));
    }
}
