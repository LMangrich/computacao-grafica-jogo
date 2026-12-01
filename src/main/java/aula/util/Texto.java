package aula.util;

import static org.lwjgl.opengl.GL11.glDeleteTextures;

import java.awt.Color;
import java.awt.Font;
import java.awt.image.BufferedImage;

/**
 * Texto do HUD guardado numa textura. So gera uma textura nova quando a
 * string muda (o relogio muda 1 vez por segundo, nao a cada frame).
 */
public class Texto {
	public int textura = -1;
	public int largura;
	public int altura;
	private String atual;
	private final Font fonte;
	private final Color cor;

	public Texto(Font fonte, Color cor) {
		this.fonte = fonte;
		this.cor = cor;
	}

	public void definir(String s) {
		if (s.equals(atual)) {
			return;
		}
		atual = s;
		trocar(Texturas.texto(s, fonte, cor));
	}

	public void definirImagem(BufferedImage img) {
		atual = null;
		trocar(img);
	}

	private void trocar(BufferedImage img) {
		liberar();
		textura = TextureLoader.loadTexture(img);
		largura = img.getWidth();
		altura = img.getHeight();
	}

	public void liberar() {
		if (textura != -1) {
			glDeleteTextures(textura);
			textura = -1;
		}
	}
}
