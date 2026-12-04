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

    private ValidadorItens() {
    }

    /** Devolve uma cópia imutável e validada da lista, ou lança EntradaInvalidaException. */
    static Map<String, Integer> copiarEValidar(Map<String, Integer> itens) {
        if (itens == null) {
            throw new EntradaInvalidaException("Lista de compras ausente");
        }
        Map<String, Integer> copia = new HashMap<>();
        int lidas = 0;
        try {
            for (Map.Entry<String, Integer> entrada : itens.entrySet()) {
                lidas++;
                if (lidas > MAX_ITENS) {
                    throw new EntradaInvalidaException("Lista com número de itens fora do permitido");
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
            throw new EntradaInvalidaException("Lista de compras ilegível");
        }
        if (copia.isEmpty()) {
            throw new EntradaInvalidaException("Lista com número de itens fora do permitido");
        }
        return Map.copyOf(copia);
    }

    private static void validarSku(String sku) {
        if (sku == null || !FORMATO_SKU.matcher(sku).matches()) {
            throw new EntradaInvalidaException("SKU em formato inválido");
        }
    }

    private static void validarQuantidade(Integer quantidade) {
        if (quantidade == null || quantidade < QUANTIDADE_MINIMA || quantidade > QUANTIDADE_MAXIMA) {
            throw new EntradaInvalidaException("Quantidade fora do permitido");
        }
    }
}
