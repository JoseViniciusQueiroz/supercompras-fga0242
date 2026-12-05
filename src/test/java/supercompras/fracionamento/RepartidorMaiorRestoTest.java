package supercompras.fracionamento;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertThrows;

import java.util.LinkedHashMap;
import java.util.Map;

import org.junit.Test;

/**
 * RN-07: método do maior resto.
 *
 * <p>Este caso é o exemplo do apêndice do enunciado: repartir R$ 10,00
 * (1000 centavos) entre ana, bia e caio, que pediram 1, 2 e 4 unidades.
 * As partes inteiras (÷7) somam 998; os 2 centavos que sobram vão para os
 * dois maiores restos: ana (resto 6) e bia (resto 5).
 */
public class RepartidorMaiorRestoTest {

    @Test
    public void repartePeloExemploDoApendice() {
        Map<String, Long> pesos = new LinkedHashMap<>();
        pesos.put("ana", 1L);
        pesos.put("bia", 2L);
        pesos.put("caio", 4L);

        Map<String, Long> fatias = RepartidorMaiorResto.repartir(1000L, pesos);

        assertEquals(143L, (long) fatias.get("ana"));
        assertEquals(286L, (long) fatias.get("bia"));
        assertEquals(571L, (long) fatias.get("caio"));
    }

    @Test
    public void aSomaDasFatiasEhExatamenteOTotal() {
        Map<String, Long> pesos = new LinkedHashMap<>();
        pesos.put("ana", 1L);
        pesos.put("bia", 2L);
        pesos.put("caio", 4L);

        Map<String, Long> fatias = RepartidorMaiorResto.repartir(1000L, pesos);

        long soma = fatias.values().stream().mapToLong(Long::longValue).sum();
        assertEquals(1000L, soma);
    }

    @Test
    public void aSomaDasFatiasContinuaExataComTotalZeroEUmComprador() {
        Map<String, Long> pesos = new LinkedHashMap<>();
        pesos.put("ana", 1L);

        Map<String, Long> fatiasZero = RepartidorMaiorResto.repartir(0L, pesos);
        assertEquals(0L, fatiasZero.values().stream().mapToLong(Long::longValue).sum());

        Map<String, Long> fatias = RepartidorMaiorResto.repartir(375L, pesos);
        assertEquals(375L, fatias.values().stream().mapToLong(Long::longValue).sum());
    }

    @Test
    public void empateDeRestoFavoreceMenorIdentificador() {
        // total 1 centavo, pesos iguais: ana e bia empatam no resto (ambos 1).
        // So ha 1 centavo para distribuir, entao apenas UM recebe. A RN-07 manda
        // dar ao menor identificador alfabetico: ana, mesmo tendo sido inserida
        // depois de bia no mapa (prova que a ordem de insercao nao decide).
        Map<String, Long> pesos = new LinkedHashMap<>();
        pesos.put("bia", 1L);
        pesos.put("ana", 1L);

        Map<String, Long> fatias = RepartidorMaiorResto.repartir(1L, pesos);

        assertEquals(1L, (long) fatias.get("ana"));
        assertEquals(0L, (long) fatias.get("bia"));
    }

    @Test
    public void rejeitaSomaDePesosZero() {
        // Peso total zero levaria a divisao por zero. A pre-condicao deve barrar
        // antes, com uma excecao clara (fail fast), e nao deixar estourar
        // ArithmeticException la dentro.
        Map<String, Long> pesos = new LinkedHashMap<>();
        pesos.put("ana", 0L);

        assertThrows(IllegalArgumentException.class,
                () -> RepartidorMaiorResto.repartir(100L, pesos));
    }

    @Test
    public void rejeitaTotalNegativo() {
        // Nao existe repartir um valor negativo de centavos.
        Map<String, Long> pesos = new LinkedHashMap<>();
        pesos.put("ana", 1L);

        assertThrows(IllegalArgumentException.class,
                () -> RepartidorMaiorResto.repartir(-1L, pesos));
    }

    @Test
    public void rejeitaMapaDePesosVazio() {
        // Sem participantes nao ha como repartir.
        assertThrows(IllegalArgumentException.class,
                () -> RepartidorMaiorResto.repartir(100L, new LinkedHashMap<>()));
    }

    @Test
    public void calculaPartesSemOverflowNoProdutoTotalPorPeso() {
        Map<String, Long> pesos = new LinkedHashMap<>();
        pesos.put("ana", 2L);
        pesos.put("bia", 1L);

        Map<String, Long> fatias = RepartidorMaiorResto.repartir(Long.MAX_VALUE, pesos);

        assertEquals(6_148_914_691_236_517_205L, (long) fatias.get("ana"));
        assertEquals(3_074_457_345_618_258_602L, (long) fatias.get("bia"));
    }

    @Test
    public void somaPesosMaiorQueLongMaximoNaoEstoura() {
        Map<String, Long> pesos = new LinkedHashMap<>();
        pesos.put("bia", Long.MAX_VALUE);
        pesos.put("ana", Long.MAX_VALUE);

        Map<String, Long> fatias = RepartidorMaiorResto.repartir(Long.MAX_VALUE, pesos);

        assertEquals(4_611_686_018_427_387_904L, (long) fatias.get("ana"));
        assertEquals(4_611_686_018_427_387_903L, (long) fatias.get("bia"));
    }

    @Test
    public void rejeitaPesoNegativo() {
        Map<String, Long> pesos = new LinkedHashMap<>();
        pesos.put("ana", 2L);
        pesos.put("bia", -1L);

        assertThrows(IllegalArgumentException.class,
                () -> RepartidorMaiorResto.repartir(100L, pesos));
    }
}
