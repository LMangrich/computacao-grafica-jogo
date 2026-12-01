package aula.progressao;

import java.util.Arrays;

import aula.armas.TipoArma;

/**
 * Contadores da partida. Cada acerto de arma passa por aqui (Colisoes.aplicarDano),
 * o que permite aos testes conferir que cada acerto teve exatamente o dano esperado
 * (danoMinAcerto == danoMaxAcerto == dano do nivel * multDano).
 */
public class Estatisticas {
	private static final int N = TipoArma.values().length;

	public final int[] acertos = new int[N];
	public final double[] dano = new double[N];
	public final int[] abates = new int[N];
	public final float[] danoMinAcerto = new float[N];
	public final float[] danoMaxAcerto = new float[N];

	public float danoRecebido = 0;
	public int golpesRecebidos = 0;
	/** Soma do XP de todos os inimigos mortos (= XP coletado + XP ainda no chao). */
	public int xpSolto = 0;

	public Estatisticas() {
		Arrays.fill(danoMinAcerto, Float.POSITIVE_INFINITY);
		Arrays.fill(danoMaxAcerto, Float.NEGATIVE_INFINITY);
	}

	public void registrarAcerto(TipoArma arma, float d, boolean matou) {
		int i = arma.ordinal();
		acertos[i]++;
		dano[i] += d;
		danoMinAcerto[i] = Math.min(danoMinAcerto[i], d);
		danoMaxAcerto[i] = Math.max(danoMaxAcerto[i], d);
		if (matou) {
			abates[i]++;
		}
	}

	public int acertos(TipoArma a) {
		return acertos[a.ordinal()];
	}

	public double dano(TipoArma a) {
		return dano[a.ordinal()];
	}

	public int abates(TipoArma a) {
		return abates[a.ordinal()];
	}
}
