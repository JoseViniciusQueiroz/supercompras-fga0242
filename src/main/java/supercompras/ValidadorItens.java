package supercompras;

import java.util.Map;
import java.util.regex.Pattern;

/** RN-02: valida os itens da lista de compras (SKU, quantidade e tamanho da lista). */
final class ValidadorItens {

    static final int MAX_ITENS = 20;
    static final int QUANTIDADE_MINIMA = 1;
    static final int QUANTIDADE_MAXIMA = 999;
    private static final Pattern FORMATO_SKU = Pattern.compile("[A-Z]{3}-[0-9]{4}");

    private ValidadorItens() {
    }

    static void validar(Map<String, Integer> itens) {
        if (itens == null) {
            throw new EntradaInvalidaException("Lista de compras ausente");
        }
        if (itens.isEmpty() || itens.size() > MAX_ITENS) {
            throw new EntradaInvalidaException("Lista com número de itens fora do permitido");
        }
        for (Map.Entry<String, Integer> entrada : itens.entrySet()) {
            validarSku(entrada.getKey());
            validarQuantidade(entrada.getValue());
        }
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
