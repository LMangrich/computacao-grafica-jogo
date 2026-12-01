package aula.jogo;

/**
 * "Jogador robo" usado no benchmark de FPS: anda em circulos (o mundo e a camera
 * se movem o tempo todo), segura o botao de ataque e escolhe a primeira melhoria
 * quando sobe de nivel.
 */
public class Autopiloto {
	private float ang = 0f;
	private float espera = 0f;

	public void controlar(Mundo m, float dt) {
		ang += 0.6f * dt;
		m.jogador.entradaX = (float) Math.cos(ang);
		m.jogador.entradaZ = (float) Math.sin(ang);
		m.jogador.atacando = true; // segura o botao de ataque
		if (m.estado == EstadoJogo.LEVEL_UP) {
			espera += dt;
			if (espera > 0.1f) {
				m.escolher(0);
				espera = 0f;
			}
		}
	}
}
