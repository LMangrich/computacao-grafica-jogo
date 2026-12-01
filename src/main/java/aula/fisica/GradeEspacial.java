package aula.fisica;

import java.util.Arrays;

import aula.obj.Object3D;
import aula.util.Pool;

/**
 * Fase larga da colisao: grade uniforme com hash espacial.
 *
 * Testar todo projetil contra todo inimigo e O(n*m); com 800 inimigos a separacao
 * inimigo x inimigo seria 320 mil pares por frame. A grade coloca cada inimigo numa
 * celula (floor(x / tam), floor(z / tam)) e uma consulta so olha as celulas que o
 * circulo de busca cobre. As celulas vivem em "baldes" de uma tabela hash com
 * listas ligadas em vetores de int: nada e alocado durante o jogo.
 */
public final class GradeEspacial {
	private static final int BALDES = 4096; // potencia de 2

	private final float invCelula;
	private final int[] cabeca = new int[BALDES];
	private final int[] proximo;
	private final int[] celX;
	private final int[] celZ;

	public GradeEspacial(float tamCelula, int capacidade) {
		this.invCelula = 1f / tamCelula;
		this.proximo = new int[capacidade];
		this.celX = new int[capacidade];
		this.celZ = new int[capacidade];
	}

	private int celula(float v) {
		return (int) Math.floor(v * invCelula);
	}

	private static int balde(int cx, int cz) {
		return ((cx * 73856093) ^ (cz * 19349663)) & (BALDES - 1);
	}

	/** Reconstroi a grade com os objetos vivos do pool (indices do pool). */
	public void construir(Pool<? extends Object3D> pool) {
		Arrays.fill(cabeca, -1);
		for (int i = 0; i < pool.ativos(); i++) {
			Object3D o = pool.get(i);
			if (!o.vivo) {
				continue;
			}
			int cx = celula(o.x);
			int cz = celula(o.z);
			celX[i] = cx;
			celZ[i] = cz;
			int b = balde(cx, cz);
			proximo[i] = cabeca[b];
			cabeca[b] = i;
		}
	}

	/**
	 * Escreve em "saida" os indices dos objetos cujas celulas tocam o quadrado
	 * que envolve o circulo (x, z, raio). Sao CANDIDATOS: a fase estreita
	 * (teste exato) e feita por quem chamou.
	 */
	public int consultar(float x, float z, float raio, int[] saida) {
		int x0 = celula(x - raio);
		int x1 = celula(x + raio);
		int z0 = celula(z - raio);
		int z1 = celula(z + raio);
		int n = 0;
		for (int cx = x0; cx <= x1; cx++) {
			for (int cz = z0; cz <= z1; cz++) {
				for (int i = cabeca[balde(cx, cz)]; i != -1; i = proximo[i]) {
					// celulas diferentes podem cair no mesmo balde: filtra pela celula exata,
					// assim cada objeto aparece uma unica vez na resposta
					if (celX[i] != cx || celZ[i] != cz) {
						continue;
					}
					if (n < saida.length) {
						saida[n++] = i;
					}
				}
			}
		}
		return n;
	}
}
