package supercompras;

final class LogSeguro {

    static final int TAMANHO_MAXIMO = 100;
    static final String NULO = "<nulo>";
    private static final char SUBSTITUTO = '_';

    private LogSeguro() {
    }

    static String limpar(String texto) {
        if (texto == null) {
            return NULO;
        }
        StringBuilder limpo = new StringBuilder();
        texto.codePoints().limit(TAMANHO_MAXIMO).forEach(c -> {
            if (quebraALinha(c)) {
                limpo.append(SUBSTITUTO);
            } else {
                limpo.appendCodePoint(c);
            }
        });
        if (texto.codePointCount(0, texto.length()) > TAMANHO_MAXIMO) {
            limpo.append("...");
        }
        return limpo.toString();
    }

    private static boolean quebraALinha(int c) {
        int tipo = Character.getType(c);
        return Character.isISOControl(c)
                || tipo == Character.LINE_SEPARATOR
                || tipo == Character.PARAGRAPH_SEPARATOR;
    }
}