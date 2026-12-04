package supercompras;

import static org.junit.Assert.assertEquals;

import java.util.List;
import java.util.Map;

import org.junit.Test;

import supercompras.MercadoDuble.Metodo;

public class LoteTest {

    private static final String FRETE = "1.00";
    private static final String PRECO_MENOR = "2.50";
    private static final String PRECO_MAIOR = "3.00";

    @Test
    public void somaQuantidadesDoMesmoSkuEntreCompradores() {
        MercadoDuble mercado = new MercadoDuble("mercado-a", PRECO_MENOR, FRETE);
        SistemaCompras sistema = sistemaCom(mercado);

        sistema.receberLista("ana", Map.of("LEI-0001", 2, "ARR-0001", 1));
        sistema.receberLista("bia", Map.of("LEI-0001", 3));
        sistema.fecharRodada();

        assertEquals(Map.of("ARR-0001", 1, "LEI-0001", 5), mercado.lotesCotados().get(0));
    }

    @Test
    public void loteDeUmaUnicaListaTemAsMesmasQuantidadesDaLista() {
        MercadoDuble mercado = new MercadoDuble("mercado-a", PRECO_MENOR, FRETE);
        SistemaCompras sistema = sistemaCom(mercado);

        sistema.receberLista("ana", Map.of("LEI-0001", 4, "CAF-0002", 7));
        sistema.fecharRodada();

        assertEquals(Map.of("LEI-0001", 4, "CAF-0002", 7), mercado.lotesCotados().get(0));
    }

    @Test
    public void todosOsMercadosRecebemOMesmoLote() {
        MercadoDuble mercadoA = new MercadoDuble("mercado-a", PRECO_MENOR, FRETE);
        MercadoDuble mercadoB = new MercadoDuble("mercado-b", PRECO_MAIOR, FRETE);
        SistemaCompras sistema = sistemaCom(mercadoA, mercadoB);

        sistema.receberLista("ana", Map.of("LEI-0001", 2));
        sistema.receberLista("bia", Map.of("LEI-0001", 3));
        sistema.fecharRodada();

        assertEquals(Map.of("LEI-0001", 5), mercadoA.lotesCotados().get(0));
        assertEquals(Map.of("LEI-0001", 5), mercadoB.lotesCotados().get(0));
    }

    @Test
    public void loteEntregueNaCotacaoEImutavel() {
        MercadoDuble mercadoHostil = new MercadoDuble("mercado-a", PRECO_MENOR, FRETE).alterandoOLoteRecebido();
        MercadoDuble mercadoSeguinte = new MercadoDuble("mercado-b", PRECO_MAIOR, FRETE);
        SistemaCompras sistema = sistemaCom(mercadoHostil, mercadoSeguinte);

        sistema.receberLista("ana", Map.of("LEI-0001", 2));
        sistema.fecharRodada();

        assertEquals(List.of(), mercadoHostil.alteracoesPermitidas(Metodo.COTACAO));
        assertEquals(Map.of("LEI-0001", 2), mercadoSeguinte.lotesCotados().get(0));
    }

    @Test
    public void loteEntregueAoFreteEACompraTambemEImutavel() {
        MercadoDuble mercadoHostil = new MercadoDuble("mercado-a", PRECO_MENOR, FRETE).alterandoOLoteRecebido();
        SistemaCompras sistema = sistemaCom(mercadoHostil);

        sistema.receberLista("ana", Map.of("LEI-0001", 2));
        ResultadoRodada resultado = sistema.fecharRodada();

        assertEquals(mercadoHostil.protocolo(), resultado.getProtocolo());
        assertEquals(List.of(), mercadoHostil.alteracoesPermitidas(Metodo.FRETE));
        assertEquals(List.of(), mercadoHostil.alteracoesPermitidas(Metodo.COMPRA));
    }

    @Test
    public void loteRecusaQualquerFormaDeAlteracao() {
        MercadoDuble mercadoHostil = new MercadoDuble("mercado-a", PRECO_MENOR, FRETE)
                .tentandoTodasAsFormasDeAlterarOLote();
        SistemaCompras sistema = sistemaCom(mercadoHostil);

        sistema.receberLista("ana", Map.of("LEI-0001", 2, "ARR-0001", 1));
        sistema.fecharRodada();

        assertEquals(List.of(), mercadoHostil.alteracoesPermitidas(Metodo.COTACAO));
    }

    private static SistemaCompras sistemaCom(Mercado... mercados) {
        return new SistemaCompras(List.of(mercados), new PedidoRepositorioEmMemoria());
    }
}
