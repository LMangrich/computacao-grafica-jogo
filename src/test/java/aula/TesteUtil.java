package aula;

import aula.jogo.Camera;
import aula.jogo.Mundo;
import aula.obj.Inimigo;
import aula.ondas.TipoInimigo;

/** Fabricas usadas pelos testes. Nada aqui abre janela ou chama OpenGL. */
public final class TesteUtil {
	public static final float DT = 1f / 60f;
	public static final int LARGURA = 1500;
	public static final int ALTURA = 1000;

	private TesteUtil() {
	}

	public static Camera camera() {
		return new Camera(LARGURA, ALTURA);
	}

	/**
	 * Mundo "de laboratorio": sem ondas, sem armas, sem tela de level up, com o
	 * jogador invencivel e segurando o botao de ataque (as armas disparam sempre
	 * que a recarga acaba). Cada teste coloca exatamente o que quer medir.
	 */
	public static Mundo mundoIsolado() {
		Mundo m = new Mundo(camera(), 1234L);
		m.ondasAtivas = false;
		m.subirNivelAtivo = false;
		m.jogador.armas.clear();
		m.jogador.invencivel = true;
		m.jogador.atacando = true;
		return m;
	}

	/** Inimigo parado e muito pesado: nao anda nem e empurrado, para medir dano exato. */
	public static Inimigo alvoFixo(Mundo m, float x, float z, float hp) {
		Inimigo e = m.gerarInimigo(TipoInimigo.RASTEJANTE, x, z);
		e.hp = hp;
		e.hpMax = hp;
		e.velocidade = 0f;
		e.massa = 1e6f;
		return e;
	}

	public static void passos(Mundo m, int n) {
		for (int i = 0; i < n; i++) {
			m.atualizar(DT);
		}
	}
}
