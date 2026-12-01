package aula;

import aula.jogo.Jogo;
import aula.jogo.RelatorioFps;

/**
 * Sem argumentos: joga normalmente (v-sync ligado).
 * --benchmark [segundos]  autopiloto no cenario de estresse, v-sync desligado, imprime o relatorio de FPS
 * --sem-vsync             joga sem v-sync (mostra o FPS maximo da maquina no titulo)
 * --duracao N             vitoria aos N segundos em vez de 5 minutos (para demonstracao)
 * --autopiloto            o computador joga sozinho (invencivel)
 * --segundos N            fecha sozinho depois de N segundos
 * --captura T arq.png     salva a tela no segundo T (F12 tambem salva durante o jogo)
 * --captura-levelup arq   salva a primeira tela de LEVEL_UP
 */
public class Main3D {
	public static void main(String[] args) {
		// texto do HUD e gerado com java.awt (so imagens, nenhuma janela AWT)
		System.setProperty("java.awt.headless", "true");

		Jogo.Config cfg = new Jogo.Config();
		for (int i = 0; i < args.length; i++) {
			switch (args[i]) {
				case "--benchmark" -> {
					cfg.segundosBenchmark = 15;
					if (i + 1 < args.length && args[i + 1].matches("\\d+(\\.\\d+)?")) {
						cfg.segundosBenchmark = Float.parseFloat(args[++i]);
					}
					cfg.autopiloto = true;
					cfg.estresse = true;
					cfg.vsync = false;
				}
				case "--sem-vsync" -> cfg.vsync = false;
				case "--autopiloto" -> cfg.autopiloto = true;
				case "--segundos" -> cfg.segundosBenchmark = Float.parseFloat(args[++i]);
				case "--duracao" -> cfg.duracao = Float.parseFloat(args[++i]);
				case "--captura" -> cfg.capturas.put(Float.parseFloat(args[++i]), args[++i]);
				case "--captura-levelup" -> cfg.capturaLevelUp = args[++i];
				default -> System.out.println("Argumento ignorado: " + args[i]);
			}
		}

		RelatorioFps relatorio = new Jogo(cfg).executar();
		if (cfg.segundosBenchmark > 0) {
			System.out.println(relatorio.resumo());
		}
	}
}
