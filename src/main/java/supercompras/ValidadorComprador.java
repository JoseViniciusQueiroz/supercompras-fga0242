package supercompras;

import java.util.regex.Pattern;

/** RN-01: valida o identificador do comprador. */
final class ValidadorComprador {

    private static final Pattern FORMATO = Pattern.compile("[a-z0-9][a-z0-9_.-]{2,29}");

    private ValidadorComprador() {
    }

    static void validar(String compradorId) {
        if (compradorId == null || !FORMATO.matcher(compradorId).matches()) {
            throw new EntradaInvalidaException("Identificador de comprador inválido");
        }
    }
}