package supercompras;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertThrows;

import java.math.BigDecimal;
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

public class CotacaoTest {

    private static final String FRETE = "1.00";
    private static final String PRECO_MENOR = "2.50";
    private static final String PRECO_MAIOR = "3.00";

    private final List<LogRecord> registros = new ArrayList<>();
    private final Handler capturaDeLog = new Handler() {
        @Override
        public void publish(LogRecord registro) {
            registros.add(registro);
        }

        @Override
        public void flush() {
        }

        @Override
        public void close() {
        }
    };

    @Before
    public void anexaCapturaDeLog() {
        Logger.getLogger("").addHandler(capturaDeLog);
    }

    @After
    public void removeCapturaDeLog() {
        Logger.getLogger("").removeHandler(capturaDeLog);
    }

    // falhas nas chamadas

    @Test
    public void mercadoIndisponivelNaCotacaoNaoVence() {
        MercadoDuble indisponivel = new MercadoDuble("mercado-a", PRECO_MENOR, FRETE)
                .falhandoNaCotacaoCom(new MercadoIndisponivelException("fora do ar"));
        MercadoDuble disponivel = new MercadoDuble("mercado-b", PRECO_MAIOR, FRETE);

        ResultadoRodada resultado = fecharRodadaCom(indisponivel, disponivel);

        assertEquals("mercado-b", resultado.getMercadoVencedor());
    }

    @Test
    public void runtimeExceptionNaCotacaoNaoVence() {
        MercadoDuble quebrado = new MercadoDuble("mercado-a", PRECO_MENOR, FRETE)
                .falhandoNaCotacaoCom(new IllegalStateException("bug do mercado"));
        MercadoDuble disponivel = new MercadoDuble("mercado-b", PRECO_MAIOR, FRETE);

        ResultadoRodada resultado = fecharRodadaCom(quebrado, disponivel);

        assertEquals("mercado-b", resultado.getMercadoVencedor());
    }

    @Test
    public void errorNaCotacaoPropaga() {
        MercadoDuble comErro = new MercadoDuble("mercado-a", PRECO_MENOR, FRETE)
                .falhandoNaCotacaoCom(new InternalError("falha simulada da JVM"));
        MercadoDuble disponivel = new MercadoDuble("mercado-b", PRECO_MAIOR, FRETE);

        assertThrows(InternalError.class, () -> fecharRodadaCom(comErro, disponivel));
    }

    @Test
    public void mercadoIndisponivelNoFreteDesqualifica() {
        MercadoDuble indisponivel = new MercadoDuble("mercado-a", PRECO_MENOR, FRETE)
                .falhandoNoFreteCom(new MercadoIndisponivelException("fora do ar"));
        MercadoDuble disponivel = new MercadoDuble("mercado-b", PRECO_MAIOR, FRETE);

        ResultadoRodada resultado = fecharRodadaCom(indisponivel, disponivel);

        assertEquals("mercado-b", resultado.getMercadoVencedor());
        assertEquals(0, indisponivel.compras());
    }

    @Test
    public void runtimeExceptionNoFreteDesqualifica() {
        MercadoDuble quebrado = new MercadoDuble("mercado-a", PRECO_MENOR, FRETE)
                .falhandoNoFreteCom(new IllegalStateException("bug do mercado"));
        MercadoDuble disponivel = new MercadoDuble("mercado-b", PRECO_MAIOR, FRETE);

        ResultadoRodada resultado = fecharRodadaCom(quebrado, disponivel);

        assertEquals("mercado-b", resultado.getMercadoVencedor());
        assertEquals(0, quebrado.compras());
    }

    @Test
    public void errorNoFretePropaga() {
        MercadoDuble comErro = new MercadoDuble("mercado-a", PRECO_MENOR, FRETE)
                .falhandoNoFreteCom(new InternalError("falha simulada da JVM"));
        MercadoDuble disponivel = new MercadoDuble("mercado-b", PRECO_MAIOR, FRETE);

        assertThrows(InternalError.class, () -> fecharRodadaCom(comErro, disponivel));
    }

    @Test
    public void freteDeCadaMercadoEConsultadoUmaVez() {
        MercadoDuble vencedor = new MercadoDuble("mercado-a", PRECO_MENOR, FRETE);
        MercadoDuble perdedor = new MercadoDuble("mercado-b", PRECO_MAIOR, FRETE);

        fecharRodadaCom(vencedor, perdedor);

        assertEquals(1, vencedor.consultasDeFrete());
        assertEquals(1, perdedor.consultasDeFrete());
    }

    // nome 

    @Test
    public void mercadoSemNomeEDesqualificado() {
        MercadoDuble semNome = new MercadoDuble(null, PRECO_MENOR, FRETE);
        MercadoDuble disponivel = new MercadoDuble("mercado-b", PRECO_MAIOR, FRETE);

        ResultadoRodada resultado = fecharRodadaCom(semNome, disponivel);

        assertEquals("mercado-b", resultado.getMercadoVencedor());
        assertEquals(0, semNome.compras());
    }

    @Test
    public void mercadoComNomeEmBrancoEDesqualificado() {
        MercadoDuble nomeEmBranco = new MercadoDuble(" \t ", PRECO_MENOR, FRETE);
        MercadoDuble disponivel = new MercadoDuble("mercado-b", PRECO_MAIOR, FRETE);

        ResultadoRodada resultado = fecharRodadaCom(nomeEmBranco, disponivel);

        assertEquals("mercado-b", resultado.getMercadoVencedor());
        assertEquals(0, nomeEmBranco.compras());
    }

    // preços 

    @Test
    public void cotacaoNulaNaoVence() {
        MercadoDuble semCotacao = new MercadoDuble("mercado-a", PRECO_MENOR, FRETE).devolvendoCotacaoNula();
        MercadoDuble disponivel = new MercadoDuble("mercado-b", PRECO_MAIOR, FRETE);

        ResultadoRodada resultado = fecharRodadaCom(semCotacao, disponivel);

        assertEquals("mercado-b", resultado.getMercadoVencedor());
    }

    @Test
    public void mercadoSemPrecoParaUmSkuDoLoteEDesqualificado() {
        MercadoDuble incompleto = new MercadoDuble("mercado-a", PRECO_MENOR, FRETE).semPrecoPara("ARR-0001");
        MercadoDuble completo = new MercadoDuble("mercado-b", PRECO_MAIOR, FRETE);

        ResultadoRodada resultado = fecharRodadaCom(Map.of("LEI-0001", 2, "ARR-0001", 1), incompleto, completo);

        assertEquals("mercado-b", resultado.getMercadoVencedor());
        assertEquals(0, incompleto.compras());
    }

    @Test
    public void precoZeroDesqualifica() {
        MercadoDuble precoZero = new MercadoDuble("mercado-a", "0.00", FRETE);
        MercadoDuble disponivel = new MercadoDuble("mercado-b", PRECO_MAIOR, FRETE);

        ResultadoRodada resultado = fecharRodadaCom(precoZero, disponivel);

        assertEquals("mercado-b", resultado.getMercadoVencedor());
    }

    @Test
    public void precoAbaixoDeUmCentavoDesqualifica() {
        MercadoDuble precoQuaseUmCentavo = new MercadoDuble("mercado-a", "0.009", FRETE);
        MercadoDuble disponivel = new MercadoDuble("mercado-b", PRECO_MAIOR, FRETE);

        ResultadoRodada resultado = fecharRodadaCom(precoQuaseUmCentavo, disponivel);

        assertEquals("mercado-b", resultado.getMercadoVencedor());
    }

    @Test
    public void precoNegativoDesqualifica() {
        MercadoDuble precoNegativo = new MercadoDuble("mercado-a", "-2.50", FRETE);
        MercadoDuble disponivel = new MercadoDuble("mercado-b", PRECO_MAIOR, FRETE);

        ResultadoRodada resultado = fecharRodadaCom(precoNegativo, disponivel);

        assertEquals("mercado-b", resultado.getMercadoVencedor());
    }

    @Test
    public void precoDeUmCentavoEValido() {
        MercadoDuble umCentavo = new MercadoDuble("mercado-a", "0.01", FRETE);
        MercadoDuble disponivel = new MercadoDuble("mercado-b", PRECO_MAIOR, FRETE);

        ResultadoRodada resultado = fecharRodadaCom(umCentavo, disponivel);

        assertEquals("mercado-a", resultado.getMercadoVencedor());
    }

    @Test
    public void precoParaSkuForaDoLoteEIgnorado() {
        MercadoDuble comExtra = new MercadoDuble("mercado-a", PRECO_MENOR, FRETE).comPrecoExtraPara("CAF-0002");
        MercadoDuble disponivel = new MercadoDuble("mercado-b", PRECO_MAIOR, FRETE);

        ResultadoRodada resultado = fecharRodadaCom(comExtra, disponivel);

        assertEquals("mercado-a", resultado.getMercadoVencedor());
    }

    @Test
    public void precosValemNoInstanteEmQueOMercadoOsDevolve() {
        MercadoDuble hostil = new MercadoDuble("mercado-a", PRECO_MENOR, FRETE)
                .alterandoOsPrecosDepoisDeCotar("9.99");

        ResultadoRodada resultado = fecharRodadaCom(hostil);

        BigDecimal valorDoLeite = resultado.getPedidos().get(0).getValoresPorSku().get("LEI-0001");
        assertEquals(0, new BigDecimal("5.00").compareTo(valorDoLeite));
    }

    // frete

    @Test
    public void freteNuloDesqualifica() {
        MercadoDuble freteNulo = new MercadoDuble("mercado-a", PRECO_MENOR, FRETE).comFreteNulo();
        MercadoDuble disponivel = new MercadoDuble("mercado-b", PRECO_MAIOR, FRETE);

        ResultadoRodada resultado = fecharRodadaCom(freteNulo, disponivel);

        assertEquals("mercado-b", resultado.getMercadoVencedor());
        assertEquals(0, freteNulo.compras());
    }

    @Test
    public void freteNegativoDesqualifica() {
        MercadoDuble freteNegativo = new MercadoDuble("mercado-a", PRECO_MENOR, "-0.01");
        MercadoDuble disponivel = new MercadoDuble("mercado-b", PRECO_MAIOR, FRETE);

        ResultadoRodada resultado = fecharRodadaCom(freteNegativo, disponivel);

        assertEquals("mercado-b", resultado.getMercadoVencedor());
        assertEquals(0, freteNegativo.compras());
    }

    @Test
    public void freteZeroEValido() {
        MercadoDuble freteGratis = new MercadoDuble("mercado-a", PRECO_MENOR, "0.00");
        MercadoDuble disponivel = new MercadoDuble("mercado-b", PRECO_MAIOR, FRETE);

        ResultadoRodada resultado = fecharRodadaCom(freteGratis, disponivel);

        assertEquals("mercado-a", resultado.getMercadoVencedor());
    }

    // log

    @Test
    public void desqualificacaoERegistradaEmLogEmUmaLinha() {
        MercadoDuble indisponivel = new MercadoDuble("mercado-a", PRECO_MENOR, FRETE)
                .falhandoNaCotacaoCom(new MercadoIndisponivelException("fora do ar"));
        MercadoDuble disponivel = new MercadoDuble("mercado-b", PRECO_MAIOR, FRETE);

        fecharRodadaCom(indisponivel, disponivel);

        assertFalse("a desqualificação deveria ser registrada em log", registros.isEmpty());
        for (LogRecord registro : registros) {
            String mensagem = new SimpleFormatter().formatMessage(registro);
            assertFalse("log em mais de uma linha: " + mensagem, mensagem.contains("\n") || mensagem.contains("\r"));
        }
    }

    private static ResultadoRodada fecharRodadaCom(Mercado... mercados) {
        return fecharRodadaCom(Map.of("LEI-0001", 2), mercados);
    }

    private static ResultadoRodada fecharRodadaCom(Map<String, Integer> lista, Mercado... mercados) {
        SistemaCompras sistema = new SistemaCompras(List.of(mercados), new PedidoRepositorioEmMemoria());
        sistema.receberLista("ana", lista);
        return sistema.fecharRodada();
    }
}
