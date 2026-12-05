package supercompras;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.logging.Handler;
import java.util.logging.Level;
import java.util.logging.LogRecord;
import java.util.logging.Logger;
import java.util.logging.SimpleFormatter;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;

/** RN-02: rejeição registrada em log (WARNING+), em uma linha, sem a entrada bruta. */
public class LogDeRejeicaoTest {

    private static final Map<String, Integer> LISTA_VALIDA = Map.of("LEI-0001", 2);

    private final List<LogRecord> registros = new ArrayList<>();
    private final Handler capturador = new Handler() {
        @Override public void publish(LogRecord registro) { registros.add(registro); }
        @Override public void flush() { }
        @Override public void close() { }
    };
    private SistemaCompras sistema;

    @Before
    public void prendeCapturadorNoLoggerRaiz() {
        Logger.getLogger("").addHandler(capturador);   
        sistema = new SistemaCompras(
                List.of(new MercadoDuble("mercado-a", "2.50", "1.00")),
                new PedidoRepositorioEmMemoria());
    }

    @After
    public void soltaCapturador() {
        Logger.getLogger("").removeHandler(capturador);
    }

    @Test
    public void rejeicaoDeIdRegistraWarning() {
        tentaEnviar("Ana");
        assertTrue("deveria haver um registro WARNING ou superior", existeWarning());
    }

    @Test
    public void logNaoRepeteAEntradaBrutaNemQuebraLinha() {
        tentaEnviar("hacker\nINFO: pagamento aprovado");

        assertTrue(existeWarning());
        for (LogRecord registro : registros) {
            String texto = new SimpleFormatter().formatMessage(registro);
            assertFalse("log não pode repetir a entrada", texto.contains("hacker"));
            assertFalse("log não pode ter quebra de linha", texto.contains("\n") || texto.contains("\r"));
        }
    }

    @Test
    public void mensagemDaExcecaoNaoContemOValorRejeitado() {
        try {
            sistema.receberLista("Ana", LISTA_VALIDA);
            fail("deveria rejeitar");
        } catch (EntradaInvalidaException e) {
            assertFalse(e.getMessage().contains("Ana"));
        }
    }

    @Test
    public void segundaListaDoMesmoCompradorTambemERegistrada() {
        sistema.receberLista("ana", LISTA_VALIDA);
        registros.clear();
        tentaEnviar("ana");
        assertTrue(existeWarning());
    }

    private void tentaEnviar(String id) {
        try {
            sistema.receberLista(id, LISTA_VALIDA);
        } catch (EntradaInvalidaException esperada) {
        }
    }

    private boolean existeWarning() {
        return registros.stream().anyMatch(r -> r.getLevel().intValue() >= Level.WARNING.intValue());
    }
}