package aula.obj;

import aula.armas.TipoArma;

/**
 * Hitbox parada do Chicote: um retangulo orientado (OBB) no plano XZ que existe
 * por poucos frames (0,15 s). Centro em (x, z), eixo longo = (dirX, dirZ).
 *
 * Cada inimigo so pode ser atingido uma vez por golpe, mesmo que fique dentro
 * do retangulo por varios frames: os ids ja atingidos ficam na lista abaixo.
 */
public class Golpe extends Object3D {
	public TipoArma origem;
	public float dirX;
	public float dirZ;
	public float meioComprimento;
	public float meiaLargura;
	public float dano;
	public float impulso;
	public float vida;
	public float duracao;

	private final int[] atingidos = new int[256];
	private int nAtingidos;

	public Golpe() {
		super(0, 0, 0);
		vivo = false;
	}

	public void iniciar(TipoArma origem, float cx, float cz, float dirX, float dirZ, float meioComprimento,
			float meiaLargura, float dano, float duracao, float impulso) {
		this.origem = origem;
		this.x = cx;
		this.z = cz;
		this.y = 0.35f;
		this.dirX = dirX;
		this.dirZ = dirZ;
		this.meioComprimento = meioComprimento;
		this.meiaLargura = meiaLargura;
		// raio do circulo que envolve o retangulo: usado so na fase larga (grade)
		this.raio = (float) Math.sqrt(meioComprimento * meioComprimento + meiaLargura * meiaLargura);
		this.dano = dano;
		this.duracao = duracao;
		this.vida = duracao;
		this.impulso = impulso;
		this.nAtingidos = 0;
		this.vivo = true;
	}

	@Override
	public void SimulaSe(float dt) {
		vida -= dt;
		if (vida <= 0) {
			vivo = false;
		}
	}

	/** false se este inimigo ja levou este golpe (ou se a lista encheu: nunca da dano em dobro). */
	public boolean podeAtingir(int idInimigo) {
		if (nAtingidos >= atingidos.length) {
			return false;
		}
		for (int i = 0; i < nAtingidos; i++) {
			if (atingidos[i] == idInimigo) {
				return false;
			}
		}
		return true;
	}

	public void marcarAtingido(int idInimigo) {
		if (nAtingidos < atingidos.length) {
			atingidos[nAtingidos++] = idInimigo;
		}
	}
}
