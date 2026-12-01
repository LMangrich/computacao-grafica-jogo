package aula.util;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.util.Random;

/**
 * Texturas "placeholder" geradas por codigo (BufferedImage) e enviadas ao
 * OpenGL pelo TextureLoader do trabalho anterior. Assim o jogo nao depende de
 * arquivos de arte alem do modelo do jogador.
 */
public final class Texturas {
	private Texturas() {
	}

	public static int carregar(BufferedImage img) {
		return TextureLoader.loadTexture(img);
	}

	/** Cor lisa. */
	public static BufferedImage solida(Color c) {
		BufferedImage img = new BufferedImage(4, 4, BufferedImage.TYPE_INT_ARGB);
		Graphics2D g = img.createGraphics();
		g.setColor(c);
		g.fillRect(0, 0, 4, 4);
		g.dispose();
		return img;
	}

	/**
	 * Cor com borda escura e brilho no meio: como o shader nao tem iluminacao,
	 * a borda e o que deixa as arestas do cubo visiveis.
	 */
	public static BufferedImage bloco(Color c) {
		int t = 32;
		BufferedImage img = new BufferedImage(t, t, BufferedImage.TYPE_INT_ARGB);
		Graphics2D g = img.createGraphics();
		g.setColor(c.darker().darker());
		g.fillRect(0, 0, t, t);
		g.setColor(c);
		g.fillRect(3, 3, t - 6, t - 6);
		g.setColor(c.brighter());
		g.fillRect(8, 8, t - 16, t - 16);
		g.dispose();
		return img;
	}

	/** Tile do chao: grama com ruido e uma linha fina na borda (a grade mostra o chao rolando). */
	public static BufferedImage chao(Color base, long semente) {
		int t = 128;
		Random rnd = new Random(semente);
		BufferedImage img = new BufferedImage(t, t, BufferedImage.TYPE_INT_ARGB);
		for (int y = 0; y < t; y++) {
			for (int x = 0; x < t; x++) {
				int v = rnd.nextInt(17) - 8;
				img.setRGB(x, y, new Color(clamp(base.getRed() + v), clamp(base.getGreen() + v * 2),
						clamp(base.getBlue() + v)).getRGB());
			}
		}
		Graphics2D g = img.createGraphics();
		g.setColor(new Color(0, 0, 0, 60));
		g.drawRect(0, 0, t - 1, t - 1);
		g.setColor(new Color(base.getRed() + 25, base.getGreen() + 35, base.getBlue() + 20));
		for (int i = 0; i < 18; i++) { // tufos de grama
			int x = rnd.nextInt(t - 8) + 4;
			int y = rnd.nextInt(t - 8) + 4;
			g.drawLine(x, y, x - 2, y - 5);
			g.drawLine(x, y, x + 2, y - 5);
		}
		g.dispose();
		return img;
	}

	/** Disco com transparencia: alfaCentro no meio e anel mais forte na borda. */
	public static BufferedImage circulo(Color cor, int alfaCentro, int alfaBorda) {
		int t = 256;
		BufferedImage img = new BufferedImage(t, t, BufferedImage.TYPE_INT_ARGB);
		float c = (t - 1) / 2f;
		for (int y = 0; y < t; y++) {
			for (int x = 0; x < t; x++) {
				float d = (float) Math.hypot(x - c, y - c) / c; // 0 no centro, 1 na borda
				int a;
				if (d > 1f) {
					a = 0;
				} else if (d > 0.92f) {
					a = alfaBorda;
				} else {
					a = (int) (alfaCentro * (0.6f + 0.4f * d));
				}
				img.setRGB(x, y, new Color(cor.getRed(), cor.getGreen(), cor.getBlue(), a).getRGB());
			}
		}
		return img;
	}

	/** Anel com bordas suaves (onda de choque): so a faixa perto da borda e visivel. */
	public static BufferedImage anel(Color cor, float espessura, int alfa) {
		int t = 256;
		BufferedImage img = new BufferedImage(t, t, BufferedImage.TYPE_INT_ARGB);
		float c = (t - 1) / 2f;
		float meio = 1f - espessura / 2f; // centro da faixa
		for (int y = 0; y < t; y++) {
			for (int x = 0; x < t; x++) {
				float d = (float) Math.hypot(x - c, y - c) / c;
				float k = 1f - Math.abs(d - meio) / (espessura / 2f); // 1 no meio da faixa, 0 nas bordas
				int a = (d > 1f || k <= 0f) ? 0 : (int) (alfa * Math.min(1f, k * 1.5f));
				img.setRGB(x, y, new Color(cor.getRed(), cor.getGreen(), cor.getBlue(), a).getRGB());
			}
		}
		return img;
	}

	/** Icone de pocao vermelha (aviso de cura no HUD). */
	public static BufferedImage pocao() {
		int t = 64;
		BufferedImage img = new BufferedImage(t, t, BufferedImage.TYPE_INT_ARGB);
		Graphics2D g = suave(img.createGraphics());
		java.awt.geom.Ellipse2D corpo = new java.awt.geom.Ellipse2D.Float(10, 20, 44, 40);
		// vidro
		g.setColor(new Color(215, 230, 245, 210));
		g.fillRect(24, 10, 16, 14);
		g.fill(corpo);
		// liquido vermelho na parte de baixo do frasco
		g.setClip(corpo);
		g.setColor(new Color(225, 35, 55));
		g.fillRect(0, 31, t, t);
		g.setClip(null);
		// brilho
		g.setColor(new Color(255, 255, 255, 190));
		g.fillOval(18, 30, 8, 13);
		// contorno
		g.setStroke(new BasicStroke(3f));
		g.setColor(new Color(35, 25, 40));
		g.draw(corpo);
		g.drawRect(24, 10, 16, 12);
		// rolha
		g.setColor(new Color(160, 105, 60));
		g.fillRoundRect(25, 2, 14, 10, 5, 5);
		g.dispose();
		return img;
	}

	/** Sombra redonda que esmaece para fora. */
	public static BufferedImage sombra() {
		int t = 64;
		BufferedImage img = new BufferedImage(t, t, BufferedImage.TYPE_INT_ARGB);
		float c = (t - 1) / 2f;
		for (int y = 0; y < t; y++) {
			for (int x = 0; x < t; x++) {
				float d = (float) Math.hypot(x - c, y - c) / c;
				int a = d >= 1f ? 0 : (int) (120 * (1f - d * d));
				img.setRGB(x, y, new Color(0, 0, 0, a).getRGB());
			}
		}
		return img;
	}

	/** Uma linha de texto com sombra, fundo transparente. */
	public static BufferedImage texto(String s, Font fonte, Color cor) {
		BufferedImage medida = new BufferedImage(1, 1, BufferedImage.TYPE_INT_ARGB);
		Graphics2D gm = medida.createGraphics();
		gm.setFont(fonte);
		FontMetrics fm = gm.getFontMetrics();
		int w = Math.max(1, fm.stringWidth(s)) + 6;
		int h = fm.getHeight() + 4;
		gm.dispose();

		BufferedImage img = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
		Graphics2D g = suave(img.createGraphics());
		g.setFont(fonte);
		g.setColor(new Color(0, 0, 0, 200));
		g.drawString(s, 4, fm.getAscent() + 3);
		g.setColor(cor);
		g.drawString(s, 2, fm.getAscent() + 1);
		g.dispose();
		return img;
	}

	/** Painel com titulo, linhas de texto e borda colorida (cartas de melhoria e tela final). */
	public static BufferedImage painel(int w, int h, Color borda, String etiqueta, String titulo, Font fonteTitulo,
			String[] linhas, Font fonteLinhas) {
		BufferedImage img = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
		Graphics2D g = suave(img.createGraphics());
		g.setColor(new Color(22, 24, 34, 240));
		g.fillRoundRect(2, 2, w - 4, h - 4, 22, 22);
		g.setStroke(new BasicStroke(4f));
		g.setColor(borda);
		g.drawRoundRect(3, 3, w - 7, h - 7, 22, 22);

		int y = 14;
		if (etiqueta != null) {
			g.setFont(fonteLinhas.deriveFont(Font.BOLD));
			FontMetrics fm = g.getFontMetrics();
			int ew = fm.stringWidth(etiqueta) + 16;
			g.setColor(borda);
			g.fillRoundRect(14, y, ew, fm.getHeight() + 4, 10, 10);
			g.setColor(new Color(20, 20, 28));
			g.drawString(etiqueta, 22, y + fm.getAscent() + 2);
			y += fm.getHeight() + 14;
		}

		g.setFont(fonteTitulo);
		g.setColor(Color.WHITE);
		FontMetrics ft = g.getFontMetrics();
		g.drawString(titulo, 16, y + ft.getAscent());
		y += ft.getHeight() + 8;

		g.setFont(fonteLinhas);
		g.setColor(new Color(210, 214, 225));
		FontMetrics fl = g.getFontMetrics();
		for (String linha : linhas) {
			for (String parte : quebrar(linha, fl, w - 32)) {
				g.drawString(parte, 16, y + fl.getAscent());
				y += fl.getHeight();
			}
		}
		g.dispose();
		return img;
	}

	private static java.util.List<String> quebrar(String texto, FontMetrics fm, int largura) {
		java.util.List<String> partes = new java.util.ArrayList<>();
		StringBuilder atual = new StringBuilder();
		for (String palavra : texto.split(" ")) {
			String teste = atual.length() == 0 ? palavra : atual + " " + palavra;
			if (fm.stringWidth(teste) > largura && atual.length() > 0) {
				partes.add(atual.toString());
				atual = new StringBuilder(palavra);
			} else {
				atual = new StringBuilder(teste);
			}
		}
		partes.add(atual.toString());
		return partes;
	}

	private static Graphics2D suave(Graphics2D g) {
		g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
		g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
		return g;
	}

	private static int clamp(int v) {
		return Math.max(0, Math.min(255, v));
	}
}
