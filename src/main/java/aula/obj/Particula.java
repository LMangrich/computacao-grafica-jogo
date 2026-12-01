package aula.obj;

import java.util.Random;

import aula.ondas.TipoInimigo;

/**
 * Fragmento da explosao quando um inimigo morre (mesma ideia do
 * trab_movimentacao_M2, agora reaproveitado por um Pool).
 * Sai em direcao aleatoria, cai com gravidade, quica no chao e encolhe ate sumir.
 */
public class Particula extends Object3D {
	static final float GRAVIDADE = -12f;

	/** Define a cor (textura do inimigo que explodiu). */
	public TipoInimigo tipo;
	public float raioInicial;
	public float ang;
	public float rotvel;
	public float vida;
	public float vidaMax;

	public Particula() {
		super(0, 0, 0);
		vivo = false;
	}

	public void iniciar(float x, float y, float z, float r, TipoInimigo tipo, Random rnd) {
		this.x = x;
		this.y = y;
		this.z = z;
		this.raio = r;
		this.raioInicial = r;
		this.tipo = tipo;
		float theta = rnd.nextFloat() * 2f * (float) Math.PI;
		float vel = 2f + rnd.nextFloat() * 3f;
		this.vx = vel * (float) Math.cos(theta);
		this.vz = vel * (float) Math.sin(theta);
		this.vy = 3f + rnd.nextFloat() * 3f;
		this.ang = 0;
		this.rotvel = 5f + rnd.nextFloat() * 10f;
		this.vidaMax = 0.4f + rnd.nextFloat() * 0.3f;
		this.vida = vidaMax;
		this.vivo = true;
	}

	@Override
	public void SimulaSe(float dt) {
		vy += GRAVIDADE * dt;
		x += vx * dt;
		y += vy * dt;
		z += vz * dt;
		if (y < raio) {
			y = raio;
			vy = -vy * 0.4f;
		}
		ang += rotvel * dt;
		vida -= dt;
		raio = raioInicial * Math.max(vida / vidaMax, 0f);
		if (vida <= 0) {
			vivo = false;
		}
	}
}
