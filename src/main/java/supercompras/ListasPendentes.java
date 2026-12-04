package supercompras;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Listas de compras aceitas na rodada atual (RN-01 e RN-02).
 * Só guarda uma lista depois que tudo foi validado: rejeição não deixa rastro.
 */
final class ListasPendentes {

    private final Map<String, Map<String, Integer>> listas = new LinkedHashMap<>();

    void registrar(String compradorId, Map<String, Integer> itens) {
        ValidadorComprador.validar(compradorId);
        if (listas.containsKey(compradorId)) {
            throw new EntradaInvalidaException("Comprador já enviou uma lista nesta rodada");
        }
        Map<String, Integer> copia = ValidadorItens.copiarEValidar(itens);
        listas.put(compradorId, copia);
    }
    Map<String, Map<String, Integer>> todas() {
        return Collections.unmodifiableMap(listas);
    }
    
    boolean estaVazia() {
        return listas.isEmpty();
    }

    void limpar() {
        listas.clear();
    }
}