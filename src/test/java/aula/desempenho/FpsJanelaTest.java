package aula.desempenho;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import aula.jogo.Jogo;
import aula.jogo.RelatorioFps;

/**
 * FPS medido com a janela de verdade (OpenGL + shader + modelos do jogo).
 * Abre uma janela por alguns segundos; o autopiloto joga sozinho.
 * Precisa de monitor: sem DISPLAY/WAYLAND_DISPLAY no Linux o teste e pulado.
 * Para nao rodar: mvn test -DexcludedGroups=janela
 */
@Tag("janela")
class FpsJanelaTest {
	/** Meta do projeto: nunca abaixo da taxa de um monitor comum. */
	static final double FPS_ALVO = 60.0;

	@BeforeAll
	static void precisaDeTela() {
		boolean linux = System.getProperty("os.name").toLowerCase().contains("linux");
		Assumptions.assumeFalse(linux && System.getenv("DISPLAY") == null && System.getenv("WAYLAND_DISPLAY") == null,
				"sem tela disponivel");
		System.setProperty("java.awt.headless", "true");
	}

	private static RelatorioFps rodar(boolean estresse, boolean vsync, float segundos) {
		Jogo.Config cfg = new Jogo.Config();
		cfg.autopiloto = true;
		cfg.estresse = estresse;
		cfg.vsync = vsync;
		cfg.segundosBenchmark = segundos;
		cfg.semente = 42L;
		cfg.imprimirFps = false;
		RelatorioFps r = new Jogo(cfg).executar();
		System.out.println("[fps] " + (estresse ? "horda cheia" : "inicio de partida") + "\n" + r.resumo());
		return r;
	}

	@Test
	@DisplayName("inicio de partida, sem v-sync: FPS medio e pior segundo acima de 60")
	void fpsInicioDePartida() {
		RelatorioFps r = rodar(false, false, 8f);
		assertTrue(r.fpsMedio() >= FPS_ALVO, "FPS medio " + r.fpsMedio());
		assertTrue(r.fpsMinimoPorSegundo() >= FPS_ALVO, "pior segundo " + r.fpsMinimoPorSegundo());
	}

	@Test
	@DisplayName("horda cheia (600 inimigos, 3 armas no maximo), sem v-sync: continua acima de 60 FPS")
	void fpsComHordaCheia() {
		RelatorioFps r = rodar(true, false, 12f);
		assertTrue(r.maxInimigos >= 400, "cenario cheio: " + r.maxInimigos);
		assertTrue(r.fpsMedio() >= FPS_ALVO, "FPS medio " + r.fpsMedio());
		assertTrue(r.fpsMinimoPorSegundo() >= FPS_ALVO, "pior segundo " + r.fpsMinimoPorSegundo());
		assertTrue(r.fps1PorCentoBaixo() >= 30, "1% low " + r.fps1PorCentoBaixo());
	}

	@Test
	@DisplayName("com v-sync (como o jogo roda normalmente): acompanha a taxa do monitor sem quedas")
	void fpsComVsync() {
		RelatorioFps r = rodar(true, true, 6f);
		// com v-sync o FPS fica preso na taxa do monitor (60, 75, 144 Hz...)
		assertTrue(r.fpsMedio() >= 50, "FPS medio " + r.fpsMedio());
		assertTrue(r.percentilMs(50) <= 1000.0 / 50, "mediana do frame " + r.percentilMs(50) + " ms");
	}
}
