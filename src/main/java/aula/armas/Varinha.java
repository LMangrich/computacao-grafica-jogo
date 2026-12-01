package aula.armas;

import aula.jogo.Mundo;
import aula.obj.Inimigo;
import aula.obj.Jogador;
import aula.obj.Projetil;

/**
 * Arquetipo "projetil no alvo mais proximo".
 * Procura os inimigos vivos mais proximos que estao DENTRO da tela
 * (Camera.naTela) e dispara um projetil na direcao da posicao de cada um.
 * Com mais projeteis do que alvos, os extras repetem os alvos mais proximos.
 */
public class Varinha extends Arma {
	private static final int MAX_ALVOS = 8;
	private final int[] alvos = new int[MAX_ALVOS];
	private final float[] dist2 = new float[MAX_ALVOS];

	public Varinha() {
		super(TipoArma.VARINHA);
	}

	@Override
	protected boolean atacar(Mundo m) {
		NivelArma n = stats();
		int k = maisProximosNaTela(m, n.quantidade());
		if (k == 0) {
			return false;
		}
		Jogador j = m.jogador;
		float dano = danoAtual(j);
		for (int i = 0; i < n.quantidade(); i++) {
			Inimigo alvo = m.inimigos.get(alvos[i % k]);
			float dx = alvo.x - j.x;
			float dz = alvo.z - j.z;
			float d = (float) Math.sqrt(dx * dx + dz * dz);
			if (d < 1e-5f) {
				dx = j.direcaoX;
				dz = j.direcaoZ;
			} else {
				dx /= d;
				dz /= d;
			}
			Projetil p = m.projeteis.obter();
			if (p == null) {
				break;
			}
			p.iniciar(tipo, j.x, j.z, dx, dz, n.velocidade(), n.area(), dano, n.duracao(), n.perfuracao(),
					n.impulso());
		}
		return true;
	}

	/**
	 * Preenche os indices (no pool) dos k inimigos mais proximos dentro da tela,
	 * ordenados por distancia (insercao ordenada, sem alocar memoria).
	 * @return quantos foram encontrados (0..k)
	 */
	public int maisProximosNaTela(Mundo m, int k) {
		k = Math.min(k, MAX_ALVOS);
		Jogador j = m.jogador;
		int n = 0;
		for (int i = 0; i < m.inimigos.ativos(); i++) {
			Inimigo e = m.inimigos.get(i);
			if (!e.vivo || !m.camera.naTela(e.x, e.z)) {
				continue;
			}
			float d2 = e.distancia2(j);
			int pos;
			if (n < k) {
				pos = n++;
			} else if (d2 < dist2[k - 1]) {
				pos = k - 1;
			} else {
				continue;
			}
			while (pos > 0 && dist2[pos - 1] > d2) {
				dist2[pos] = dist2[pos - 1];
				alvos[pos] = alvos[pos - 1];
				pos--;
			}
			dist2[pos] = d2;
			alvos[pos] = i;
		}
		return n;
	}

	/** O inimigo que seria o primeiro alvo agora (null se nao ha nenhum na tela). */
	public Inimigo alvoMaisProximo(Mundo m) {
		return maisProximosNaTela(m, 1) == 0 ? null : m.inimigos.get(alvos[0]);
	}
}
