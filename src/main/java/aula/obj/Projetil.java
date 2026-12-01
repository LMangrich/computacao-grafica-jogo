package aula.obj;

import aula.armas.TipoArma;

/**
 * Projetil das armas Varinha e Faca. Anda em linha reta e morre ao acabar
 * a perfuracao (quantos inimigos atravessa) ou o tempo de vida.
 *
 * Guarda a posicao do frame anterior (xAnt, zAnt): a Colisoes testa o SEGMENTO
 * percorrido no frame contra cada inimigo, entao um tiro rapido nao "pula" um
 * inimigo entre dois frames (tunelamento, ver README do trab_movimentacao_M2).
 */
public class Projetil extends Object3D {
	public TipoArma origem;
	public float dano;
	public float vida;
	public float impulso;
	public int perfuracao;
	public float dirX;
	public float dirZ;
	public float xAnt;
	public float zAnt;
	public float ang;

	private final int[] atingidos = new int[8];
	private int nAtingidos;

	public Projetil() {
		super(0, 0, 0);
		vivo = false;
	}

	public void iniciar(TipoArma origem, float x, float z, float dirX, float dirZ, float velocidade, float raio,
			float dano, float duracao, int perfuracao, float impulso) {
		this.origem = origem;
		this.x = x;
		this.z = z;
		this.y = 0.6f;
		this.xAnt = x;
		this.zAnt = z;
		this.dirX = dirX;
		this.dirZ = dirZ;
		this.vx = dirX * velocidade;
		this.vz = dirZ * velocidade;
		this.raio = raio;
		this.dano = dano;
		this.vida = duracao;
		this.perfuracao = perfuracao;
		this.impulso = impulso;
		this.ang = 0;
		this.nAtingidos = 0;
		this.vivo = true;
	}

	@Override
	public void SimulaSe(float dt) {
		xAnt = x;
		zAnt = z;
		x += vx * dt;
		z += vz * dt;
		ang += 12f * dt;
		vida -= dt;
		if (vida <= 0) {
			vivo = false;
		}
	}

	/** Um projetil que atravessa inimigos nao pode acertar o mesmo duas vezes. */
	public boolean jaAtingiu(int idInimigo) {
		for (int i = 0; i < nAtingidos; i++) {
			if (atingidos[i] == idInimigo) {
				return true;
			}
		}
		return false;
	}

	public void marcarAtingido(int idInimigo) {
		if (nAtingidos < atingidos.length) {
			atingidos[nAtingidos++] = idInimigo;
		}
	}
}
