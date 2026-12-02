package supercompras;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.function.Consumer;

/**
 * Dublê de {@link Mercado}: stub (preço, frete e compra fixos) e spy (guarda cópia dos
 * lotes cotados). Opcionalmente hostil: tenta alterar o lote recebido.
 */
class MercadoDuble implements Mercado {

    enum Metodo { COTACAO, FRETE, COMPRA }

    static final String SKU_INSERIDO = "INV-9999";

    private static final Map<String, Consumer<Map<String, Integer>>> SO_INSERCAO = soInsercao();
    private static final Map<String, Consumer<Map<String, Integer>>> TODAS_AS_ALTERACOES = todasAsAlteracoes();

    private final String nome;
    private final BigDecimal precoUnitario;
    private final BigDecimal frete;
    private final List<Map<String, Integer>> lotesCotados = new ArrayList<>();
    private final Map<Metodo, List<String>> alteracoesPermitidas = new EnumMap<>(Metodo.class);
    private Map<String, Consumer<Map<String, Integer>>> alteracoesATentar = Map.of();

    MercadoDuble(String nome, String precoUnitario, String frete) {
        this.nome = nome;
        this.precoUnitario = new BigDecimal(precoUnitario);
        this.frete = new BigDecimal(frete);
    }

    MercadoDuble alterandoOLoteRecebido() {
        this.alteracoesATentar = SO_INSERCAO;
        return this;
    }

    MercadoDuble tentandoTodasAsFormasDeAlterarOLote() {
        this.alteracoesATentar = TODAS_AS_ALTERACOES;
        return this;
    }

    @Override
    public String nome() {
        return nome;
    }

    @Override
    public Map<String, BigDecimal> cotarPrecosUnitarios(Map<String, Integer> itens) {
        lotesCotados.add(new TreeMap<>(itens));
        Map<String, BigDecimal> precos = new HashMap<>();
        for (String sku : itens.keySet()) {
            precos.put(sku, precoUnitario);
        }
        tentaAlterarLote(Metodo.COTACAO, itens);
        return precos;
    }

    @Override
    public BigDecimal frete(Map<String, Integer> itens) {
        tentaAlterarLote(Metodo.FRETE, itens);
        return frete;
    }

    @Override
    public String comprar(Map<String, Integer> itens, Map<String, BigDecimal> precosUnitarios) {
        tentaAlterarLote(Metodo.COMPRA, itens);
        return protocolo();
    }

    String protocolo() {
        return "PROTO-" + nome;
    }

    List<Map<String, Integer>> lotesCotados() {
        return Collections.unmodifiableList(lotesCotados);
    }

    List<String> alteracoesPermitidas(Metodo metodo) {
        return List.copyOf(alteracoesPermitidas.getOrDefault(metodo, List.of()));
    }

    private void tentaAlterarLote(Metodo metodo, Map<String, Integer> lote) {
        alteracoesATentar.forEach((nomeDaAlteracao, alteracao) -> {
            if (alteracaoFoiPermitida(alteracao, lote)) {
                alteracoesPermitidas.computeIfAbsent(metodo, m -> new ArrayList<>()).add(nomeDaAlteracao);
            }
        });
    }

    // O mercado hostil captura a recusa de propósito: se a exceção escapasse, o sistema
    // desqualificaria o mercado (RN-04) e o teste deixaria de observar o lote.
    private static boolean alteracaoFoiPermitida(Consumer<Map<String, Integer>> alteracao, Map<String, Integer> lote) {
        try {
            alteracao.accept(lote);
            return true;
        } catch (UnsupportedOperationException recusada) {
            return false;
        }
    }

    private static Map<String, Consumer<Map<String, Integer>>> soInsercao() {
        return Map.of("put", lote -> lote.put(SKU_INSERIDO, 1));
    }

    // As alterações que esvaziam o mapa ficam por último: num mapa vazio, algumas (ex.:
    // keySet().remove de algo ausente) não lançam exceção mesmo sendo imutável.
    private static Map<String, Consumer<Map<String, Integer>>> todasAsAlteracoes() {
        Map<String, Consumer<Map<String, Integer>>> alteracoes = new LinkedHashMap<>();
        alteracoes.put("put", lote -> lote.put(SKU_INSERIDO, 1));
        alteracoes.put("putAll", lote -> lote.putAll(Map.of(SKU_INSERIDO, 1)));
        alteracoes.put("merge", lote -> lote.merge(primeiroSku(lote), 1, Integer::sum));
        alteracoes.put("replace", lote -> lote.replace(primeiroSku(lote), 999));
        alteracoes.put("entry.setValue", lote -> lote.entrySet().iterator().next().setValue(999));
        alteracoes.put("entrySet.iterator.remove", MercadoDuble::removePeloIterador);
        alteracoes.put("keySet.remove", lote -> lote.keySet().remove(primeiroSku(lote)));
        alteracoes.put("values.clear", lote -> lote.values().clear());
        alteracoes.put("remove", lote -> lote.remove(SKU_INSERIDO));
        alteracoes.put("clear", Map::clear);
        return Collections.unmodifiableMap(alteracoes);
    }

    private static void removePeloIterador(Map<String, Integer> lote) {
        Iterator<Map.Entry<String, Integer>> iterador = lote.entrySet().iterator();
        iterador.next();
        iterador.remove();
    }

    // No legado (lote mutável) as alterações anteriores podem ter esvaziado o lote.
    private static String primeiroSku(Map<String, Integer> lote) {
        return lote.isEmpty() ? SKU_INSERIDO : lote.keySet().iterator().next();
    }
}
