package supercompras;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/**
 * Dublê de {@link Mercado} para os testes.
 *
 * Papel de STUB: cota o mesmo preço unitário para todo SKU recebido, cobra um frete
 * fixo e aceita qualquer compra.
 *
 * Papel de SPY: guarda uma CÓPIA de cada lote recebido em {@code cotarPrecosUnitarios},
 * para que o teste verifique depois o que o sistema entregou ao mercado.
 *
 * Comportamento HOSTIL opcional ({@link #alterandoOLoteRecebido()}): depois de registrar o
 * lote, tenta inserir nele o SKU {@link #SKU_INSERIDO} e anota se a tentativa foi bloqueada.
 */
class MercadoDuble implements Mercado {

    /** SKU que o mercado hostil tenta inserir no lote recebido. */
    static final String SKU_INSERIDO = "INV-9999";

    private final String nome;
    private final BigDecimal precoUnitario;
    private final BigDecimal frete;
    private final List<Map<String, Integer>> lotesCotados = new ArrayList<>();
    private boolean alteraOLote = false;
    private boolean alteracaoDoLoteFoiBloqueada = false;

    MercadoDuble(String nome, String precoUnitario, String frete) {
        this.nome = nome;
        this.precoUnitario = new BigDecimal(precoUnitario);
        this.frete = new BigDecimal(frete);
    }

    /** Faz este mercado tentar alterar o lote que recebe na cotação. */
    MercadoDuble alterandoOLoteRecebido() {
        this.alteraOLote = true;
        return this;
    }

    @Override
    public String nome() {
        return nome;
    }

    @Override
    public Map<String, BigDecimal> cotarPrecosUnitarios(Map<String, Integer> itens) {
        lotesCotados.add(new TreeMap<>(itens));
        if (alteraOLote) {
            tentaAlterar(itens);
        }
        Map<String, BigDecimal> precos = new HashMap<>();
        for (String sku : itens.keySet()) {
            precos.put(sku, precoUnitario);
        }
        return precos;
    }

    @Override
    public BigDecimal frete(Map<String, Integer> itens) {
        return frete;
    }

    @Override
    public String comprar(Map<String, Integer> itens, Map<String, BigDecimal> precosUnitarios) {
        return "PROTO-" + nome;
    }

    /** Cópias dos lotes recebidos em {@code cotarPrecosUnitarios}, na ordem das chamadas. */
    List<Map<String, Integer>> lotesCotados() {
        return Collections.unmodifiableList(lotesCotados);
    }

    /** {@code true} se o lote recusou a alteração com {@link UnsupportedOperationException}. */
    boolean alteracaoDoLoteFoiBloqueada() {
        return alteracaoDoLoteFoiBloqueada;
    }

    private void tentaAlterar(Map<String, Integer> lote) {
        try {
            lote.put(SKU_INSERIDO, 1);
        } catch (UnsupportedOperationException e) {
            alteracaoDoLoteFoiBloqueada = true;
        }
    }
}
