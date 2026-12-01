package aula.obj;

/**
 * Base de tudo que existe no mundo (jogador, inimigos, projeteis, gemas...).
 *
 * O jogo e 2D no plano do chao (XZ); y e so a altura usada no desenho.
 * Por isso a colisao virou circulo x circulo no plano XZ: a mesma ideia da
 * esfera envolvente do trab_movimentacao_M2, com uma coordenada a menos.
 *
 * Diferenca para o trabalho anterior: Object3D nao chama OpenGL. Quem desenha
 * e a Cena; assim toda a simulacao roda nos testes sem abrir janela.
 */
public class Object3D {
	public float x;
	public float y;
	public float z;

	public float vx = 0;
	public float vy = 0;
	public float vz = 0;

	/** Raio do circulo de colisao no plano XZ. */
	public float raio = 0;

	/** false = morreu; o Pool devolve o objeto para reuso no fim do frame. */
	public boolean vivo = true;

	public Object3D(float x, float y, float z) {
		this.x = x;
		this.y = y;
		this.z = z;
	}

	/** Avanca a simulacao em dt segundos. */
	public void SimulaSe(float dt) {
	}

	public float getRaioColisao() {
		return raio;
	}

	/**
	 * Teste circulo-circulo: ha colisao se d < r1 + r2.
	 * Sem raiz quadrada: d^2 < (r1 + r2)^2 (equivalente, pois os dois lados sao >= 0).
	 */
	public boolean colideCom(Object3D outro) {
		float dx = x - outro.x;
		float dz = z - outro.z;
		float somaRaios = getRaioColisao() + outro.getRaioColisao();
		return dx * dx + dz * dz < somaRaios * somaRaios;
	}

	/** Distancia ao quadrado no plano XZ. */
	public float distancia2(Object3D outro) {
		float dx = x - outro.x;
		float dz = z - outro.z;
		return dx * dx + dz * dz;
	}
}
