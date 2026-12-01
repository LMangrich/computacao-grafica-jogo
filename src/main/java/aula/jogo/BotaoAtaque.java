package aula.jogo;

/**
 * Estado do botao de ataque (clique esquerdo e Espaco).
 *
 * O teclado/mouse chegam por eventos, mas o jogo le a entrada uma vez por frame.
 * Um clique rapido (apertou e soltou antes do proximo frame) seria perdido se so
 * guardassemos "esta apertado?". Por isso cada aperto deixa um clique pendente,
 * que vale para o proximo frame mesmo que o botao ja tenha sido solto.
 * O contador permite usar mouse e Espaco ao mesmo tempo sem um soltar o outro.
 */
public class BotaoAtaque {
	private int segurados = 0;
	private boolean cliquePendente = false;

	public void pressionar() {
		segurados++;
		cliquePendente = true;
	}

	public void soltar() {
		if (segurados > 0) {
			segurados--;
		}
	}

	/** Chamado uma vez por frame: true se o botao esta segurado ou foi clicado desde o ultimo frame. */
	public boolean consumir() {
		boolean ativo = segurados > 0 || cliquePendente;
		cliquePendente = false;
		return ativo;
	}
}
