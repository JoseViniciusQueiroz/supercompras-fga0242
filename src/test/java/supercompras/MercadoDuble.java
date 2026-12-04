package supercompras;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.function.Consumer;

/**
 * Dublê de {@link Mercado}: stub (preço, frete e compra fixos) e spy (guarda cópia dos
 * lotes cotados e conta as consultas de frete e as compras). Opcionalmente hostil: tenta alterar o lote
 * recebido, falha na cotação ou no frete, omite SKUs, devolve cotação ou frete nulos, cota
 * SKUs extras ou altera os preços depois de devolvê-los.
 */
class MercadoDuble implements Mercado {

    enum Metodo { COTACAO, FRETE, COMPRA }

    static final String SKU_INSERIDO = "INV-9999";

    private static final Map<String, Consumer<Map<String, Integer>>> SO_INSERCAO = soInsercao();
    private static final Map<String, Consumer<Map<String, Integer>>> TODAS_AS_ALTERACOES = todasAsAlteracoes();

    private final String nome;
    private final BigDecimal precoUnitario;
    private BigDecimal frete;
    private final Set<String> skusSemPreco = new HashSet<>();
    private Throwable falhaNaCotacao;
    private Throwable falhaNoFrete;
    private String skuExtra;
    private BigDecimal precoAposCotar;
    private Map<String, BigDecimal> ultimaCotacao;
    private boolean cotacaoNula;
    private int consultasDeFrete;
    private int compras;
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

    /** O mercado "não tem" o SKU: ele fica fora do mapa de preços. */
    MercadoDuble semPrecoPara(String sku) {
        this.skusSemPreco.add(sku);
        return this;
    }

    /** A cotação lança a falha (MercadoIndisponivelException, RuntimeException ou Error). */
    MercadoDuble falhandoNaCotacaoCom(Throwable falha) {
        this.falhaNaCotacao = falha;
        return this;
    }

    /** O frete lança a falha (MercadoIndisponivelException, RuntimeException ou Error). */
    MercadoDuble falhandoNoFreteCom(Throwable falha) {
        this.falhaNoFrete = falha;
        return this;
    }

    /** A cotação traz também um SKU que não está no lote. */
    MercadoDuble comPrecoExtraPara(String sku) {
        this.skuExtra = sku;
        return this;
    }

    /** Hostil: depois de devolver a cotação, o mercado altera o próprio mapa de preços. */
    MercadoDuble alterandoOsPrecosDepoisDeCotar(String novoPreco) {
        this.precoAposCotar = new BigDecimal(novoPreco);
        return this;
    }

    MercadoDuble devolvendoCotacaoNula() {
        this.cotacaoNula = true;
        return this;
    }

    MercadoDuble comFreteNulo() {
        this.frete = null;
        return this;
    }

    @Override
    public String nome() {
        return nome;
    }

    @Override
    public Map<String, BigDecimal> cotarPrecosUnitarios(Map<String, Integer> itens)
            throws MercadoIndisponivelException {
        lotesCotados.add(new TreeMap<>(itens));
        lanca(falhaNaCotacao);
        if (cotacaoNula) {
            return null;
        }
        Map<String, BigDecimal> precos = new HashMap<>();
        for (String sku : itens.keySet()) {
            if (!skusSemPreco.contains(sku)) {
                precos.put(sku, precoUnitario);
            }
        }
        if (skuExtra != null) {
            precos.put(skuExtra, precoUnitario);
        }
        ultimaCotacao = precos;
        tentaAlterarLote(Metodo.COTACAO, itens);
        return precos;
    }

    @Override
    public BigDecimal frete(Map<String, Integer> itens) throws MercadoIndisponivelException {
        consultasDeFrete++;
        alteraOsPrecosJaDevolvidos();
        tentaAlterarLote(Metodo.FRETE, itens);
        lanca(falhaNoFrete);
        return frete;
    }

    // ---------- compra (RN-08): falhas e protocolos configuráveis ----------

    private Throwable falhaNaCompra;
    private String protocoloDevolvido;
    private boolean devolveProtocoloNulo;

    /** A compra lança a falha (MercadoIndisponivelException, RuntimeException ou Error). */
    MercadoDuble falhandoNaCompraCom(Throwable falha) {
        this.falhaNaCompra = falha;
        return this;
    }

    /** A compra "dá certo", mas devolve este protocolo (ex.: "" ou "   "). */
    MercadoDuble devolvendoProtocolo(String protocolo) {
        this.protocoloDevolvido = protocolo;
        return this;
    }

    /** A compra "dá certo", mas devolve protocolo nulo. */
    MercadoDuble devolvendoProtocoloNulo() {
        this.devolveProtocoloNulo = true;
        return this;
    }

    @Override
    public String comprar(Map<String, Integer> itens, Map<String, BigDecimal> precosUnitarios)
            throws MercadoIndisponivelException {
        compras++;
        alteraOsPrecosJaDevolvidos();
        tentaAlterarLote(Metodo.COMPRA, itens);
        lanca(falhaNaCompra);
        if (devolveProtocoloNulo) {
            return null;
        }
        return protocoloDevolvido != null ? protocoloDevolvido : protocolo();
    }

    String protocolo() {
        return "PROTO-" + nome;
    }

    List<Map<String, Integer>> lotesCotados() {
        return Collections.unmodifiableList(lotesCotados);
    }

    int consultasDeFrete() {
        return consultasDeFrete;
    }

    int compras() {
        return compras;
    }

    List<String> alteracoesPermitidas(Metodo metodo) {
        return List.copyOf(alteracoesPermitidas.getOrDefault(metodo, List.of()));
    }

    private static void lanca(Throwable falha) throws MercadoIndisponivelException {
        if (falha instanceof MercadoIndisponivelException) {
            throw (MercadoIndisponivelException) falha;
        }
        if (falha instanceof RuntimeException) {
            throw (RuntimeException) falha;
        }
        if (falha instanceof Error) {
            throw (Error) falha;
        }
    }

    private void alteraOsPrecosJaDevolvidos() {
        if (precoAposCotar != null && ultimaCotacao != null) {
            ultimaCotacao.replaceAll((sku, preco) -> precoAposCotar);
        }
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
