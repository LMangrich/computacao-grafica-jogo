package aula.jogo;

import aula.armas.Arma;
import aula.armas.TipoArma;
import aula.obj.Inimigo;
import aula.ondas.TipoInimigo;
import aula.progressao.TipoPassiva;

/** Cenarios prontos para medir desempenho (benchmark de FPS e teste de simulacao). */
public final class Cenarios {
	private Cenarios() {
	}

	/**
	 * Fim de partida "no pior caso": minuto 4 da tabela de ondas, 3 armas no nivel
	 * maximo, passivas no maximo e n inimigos ja espalhados em volta do jogador.
	 * O jogador fica invencivel para a medicao nao acabar em GAME_OVER.
	 */
	public static void estresse(Mundo m, int n) {
		m.tempo = 240f;
		m.ondas.pularPara(m.tempo);
		m.jogador.invencivel = true;

		m.jogador.adicionarArma(TipoArma.CHICOTE);
		m.jogador.adicionarArma(TipoArma.AURA);
		for (Arma a : m.jogador.armas) {
			while (a.podeEvoluir()) {
				a.evoluir();
			}
		}
		for (TipoPassiva p : TipoPassiva.values()) {
			while (m.jogador.aplicarPassiva(p)) {
				// ate o nivel maximo
			}
		}
		// meia vida: com tudo no maximo, cada subida de nivel vira cura e o aviso da pocao aparece
		m.jogador.hp = m.jogador.hpMax / 2f;
		m.jogador.tempoAvisoCura = 0f;

		TipoInimigo[] tipos = { TipoInimigo.RASTEJANTE, TipoInimigo.RASTEJANTE, TipoInimigo.VELOZ, TipoInimigo.BRUTO };
		float rMax = m.camera.raioSpawn();
		for (int i = 0; i < n; i++) {
			TipoInimigo t = (i % 100 == 99) ? TipoInimigo.ELITE : tipos[i % tipos.length];
			float ang = m.rnd.nextFloat() * 2f * (float) Math.PI;
			float r = 4f + m.rnd.nextFloat() * (rMax - 4f);
			Inimigo e = m.gerarInimigo(t, m.jogador.x + (float) Math.cos(ang) * r,
					m.jogador.z + (float) Math.sin(ang) * r);
			if (e != null) {
				e.hpMax = e.hp = e.hp * 3f; // aguentam mais para a tela continuar cheia
			}
		}
	}
}
