package supercompras;

import java.util.HashMap;
import java.util.Map;
import java.util.regex.Pattern;

/**
 * RN-02: copia e valida a lista de compras. O mapa recebido não é confiável: pode ser
 * alterado depois, mentir, falhar no meio da leitura ou nunca terminar.
 */
final class ValidadorItens {

    static final int MAX_ITENS = 20;
    static final int QUANTIDADE_MINIMA = 1;
    static final int QUANTIDADE_MAXIMA = 999;
    private static final Pattern FORMATO_SKU = Pattern.compile("[A-Z]{3}-[0-9]{4}");

    private static final String MSG_LISTA_AUSENTE = "Lista de compras ausente";
    private static final String MSG_TAMANHO_INVALIDO = "Lista com número de itens fora do permitido";
    private static final String MSG_LISTA_ILEGIVEL = "Lista de compras ilegível";
    private static final String MSG_SKU_INVALIDO = "SKU em formato inválido";
    private static final String MSG_QUANTIDADE_INVALIDA = "Quantidade fora do permitido";

    private ValidadorItens() {
    }

    /** Devolve uma cópia imutável e validada da lista, ou lança EntradaInvalidaException. */
    static Map<String, Integer> copiarEValidar(Map<String, Integer> itens) {
        if (itens == null) {
            throw new EntradaInvalidaException(MSG_LISTA_AUSENTE);
        }
        Map<String, Integer> copia = copiarAteOLimite(itens);
        if (copia.isEmpty()) {
            throw new EntradaInvalidaException(MSG_TAMANHO_INVALIDO);
        }
        return Map.copyOf(copia);
    }

    /**
     * Lê o mapa recebido uma única vez, no máximo MAX_ITENS entradas, validando cada uma.
     * Se o próprio mapa falhar durante a leitura, a lista é tratada como inválida.
     */
    private static Map<String, Integer> copiarAteOLimite(Map<String, Integer> itens) {
        Map<String, Integer> copia = new HashMap<>();
        int entradasLidas = 0;
        try {
            for (Map.Entry<String, Integer> entrada : itens.entrySet()) {
                entradasLidas++;
                if (entradasLidas > MAX_ITENS) {
                    throw new EntradaInvalidaException(MSG_TAMANHO_INVALIDO);
                }
                String sku = entrada.getKey();
                Integer quantidade = entrada.getValue();
                validarSku(sku);
                validarQuantidade(quantidade);
                copia.put(sku, quantidade);
            }
        } catch (EntradaInvalidaException e) {
            throw e;
        } catch (RuntimeException e) {
            throw new EntradaInvalidaException(MSG_LISTA_ILEGIVEL);
        }
        return copia;
    }

    private static void validarSku(String sku) {
        if (sku == null || !FORMATO_SKU.matcher(sku).matches()) {
            throw new EntradaInvalidaException(MSG_SKU_INVALIDO);
        }
    }

    private static void validarQuantidade(Integer quantidade) {
        if (quantidade == null || quantidade < QUANTIDADE_MINIMA || quantidade > QUANTIDADE_MAXIMA) {
            throw new EntradaInvalidaException(MSG_QUANTIDADE_INVALIDA);
        }
    }
}
