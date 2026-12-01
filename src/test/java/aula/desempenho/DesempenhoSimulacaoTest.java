package aula.desempenho;

import static org.junit.jupiter.api.Assertions.*;

import java.util.Arrays;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import aula.TesteUtil;
import aula.jogo.Autopiloto;
import aula.jogo.Cenarios;
import aula.jogo.Mundo;

/**
 * Custo da simulacao (CPU) sem desenhar nada. Se a simulacao de um frame com a
 * tela cheia de inimigos custa poucos milissegundos, sobra quase todo o
 * orcamento de 16,7 ms (60 FPS) para o desenho.
 */
class DesempenhoSimulacaoTest {

	@Test
	@DisplayName("um frame de simulacao com 600 inimigos e 3 armas no maximo cabe com folga em 60 FPS")
	void custoDaSimulacao() {
		Mundo m = new Mundo(TesteUtil.camera(), 77L);
		m.subirNivelAtivo = false;
		Cenarios.estresse(m, 600);
		Autopiloto bot = new Autopiloto(); // o mesmo "jogador robo" do benchmark com janela
		float dt = TesteUtil.DT;

		for (int i = 0; i < 600; i++) { // aquece o JIT
			bot.controlar(m, dt);
			m.atualizar(dt);
		}

		int n = 1800; // 30 s de jogo
		double[] ms = new double[n];
		long somaInimigos = 0;
		for (int i = 0; i < n; i++) {
			bot.controlar(m, dt);
			long t0 = System.nanoTime();
			m.atualizar(dt);
			ms[i] = (System.nanoTime() - t0) / 1e6;
			somaInimigos += m.inimigos.ativos();
		}
		double mediaInimigos = (double) somaInimigos / n;
		double media = Arrays.stream(ms).average().orElse(0);
		double[] ord = ms.clone();
		Arrays.sort(ord);
		double p99 = ord[(int) (n * 0.99)];
		System.out.printf("[simulacao] %.0f inimigos vivos em media, %d abates; frame: media %.3f ms, p99 %.3f ms,"
				+ " max %.3f ms -> so a simulacao aguentaria %.0f FPS%n", mediaInimigos, m.abates, media, p99,
				ord[n - 1], 1000 / media);

		assertTrue(mediaInimigos >= 400, "o cenario precisa estar cheio: " + mediaInimigos);
		assertTrue(m.abates > 100, "e com combate acontecendo: " + m.abates);
		assertTrue(media < 4.0, "media do frame de simulacao: " + media + " ms");
		assertTrue(p99 < 8.0, "p99 do frame de simulacao: " + p99 + " ms");
	}
}
