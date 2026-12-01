package aula.jogo;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/** O botao de ataque transforma eventos do mouse/teclado em "atacando neste frame". */
class BotaoAtaqueTest {

	@Test
	@DisplayName("sem clique, nunca ataca")
	void parado() {
		BotaoAtaque b = new BotaoAtaque();
		for (int i = 0; i < 10; i++) {
			assertFalse(b.consumir());
		}
	}

	@Test
	@DisplayName("clique rapido (apertou e soltou entre dois frames) ainda vale para um frame")
	void cliqueRapidoNaoSePerde() {
		BotaoAtaque b = new BotaoAtaque();
		b.pressionar();
		b.soltar();
		assertTrue(b.consumir());
		assertFalse(b.consumir(), "vale so para um frame");
	}

	@Test
	@DisplayName("segurado vale em todos os frames ate soltar")
	void segurado() {
		BotaoAtaque b = new BotaoAtaque();
		b.pressionar();
		for (int i = 0; i < 5; i++) {
			assertTrue(b.consumir());
		}
		b.soltar();
		assertFalse(b.consumir());
	}

	@Test
	@DisplayName("mouse e Espaco juntos: soltar um nao solta o outro")
	void duasFontes() {
		BotaoAtaque b = new BotaoAtaque();
		b.pressionar(); // mouse
		b.pressionar(); // espaco
		b.soltar(); // solta o mouse
		assertTrue(b.consumir());
		assertTrue(b.consumir(), "espaco continua segurado");
		b.soltar();
		assertFalse(b.consumir());
		b.soltar(); // soltar a mais nao deixa o contador negativo
		b.pressionar();
		b.soltar();
		assertTrue(b.consumir());
		assertFalse(b.consumir());
	}
}
