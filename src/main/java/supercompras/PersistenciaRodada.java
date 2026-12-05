package supercompras;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;

/** Persiste todos os pedidos de uma rodada, mesmo quando algum salvamento falha. */
public final class PersistenciaRodada {

    private final PedidoRepositorio repositorio;

    public PersistenciaRodada(PedidoRepositorio repositorio) {
        this.repositorio = Objects.requireNonNull(repositorio, "Repositorio nao pode ser nulo");
    }

    public void salvar(List<Pedido> pedidos) {
        List<Pedido> ordenados = new ArrayList<>(pedidos);
        ordenados.sort(Comparator.comparing(Pedido::getCompradorId));

        List<PersistenciaException> falhas = new ArrayList<>();
        List<String> contextos = new ArrayList<>();
        for (Pedido pedido : ordenados) {
            try {
                repositorio.salvar(pedido);
            } catch (PersistenciaException falha) {
                falhas.add(falha);
                contextos.add("protocolo " + pedido.getProtocolo() + ", mercado " + pedido.getMercado());
            }
        }

        if (!falhas.isEmpty()) {
            PersistenciaException primeiraFalha = falhas.get(0);
            PersistenciaException agregada = new PersistenciaException(
                    "Falha ao persistir pedidos da rodada: " + String.join("; ", contextos),
                    primeiraFalha);
            for (int i = 1; i < falhas.size(); i++) {
                agregada.addSuppressed(falhas.get(i));
            }
            throw agregada;
        }
    }
}
