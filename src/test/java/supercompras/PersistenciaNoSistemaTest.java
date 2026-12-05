package supercompras;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import org.junit.Test;

/** RN-10 de ponta a ponta: falhas de persistência pelo SistemaCompras (API pública). */
public class PersistenciaNoSistemaTest {

    private static final class RepositorioQueFalha implements PedidoRepositorio {
        private final List<String> salvos = new ArrayList<>();
        private final Map<String, RuntimeException> falhas;

        RepositorioQueFalha(Map<String, RuntimeException> falhas) {
            this.falhas = falhas;
        }

        @Override
        public void salvar(Pedido pedido) {
            RuntimeException falha = falhas.get(pedido.getCompradorId());
            if (falha != null) {
                throw falha;
            }
            salvos.add(pedido.getCompradorId());
        }

        @Override
        public List<Pedido> buscarPorComprador(String compradorId) {
            return List.of();
        }
    }

    private static SistemaCompras sistema(PedidoRepositorio repo) {
        SistemaCompras sistema = new SistemaCompras(
                List.of(new MercadoDuble("mercado-a", "2.50", "1.00")), repo);
        sistema.receberLista("zeca", Map.of("LEI-0001", 1));
        sistema.receberLista("ana", Map.of("LEI-0001", 1));
        sistema.receberLista("bia", Map.of("LEI-0001", 1));
        return sistema;
    }

    @Test
    public void falhaDeUmPedidoNaoImpedeOsDemaisEAvisaComProtocoloEMercado() {
        PersistenciaException primeira = new PersistenciaException("disco cheio", new RuntimeException());
        RepositorioQueFalha repo = new RepositorioQueFalha(Map.of("ana", primeira));
        try {
            sistema(repo).fecharRodada();
            fail("deveria lançar PersistenciaException");
        } catch (PersistenciaException e) {
            assertEquals(List.of("bia", "zeca"), repo.salvos);
            assertTrue(e.getMessage().contains("PROTO-mercado-a"));
            assertTrue(e.getMessage().contains("mercado-a"));
            assertEquals(primeira, e.getCause());
        }
    }

    @Test
    public void causaEAPrimeiraFalhaEAsDemaisFicamSuprimidas() {
        PersistenciaException daAna = new PersistenciaException("falha ana", new RuntimeException());
        PersistenciaException doZeca = new PersistenciaException("falha zeca", new RuntimeException());
        RepositorioQueFalha repo = new RepositorioQueFalha(Map.of("ana", daAna, "zeca", doZeca));
        try {
            sistema(repo).fecharRodada();
            fail("deveria lançar PersistenciaException");
        } catch (PersistenciaException e) {
            assertEquals(daAna, e.getCause());                // "ana" vem primeiro na ordem
            assertEquals(1, e.getSuppressed().length);
            assertEquals(doZeca, e.getSuppressed()[0]);
            assertEquals(List.of("bia"), repo.salvos);
        }
    }

    @Test
    public void falhaQualquerDoRepositorioTambemNaoInterrompeOsDemais() {
        IllegalStateException generica = new IllegalStateException("bug no repositório");
        RepositorioQueFalha repo = new RepositorioQueFalha(Map.of("ana", generica));
        try {
            sistema(repo).fecharRodada();
            fail("deveria lançar PersistenciaException");
        } catch (PersistenciaException e) {
            assertEquals(List.of("bia", "zeca"), repo.salvos);
            assertEquals(generica, e.getCause());
        }
    }

    @Test
    public void falhaDePersistenciaNaoReabreARodada() {
        RepositorioQueFalha repo = new RepositorioQueFalha(
                Map.of("ana", new PersistenciaException("x", new RuntimeException())));
        SistemaCompras sistema = sistema(repo);
        try {
            sistema.fecharRodada();
            fail("deveria lançar PersistenciaException");
        } catch (PersistenciaException esperada) {
            // ok
        }
        try {
            sistema.fecharRodada();
            fail("a compra já foi confirmada: as listas foram consumidas");
        } catch (IllegalStateException esperada) {
            // ok
        }
    }
}