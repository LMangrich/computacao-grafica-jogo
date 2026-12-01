package aula.ondas;

/**
 * Dados de cada tipo de inimigo (unidades do mundo e segundos).
 * Todos tem o mesmo comportamento; so mudam os numeros.
 */
public enum TipoInimigo {
	//          nome          vida  veloc. dano  raio   xp  massa
	RASTEJANTE("Rastejante", 10f,  2.2f,  5f,  0.35f,  1,  1.0f),
	VELOZ     ("Veloz",       6f,  3.6f,  4f,  0.25f,  1,  0.6f),
	BRUTO     ("Bruto",      45f,  1.5f, 10f,  0.55f,  3,  3.0f),
	ELITE     ("Elite",     400f,  1.8f, 20f,  0.95f, 25, 20.0f);

	public final String nome;
	public final float vida;
	public final float velocidade;
	/** Dano de contato no jogador. */
	public final float dano;
	public final float raio;
	/** Valor da gema que deixa ao morrer. */
	public final int xp;
	/** Usada na separacao entre inimigos e no knockback (mais pesado = empurrado menos). */
	public final float massa;

	TipoInimigo(String nome, float vida, float velocidade, float dano, float raio, int xp, float massa) {
		this.nome = nome;
		this.vida = vida;
		this.velocidade = velocidade;
		this.dano = dano;
		this.raio = raio;
		this.xp = xp;
		this.massa = massa;
	}
}
