package aula.obj;

/**
 * Gema de experiencia deixada por um inimigo morto.
 * Fica parada ate entrar no raio de coleta do jogador; a partir dai e
 * "atraida" (ima) e acelera em direcao a ele. O movimento e feito pelo
 * SistemaExperiencia, que conhece o jogador.
 */
public class GemaXP extends Object3D {
	public int valor;
	public boolean atraida;
	public float velocidade;
	public float anim;

	public GemaXP() {
		super(0, 0, 0);
		vivo = false;
	}

	public void iniciar(float x, float z, int valor) {
		this.x = x;
		this.z = z;
		this.y = 0.35f;
		this.raio = 0.25f;
		this.valor = valor;
		this.atraida = false;
		this.velocidade = 0;
		this.anim = (x * 7.31f + z * 3.17f) % 6.28f;
		this.vivo = true;
	}
}
