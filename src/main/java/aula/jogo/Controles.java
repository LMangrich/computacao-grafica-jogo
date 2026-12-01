package aula.jogo;

import static org.lwjgl.glfw.GLFW.*;

import org.lwjgl.glfw.GLFWKeyCallbackI;

/**
 * WASD ou setas movem; clique esquerdo ou Espaco ataca (cada arma respeita a sua
 * recarga); 1/2/3 escolhem a melhoria no LEVEL_UP; R recomeca depois do fim; ESC fecha.
 */
public class Controles implements GLFWKeyCallbackI {
	private final Jogo jogo;
	public final BotaoAtaque ataque = new BotaoAtaque();
	private boolean cima;
	private boolean baixo;
	private boolean esquerda;
	private boolean direita;

	public Controles(Jogo jogo) {
		this.jogo = jogo;
	}

	@Override
	public void invoke(long window, int key, int scancode, int action, int mods) {
		if (key == GLFW_KEY_ESCAPE && action == GLFW_RELEASE)
			glfwSetWindowShouldClose(window, true);

		// PRESS liga e RELEASE desliga cada direcao; REPEAT (tecla segurada) e ignorado.
		if (action == GLFW_REPEAT)
			return;
		boolean pressionada = (action == GLFW_PRESS);

		switch (key) {
			case GLFW_KEY_W, GLFW_KEY_UP -> cima = pressionada;
			case GLFW_KEY_S, GLFW_KEY_DOWN -> baixo = pressionada;
			case GLFW_KEY_A, GLFW_KEY_LEFT -> esquerda = pressionada;
			case GLFW_KEY_D, GLFW_KEY_RIGHT -> direita = pressionada;
			case GLFW_KEY_SPACE -> apertarAtaque(pressionada);
			case GLFW_KEY_1, GLFW_KEY_KP_1 -> { if (pressionada) jogo.escolher(0); }
			case GLFW_KEY_2, GLFW_KEY_KP_2 -> { if (pressionada) jogo.escolher(1); }
			case GLFW_KEY_3, GLFW_KEY_KP_3 -> { if (pressionada) jogo.escolher(2); }
			case GLFW_KEY_R -> { if (pressionada) jogo.reiniciarSeAcabou(); }
			case GLFW_KEY_F12 -> { if (pressionada) jogo.pedirCaptura(); }
			default -> { }
		}
	}

	/** Callback do mouse (registrado pelo Jogo): botao esquerdo = ataque. */
	public void botaoMouse(int botao, int acao) {
		if (botao == GLFW_MOUSE_BUTTON_LEFT && acao != GLFW_REPEAT) {
			apertarAtaque(acao == GLFW_PRESS);
		}
	}

	private void apertarAtaque(boolean pressionada) {
		if (pressionada) {
			ataque.pressionar();
		} else {
			ataque.soltar();
		}
	}

	/** -1 (esquerda) .. +1 (direita). */
	public float entradaX() {
		return (direita ? 1f : 0f) - (esquerda ? 1f : 0f);
	}

	/** -1 (cima na tela = -z) .. +1 (baixo na tela = +z). */
	public float entradaZ() {
		return (baixo ? 1f : 0f) - (cima ? 1f : 0f);
	}
}
