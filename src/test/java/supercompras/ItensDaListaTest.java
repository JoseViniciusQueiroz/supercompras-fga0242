package supercompras;

import static org.junit.Assert.fail;

import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import org.junit.Before;
import org.junit.Test;

/** RN-02: SKU no formato AAA-9999 (ASCII), quantidade de 1 a 999 e lista de 1 a 20 itens. */
public class ItensDaListaTest {

    private static final String COMPRADOR = "ana";

    private SistemaCompras sistema;

    @Before
    public void criaSistema() {
        MercadoDuble mercado = new MercadoDuble("mercado-a", "2.50", "1.00");
        sistema = new SistemaCompras(List.of(mercado), new PedidoRepositorioEmMemoria());
    }

    // ---------- SKU inválido ----------

    @Test public void rejeitaSkuMinusculo()                { assertRejeita(lista("lei-0001", 1)); }
    @Test public void rejeitaSkuComTresDigitos()           { assertRejeita(lista("LEI-001", 1)); }
    @Test public void rejeitaSkuComCincoDigitos()          { assertRejeita(lista("LEI-00010", 1)); }
    @Test public void rejeitaSkuSemHifen()                 { assertRejeita(lista("LEI0001", 1)); }
    @Test public void rejeitaSkuComSublinhadoNoLugarDoHifen() { assertRejeita(lista("LEI_0001", 1)); }
    @Test public void rejeitaDigitoNoLugarDeLetra()        { assertRejeita(lista("LE1-0001", 1)); }
    @Test public void rejeitaLetraNoLugarDeDigito()        { assertRejeita(lista("LEI-000A", 1)); }
    @Test public void rejeitaEspacoAntesDoSku()            { assertRejeita(lista(" LEI-0001", 1)); }
    @Test public void rejeitaQuebraDeLinhaDepoisDoSku()    { assertRejeita(lista("LEI-0001\n", 1)); }
    @Test public void rejeitaLetraAcentuada()              { assertRejeita(lista("ÁEI-0001", 1)); }
    @Test public void rejeitaDigitosDeOutroAlfabeto()      { assertRejeita(lista("LEI-٠٠٠١", 1)); }
    @Test public void rejeitaSkuNulo()                     { assertRejeita(lista(null, 1)); }

    // ---------- SKU válido ----------

    @Test public void aceitaSkuSimples()                   { aceita(lista("LEI-0001", 1)); }
    @Test public void aceitaSkuNosLimitesDoFormato()       { aceita(lista("ABC-9999", 1)); }

    // ---------- quantidade ----------

    @Test public void rejeitaQuantidadeZero()              { assertRejeita(lista("LEI-0001", 0)); }
    @Test public void rejeitaQuantidadeNegativa()          { assertRejeita(lista("LEI-0001", -1)); }
    @Test public void rejeitaQuantidadeAcimaDe999()        { assertRejeita(lista("LEI-0001", 1000)); }
    @Test public void rejeitaQuantidadeNula()              { assertRejeita(lista("LEI-0001", null)); }
    @Test public void aceitaQuantidadeMinima()             { aceita(lista("LEI-0001", 1)); }
    @Test public void aceitaQuantidadeMaxima()             { aceita(lista("LEI-0001", 999)); }

    // ---------- tamanho da lista ----------

    @Test public void rejeitaListaNula()                   { assertRejeita(null); }
    @Test public void rejeitaListaVazia()                  { assertRejeita(new HashMap<>()); }
    @Test public void rejeitaListaCom21Itens()             { assertRejeita(itens(21)); }
    @Test public void aceitaListaComUmItem()               { aceita(itens(1)); }
    @Test public void aceitaListaCom20Itens()              { aceita(itens(20)); }

    // ---------- auxiliares ----------

    private void assertRejeita(Map<String, Integer> itens) {
        try {
            sistema.receberLista(COMPRADOR, itens);
            fail("deveria rejeitar a lista");
        } catch (EntradaInvalidaException esperada) {
        }
    }

    private void aceita(Map<String, Integer> itens) {
        sistema.receberLista(COMPRADOR, itens);
    }

    /** Lista de um item só. HashMap porque Map.of não aceita chave nem valor nulo. */
    private static Map<String, Integer> lista(String sku, Integer quantidade) {
        Map<String, Integer> itens = new HashMap<>();
        itens.put(sku, quantidade);
        return itens;
    }

    /** Lista com n SKUs válidos e distintos: ABC-0000, ABC-0001, ... */
    private static Map<String, Integer> itens(int n) {
        Map<String, Integer> itens = new HashMap<>();
        for (int i = 0; i < n; i++) {
            itens.put(String.format(Locale.ROOT, "ABC-%04d", i), 1);
        }
        return itens;
    }
}
