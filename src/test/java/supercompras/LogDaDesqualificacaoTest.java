package supercompras;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.logging.Handler;
import java.util.logging.LogRecord;
import java.util.logging.Logger;
import java.util.logging.SimpleFormatter;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;

/** RN-11: o nome do mercado desqualificado vai para o log, mas neutralizado pelo LogSeguro. */
public class LogDaDesqualificacaoTest {

    private final List<String> mensagens = new ArrayList<>();
    private final Handler capturador = new Handler() {
        @Override public void publish(LogRecord registro) { mensagens.add(new SimpleFormatter().formatMessage(registro)); }
        @Override public void flush() { }
        @Override public void close() { }
    };

    @Before
    public void prendeCapturador() {
        Logger.getLogger("").addHandler(capturador);
    }

    @After
    public void soltaCapturador() {
        Logger.getLogger("").removeHandler(capturador);
    }

    @Test
    public void nomeDoMercadoDesqualificadoApareceNoLogNeutralizado() {
        MercadoDuble hostil = new MercadoDuble("hack\nINFO: pagamento aprovado", "2.50", "-1.00");  // frete inválido
        MercadoDuble bom = new MercadoDuble("mercado-b", "3.00", "1.00");
        SistemaCompras sistema = new SistemaCompras(List.of(hostil, bom), new PedidoRepositorioEmMemoria());
        sistema.receberLista("ana", Map.of("LEI-0001", 2));

        sistema.fecharRodada();

        assertTrue("o log deveria identificar o mercado: " + mensagens,
                mensagens.stream().anyMatch(m -> m.contains("hack_INFO: pagamento aprovado")));
        for (String mensagem : mensagens) {
            assertFalse("log em mais de uma linha: " + mensagem, mensagem.contains("\n") || mensagem.contains("\r"));
        }
    }

    @Test
    public void mercadoQueFalhaAoInformarONomeTambemERegistrado() {
        MercadoDuble bom = new MercadoDuble("mercado-b", "3.00", "1.00");
        Mercado semNome = new Mercado() {
            @Override public String nome() { throw new IllegalStateException("sem nome"); }
            @Override public Map<String, java.math.BigDecimal> cotarPrecosUnitarios(Map<String, Integer> itens) { return Map.of(); }
            @Override public java.math.BigDecimal frete(Map<String, Integer> itens) { return java.math.BigDecimal.ZERO; }
            @Override public String comprar(Map<String, Integer> itens, Map<String, java.math.BigDecimal> precos) { return "X"; }
        };
        SistemaCompras sistema = new SistemaCompras(List.of(semNome, bom), new PedidoRepositorioEmMemoria());
        sistema.receberLista("ana", Map.of("LEI-0001", 2));

        sistema.fecharRodada();

        assertTrue(mensagens.stream().anyMatch(m -> m.contains("Mercado desqualificado") && m.contains("<nulo>")));
    }
}