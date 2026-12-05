package supercompras;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

/** RN-11: texto externo vai para o log em uma única linha e com tamanho limitado. */
public class LogSeguroTest {

    @Test
    public void trocaQuebraDeLinha() {
        assertEquals("mercado_INFO: falso", LogSeguro.limpar("mercado\nINFO: falso"));
    }

    @Test
    public void trocaRetornoDeCarro() {
        assertEquals("a_b", LogSeguro.limpar("a\rb"));
    }

    @Test
    public void trocaOutrosCaracteresDeControle() {
        assertEquals("a_b_c_d", LogSeguro.limpar("a\tb\u0000c\u0085d"));
    }

    @Test
    public void trocaSeparadoresDeLinhaUnicode() {
        assertEquals("a_b_c", LogSeguro.limpar("a\u2028b\u2029c"));
    }

    @Test
    public void textoComumComAspasESqlNaoMuda() {
        String nome = "Mercado \"Bom Preço\"; DROP TABLE pedido;--";
        assertEquals(nome, LogSeguro.limpar(nome));
    }

    @Test
    public void nuloViraMarcador() {
        assertEquals("<nulo>", LogSeguro.limpar(null));
    }

    @Test
    public void textoMuitoLongoECortado() {
        String limpo = LogSeguro.limpar("a".repeat(5000));
        assertTrue(limpo.length() <= LogSeguro.TAMANHO_MAXIMO + 3);
        assertTrue(limpo.endsWith("..."));
    }

    @Test
    public void resultadoNuncaTemQuebraDeLinha() {
        String limpo = LogSeguro.limpar("x\r\n\u2028\u0085y");
        assertFalse(limpo.contains("\n") || limpo.contains("\r"));
    }
}