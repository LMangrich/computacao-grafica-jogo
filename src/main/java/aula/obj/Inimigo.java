package aula.obj;

import aula.ondas.TipoInimigo;

/**
 * Inimigo: um unico comportamento, andar direto para o jogador.
 *
 *   direcao    = normalize(alvo.pos - pos)
 *   velocidade = direcao * tipo.velocidade   (+ empurrao do knockback, que decai)
 *
 * Nao ha pathfinding: a "inteligencia" e so este vetor recalculado a cada frame,
 * por isso o inimigo segue o jogador mesmo quando ele muda de direcao.
 */
public class Inimigo extends Object3D {
	private static int proximoId = 1;

	/** Identificador unico de cada nascimento (o objeto do pool e reaproveitado). */
	public int id;
	public TipoInimigo tipo;
	public float hp;
	public float hpMax;
	public float velocidade;
	public float dano;
	public float massa;
	public Object3D alvo;

	/** Direcao de perseguicao calculada no ultimo SimulaSe. */
	public float dirX;
	public float dirZ;

	/** Knockback (impulso / massa), decai exponencialmente. */
	public float empX;
	public float empZ;

	/** Tempo restante do "flash" branco depois de levar dano. */
	public float piscar;

	public Inimigo() {
		super(0, 0, 0);
		vivo = false;
	}

	public void iniciar(TipoInimigo tipo, float x, float z, float multVida, Object3D alvo) {
		this.id = proximoId++;
		this.tipo = tipo;
		this.x = x;
		this.z = z;
		this.y = 0;
		this.raio = tipo.raio;
		this.hpMax = tipo.vida * multVida;
		this.hp = hpMax;
		this.velocidade = tipo.velocidade;
		this.dano = tipo.dano;
		this.massa = tipo.massa;
		this.alvo = alvo;
		this.dirX = 0;
		this.dirZ = 0;
		this.empX = 0;
		this.empZ = 0;
		this.piscar = 0;
		this.vivo = true;
	}

	@Override
	public void SimulaSe(float dt) {
		float dx = alvo.x - x;
		float dz = alvo.z - z;
		float d2 = dx * dx + dz * dz;
		float passo = 0;
		if (d2 > 1e-10f) {
			float d = (float) Math.sqrt(d2);
			dirX = dx / d;
			dirZ = dz / d;
			// nao passa do centro do alvo (evita ficar oscilando em cima dele)
			passo = Math.min(velocidade * dt, d);
		} else {
			dirX = 0;
			dirZ = 0;
		}
		vx = dirX * velocidade + empX;
		vz = dirZ * velocidade + empZ;
		x += dirX * passo + empX * dt;
		z += dirZ * passo + empZ * dt;

		float decai = (float) Math.exp(-8f * dt);
		empX *= decai;
		empZ *= decai;
		if (piscar > 0) {
			piscar -= dt;
		}
	}

	/**
	 * Aplica dano e knockback (impulso dividido pela massa).
	 * @return true se o inimigo morreu com este golpe
	 */
	public boolean receberDano(float d, float impulsoX, float impulsoZ) {
		if (!vivo) {
			return false;
		}
		hp -= d;
		piscar = 0.1f;
		empX += impulsoX / massa;
		empZ += impulsoZ / massa;
		if (hp <= 0) {
			vivo = false;
			return true;
		}
		return false;
	}
}
