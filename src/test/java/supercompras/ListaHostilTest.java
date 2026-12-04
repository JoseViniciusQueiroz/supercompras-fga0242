package supercompras;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

import java.util.AbstractMap;
import java.util.AbstractSet;
import java.util.ArrayList;
import java.util.Collections;
import java.util.ConcurrentModificationException;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.logging.Handler;
import java.util.logging.Level;
import java.util.logging.LogRecord;
import java.util.logging.Logger;
import java.util.logging.SimpleFormatter;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;

/**
 * RN-02: a lista rejeitada não deixa rastro, e o mapa recebido não é confiável
 * (pode ser alterado depois, mentir, falhar no meio da leitura ou nunca terminar).
 */
public class ListaHostilTest {

    private static final String COMPRADOR = "ana";
    private static final String SKU_VALIDO = "LEI-0001";
    private static final String SKU_INVALIDO = "lei-0001";

    private final List<LogRecord> registros = new ArrayList<>();
    private final Handler capturador = new Handler() {
        @Override public void publish(LogRecord registro) { registros.add(registro); }
        @Override public void flush() { }
        @Override public void close() { }
    };
    private MercadoDuble mercado;
    private SistemaCompras sistema;

    @Before
    public void criaSistemaEPrendeCapturador() {
        Logger.getLogger("").addHandler(capturador);
        mercado = new MercadoDuble("mercado-a", "2.50", "1.00");
        sistema = new SistemaCompras(List.of(mercado), new PedidoRepositorioEmMemoria());
    }

    @After
    public void soltaCapturador() {
        Logger.getLogger("").removeHandler(capturador);
    }

    // ---------- rejeição sem rastro ----------

    @Test
    public void listaRejeitadaPorItemDeixaIdLivre() {
        assertRejeita(lista(SKU_INVALIDO, 1));

        sistema.receberLista(COMPRADOR, lista(SKU_VALIDO, 1));
    }

    @Test
    public void listaRejeitadaPorItemNaoFicaPendente() {
        assertRejeita(lista(SKU_INVALIDO, 1));

        try {
            sistema.fecharRodada();
            fail("a lista rejeitada não poderia ter ficado pendente");
        } catch (IllegalStateException esperada) {
        }
    }

    @Test
    public void mensagemNaoContemOSkuRejeitado() {
        try {
            sistema.receberLista(COMPRADOR, lista(SKU_INVALIDO, 1));
            fail("deveria rejeitar a lista");
        } catch (EntradaInvalidaException e) {
            assertFalse(e.getMessage().contains(SKU_INVALIDO));
        }
    }

    @Test
    public void logDaRejeicaoNaoContemOSkuNemQuebraLinha() {
        assertRejeita(lista("HACK\nINFO: falso", 1));

        assertTrue("deveria haver um registro WARNING ou superior", existeWarning());
        for (LogRecord registro : registros) {
            String texto = new SimpleFormatter().formatMessage(registro);
            assertFalse("log não pode repetir o SKU", texto.contains("HACK"));
            assertFalse("log não pode ter quebra de linha", texto.contains("\n") || texto.contains("\r"));
        }
    }

    // ---------- o mapa recebido não é confiável ----------

    @Test
    public void alterarOMapaDepoisDeEnviarNaoMudaOLote() {
        Map<String, Integer> itens = lista(SKU_VALIDO, 2);
        sistema.receberLista(COMPRADOR, itens);

        itens.put(SKU_VALIDO, 999);
        itens.put("ARR-0001", 5);
        sistema.fecharRodada();

        assertEquals(Map.of(SKU_VALIDO, 2), mercado.lotesCotados().get(0));
    }

    @Test
    public void mapaQueMenteNoGetNaoEngana() {
        Map<String, Integer> mentiroso = new HashMap<String, Integer>(Map.of(SKU_VALIDO, 2)) {
            @Override
            public Integer get(Object chave) {
                return 5000;
            }
        };

        sistema.receberLista(COMPRADOR, mentiroso);
        sistema.fecharRodada();

        assertEquals(Map.of(SKU_VALIDO, 2), mercado.lotesCotados().get(0));
    }

    @Test
    public void entradaQueMudaOValorACadaLeituraGuardaOValorValidado() {
        sistema.receberLista(COMPRADOR, mapaComValorQueMuda(SKU_VALIDO, 1, 5000));
        sistema.fecharRodada();

        assertEquals(Map.of(SKU_VALIDO, 1), mercado.lotesCotados().get(0));
    }

    @Test
    public void mapaQueFalhaNoMeioDaLeituraERejeitado() {
        assertRejeita(mapaQueDiz1ItemMasIteraCom(new Iterator<Map.Entry<String, Integer>>() {
            @Override
            public boolean hasNext() {
                return true;
            }

            @Override
            public Map.Entry<String, Integer> next() {
                throw new ConcurrentModificationException();
            }
        }));
    }

    @Test(timeout = 2000)
    public void mapaInfinitoERejeitadoRapidamente() {
        assertRejeita(mapaQueDiz1ItemMasIteraCom(new Iterator<Map.Entry<String, Integer>>() {
            private int gerados;

            @Override
            public boolean hasNext() {
                return true;
            }

            @Override
            public Map.Entry<String, Integer> next() {
                String sku = String.format(Locale.ROOT, "ABC-%04d", gerados++ % 10_000);
                return new AbstractMap.SimpleImmutableEntry<>(sku, 1);
            }
        }));
    }

    @Test(timeout = 2000)
    public void mapaInfinitoQueRepeteOMesmoSkuERejeitadoRapidamente() {
        assertRejeita(mapaQueDiz1ItemMasIteraCom(new Iterator<Map.Entry<String, Integer>>() {
            @Override
            public boolean hasNext() {
                return true;
            }

            @Override
            public Map.Entry<String, Integer> next() {
                return new AbstractMap.SimpleImmutableEntry<>(SKU_VALIDO, 1);
            }
        }));
    }

    // ---------- auxiliares ----------

    private void assertRejeita(Map<String, Integer> itens) {
        try {
            sistema.receberLista(COMPRADOR, itens);
            fail("deveria rejeitar a lista");
        } catch (EntradaInvalidaException esperada) {
        }
    }

    private boolean existeWarning() {
        return registros.stream().anyMatch(r -> r.getLevel().intValue() >= Level.WARNING.intValue());
    }

    private static Map<String, Integer> lista(String sku, Integer quantidade) {
        Map<String, Integer> itens = new HashMap<>();
        itens.put(sku, quantidade);
        return itens;
    }

    /** Uma entrada só, cujo getValue() devolve "primeira" na 1ª leitura e "depois" nas seguintes. */
    private static Map<String, Integer> mapaComValorQueMuda(String sku, int primeira, int depois) {
        Map.Entry<String, Integer> entrada = new Map.Entry<String, Integer>() {
            private int leituras;

            @Override
            public String getKey() {
                return sku;
            }

            @Override
            public Integer getValue() {
                return leituras++ == 0 ? primeira : depois;
            }

            @Override
            public Integer setValue(Integer valor) {
                throw new UnsupportedOperationException();
            }
        };
        return new AbstractMap<String, Integer>() {
            @Override
            public Set<Map.Entry<String, Integer>> entrySet() {
                return Collections.singleton(entrada);
            }
        };
    }

    /** Mapa cujo size() diz 1, mas cujas entradas vêm do iterador dado (que pode mentir). */
    private static Map<String, Integer> mapaQueDiz1ItemMasIteraCom(Iterator<Map.Entry<String, Integer>> iterador) {
        return new AbstractMap<String, Integer>() {
            @Override
            public Set<Map.Entry<String, Integer>> entrySet() {
                return new AbstractSet<Map.Entry<String, Integer>>() {
                    @Override
                    public int size() {
                        return 1;
                    }

                    @Override
                    public Iterator<Map.Entry<String, Integer>> iterator() {
                        return iterador;
                    }
                };
            }
        };
    }
}
