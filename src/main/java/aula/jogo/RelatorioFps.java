package aula.jogo;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/** Medicoes de um benchmark: FPS por segundo e tempo de cada frame. */
public class RelatorioFps {
	public String renderer = "?";
	public boolean vsync;
	public double segundos;
	public int maxInimigos;
	public int maxProjeteis;
	public int maxParticulas;
	public int maxGemas;

	private final float[] framesMs = new float[500_000];
	private int nFrames = 0;
	private final List<Integer> fpsPorSegundo = new ArrayList<>();

	public void registrarFrame(float ms) {
		if (nFrames < framesMs.length) {
			framesMs[nFrames++] = ms;
		}
	}

	public void registrarSegundo(int fps) {
		fpsPorSegundo.add(fps);
	}

	public void observar(Mundo m) {
		maxInimigos = Math.max(maxInimigos, m.inimigos.ativos());
		maxProjeteis = Math.max(maxProjeteis, m.projeteis.ativos());
		maxParticulas = Math.max(maxParticulas, m.particulas.ativos());
		maxGemas = Math.max(maxGemas, m.gemas.ativos());
	}

	public int frames() {
		return nFrames;
	}

	public List<Integer> fpsPorSegundo() {
		return fpsPorSegundo;
	}

	public double fpsMedio() {
		return segundos > 0 ? nFrames / segundos : 0;
	}

	/** Pior segundo completo (o primeiro e ignorado: inclui o aquecimento do JIT). */
	public int fpsMinimoPorSegundo() {
		if (fpsPorSegundo.size() <= 1) {
			return fpsPorSegundo.isEmpty() ? 0 : fpsPorSegundo.get(0);
		}
		int min = Integer.MAX_VALUE;
		for (int i = 1; i < fpsPorSegundo.size(); i++) {
			min = Math.min(min, fpsPorSegundo.get(i));
		}
		return min;
	}

	/** Percentil p (0..100) do tempo de frame em ms. */
	public float percentilMs(double p) {
		if (nFrames == 0) {
			return 0;
		}
		float[] c = Arrays.copyOf(framesMs, nFrames);
		Arrays.sort(c);
		int idx = (int) Math.min(nFrames - 1, Math.max(0, Math.ceil(p / 100.0 * nFrames) - 1));
		return c[idx];
	}

	/** "1% low": FPS equivalente ao percentil 99 do tempo de frame. */
	public double fps1PorCentoBaixo() {
		float p99 = percentilMs(99);
		return p99 > 0 ? 1000.0 / p99 : 0;
	}

	public String resumo() {
		return String.format(
				"GPU: %s%nvsync: %s | %.1f s | %d frames%nFPS medio: %.1f | pior segundo: %d | 1%% low: %.1f%n"
						+ "frame: mediana %.2f ms | p99 %.2f ms | max %.2f ms%n"
						+ "pico de objetos: %d inimigos, %d projeteis, %d particulas, %d gemas%nFPS por segundo: %s",
				renderer, vsync ? "ligado" : "desligado", segundos, nFrames, fpsMedio(), fpsMinimoPorSegundo(),
				fps1PorCentoBaixo(), percentilMs(50), percentilMs(99), percentilMs(100), maxInimigos, maxProjeteis,
				maxParticulas, maxGemas, fpsPorSegundo);
	}
}
