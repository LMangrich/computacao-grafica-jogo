package aula.jogo;

import static org.lwjgl.opengl.GL11.*;
import static org.lwjgl.opengl.GL20.glGetUniformLocation;
import static org.lwjgl.opengl.GL20.glUniformMatrix4fv;

import java.awt.Color;
import java.awt.Font;
import java.nio.FloatBuffer;
import java.util.ArrayList;
import java.util.List;

import org.lwjgl.BufferUtils;
import org.lwjgl.util.vector.Matrix4f;
import org.lwjgl.util.vector.Vector3f;

import aula.Model.VboQuad;
import aula.armas.Arma;
import aula.armas.TipoArma;
import aula.obj.Jogador;
import aula.progressao.Melhoria;
import aula.progressao.TipoPassiva;
import aula.shaders.ShaderProgram;
import aula.util.Texto;
import aula.util.Texturas;

/**
 * Interface 2D desenhada por cima do mundo com o MESMO shader: projection vira
 * uma projecao ortografica em pixels (origem no canto superior esquerdo) e
 * view vira a identidade. Os textos sao imagens geradas com java.awt.
 */
public class Hud {
	private static final Font FONTE = new Font(Font.SANS_SERIF, Font.BOLD, 20);
	private static final Font FONTE_PEQUENA = new Font(Font.SANS_SERIF, Font.PLAIN, 17);
	private static final Font FONTE_TITULO = new Font(Font.SANS_SERIF, Font.BOLD, 40);
	private static final Font FONTE_CARTA = new Font(Font.SANS_SERIF, Font.BOLD, 23);

	private VboQuad quad;
	private int locModel;
	private int locProj;
	private int locView;
	private final Matrix4f modelm = new Matrix4f();
	private final Matrix4f orto = new Matrix4f();
	private final Matrix4f identidade = new Matrix4f();
	private final FloatBuffer buffer = BufferUtils.createFloatBuffer(16);
	private final Vector3f vtmp = new Vector3f();

	private int texEscuro;
	private int texFundoBarra;
	private int texVida;
	private int texXp;
	private final int[] texArma = new int[TipoArma.values().length];
	private final Texto txtControles = new Texto(FONTE_PEQUENA, new Color(230, 230, 230));
	private final Texto txtCura = new Texto(FONTE, new Color(120, 240, 130));
	private int texPocao;

	private final Texto txtNivel = new Texto(FONTE, Color.WHITE);
	private final Texto txtTempo = new Texto(FONTE.deriveFont(26f), Color.WHITE);
	private final Texto txtInfo = new Texto(FONTE, Color.WHITE);
	private final Texto txtArmas = new Texto(FONTE_PEQUENA, new Color(200, 235, 255));
	private final Texto txtPassivas = new Texto(FONTE_PEQUENA, new Color(210, 255, 210));
	private final Texto txtTitulo = new Texto(FONTE_TITULO, new Color(255, 230, 120));
	private final Texto txtDica = new Texto(FONTE, Color.WHITE);
	private final Texto[] cartas = { new Texto(FONTE, Color.WHITE), new Texto(FONTE, Color.WHITE),
			new Texto(FONTE, Color.WHITE) };
	private final Texto painelFim = new Texto(FONTE, Color.WHITE);
	private List<Melhoria> opcoesDesenhadas = null;
	private EstadoJogo fimDesenhado = null;
	private float relogioTexto = 1f;

	public void carregar(ShaderProgram shader) {
		quad = new VboQuad();
		quad.load();
		texEscuro = Texturas.carregar(Texturas.solida(new Color(0, 0, 0, 165)));
		texFundoBarra = Texturas.carregar(Texturas.solida(new Color(15, 15, 20, 220)));
		texVida = Texturas.carregar(Texturas.solida(new Color(225, 50, 50)));
		texXp = Texturas.carregar(Texturas.solida(new Color(70, 150, 255)));
		texArma[TipoArma.VARINHA.ordinal()] = Texturas.carregar(Texturas.solida(new Color(90, 220, 255)));
		texArma[TipoArma.CHICOTE.ordinal()] = Texturas.carregar(Texturas.solida(new Color(255, 235, 140)));
		texArma[TipoArma.AURA.ordinal()] = Texturas.carregar(Texturas.solida(new Color(190, 140, 255)));
		texArma[TipoArma.FACA.ordinal()] = Texturas.carregar(Texturas.solida(new Color(225, 225, 235)));
		txtControles.definir("WASD: andar    Clique / Espaço: atacar");
		texPocao = Texturas.carregar(Texturas.pocao());
		locModel = glGetUniformLocation(shader.programID, "model");
		locProj = glGetUniformLocation(shader.programID, "projection");
		locView = glGetUniformLocation(shader.programID, "view");
	}

	public void desenhar(Mundo m, int w, int h, int fps, float dtReal) {
		// pixels -> NDC:  x' = 2x/w - 1,  y' = 1 - 2y/h
		orto.setIdentity();
		orto.m00 = 2f / w;
		orto.m11 = -2f / h;
		orto.m22 = -1f;
		orto.m30 = -1f;
		orto.m31 = 1f;
		identidade.setIdentity();
		enviar(locProj, orto);
		enviar(locView, identidade);

		glDisable(GL_DEPTH_TEST);
		glEnable(GL_BLEND);
		glBlendFunc(GL_SRC_ALPHA, GL_ONE_MINUS_SRC_ALPHA);

		Jogador j = m.jogador;

		// barra de experiencia no topo
		float fracXp = Math.min(1f, (float) m.experiencia.xp / m.experiencia.xpNecessario());
		retangulo(texFundoBarra, 0, 0, w, 16);
		retangulo(texXp, 0, 0, w * fracXp, 16);

		relogioTexto += dtReal;
		if (relogioTexto >= 0.25f) {
			relogioTexto = 0f;
			atualizarTextos(m, fps);
		}
		texto(txtNivel, 12, 22);

		// aviso de cura: pocao + "+N" embaixo do nivel; pisca no ultimo meio segundo e some
		if (j.tempoAvisoCura > 0f && (j.tempoAvisoCura > 0.5f || (int) (j.tempoAvisoCura * 10f) % 2 == 0)) {
			txtCura.definir("+" + Math.round(j.avisoCura));
			float yc = 22 + txtNivel.altura + 4;
			retangulo(texPocao, 12, yc, 28, 28);
			texto(txtCura, 44, yc + (28 - txtCura.altura) / 2f);
		}
		texto(txtTempo, (w - txtTempo.largura) / 2f, 20);
		texto(txtInfo, w - txtInfo.largura - 12, 22);
		texto(txtArmas, 12, h - 58);
		texto(txtPassivas, 12, h - 32);

		// vida embaixo do personagem (a camera e travada nele: centro da tela)
		float bw = 84;
		float bh = 9;
		float bx = w / 2f - bw / 2f;
		float by = h / 2f + 40;
		retangulo(texFundoBarra, bx - 2, by - 2, bw + 4, bh + 4);
		retangulo(texVida, bx, by, bw * Math.max(0f, j.hp / j.hpMax), bh);

		// recarga de cada arma de clique, na cor dela: barra cheia = pronta para o proximo clique
		// (a Aura age sozinha, entao nao tem barra)
		float ay = by + bh + 6;
		for (int i = 0; i < j.armas.size(); i++) {
			Arma a = j.armas.get(i);
			if (a.tipo.automatica) {
				continue;
			}
			retangulo(texFundoBarra, bx - 2, ay - 1, bw + 4, 7);
			retangulo(texArma[a.tipo.ordinal()], bx, ay, bw * a.prontidao(j), 5);
			ay += 9;
		}
		texto(txtControles, w - txtControles.largura - 12, h - 32);

		switch (m.estado) {
			case LEVEL_UP -> desenharLevelUp(m, w, h);
			case GAME_OVER, VICTORY -> desenharFim(m, w, h);
			default -> {
				opcoesDesenhadas = null;
				fimDesenhado = null;
			}
		}

		glDisable(GL_BLEND);
		glEnable(GL_DEPTH_TEST);
	}

	private void atualizarTextos(Mundo m, int fps) {
		txtNivel.definir("Nível " + m.experiencia.nivel);
		txtTempo.definir(relogio(m.tempo) + " / " + relogio(m.duracaoAlvo));
		txtInfo.definir("Abates " + m.abates + "    FPS " + fps);

		StringBuilder sb = new StringBuilder("Armas (" + m.jogador.armas.size() + "/" + Jogador.MAX_ARMAS + "): ");
		for (int i = 0; i < m.jogador.armas.size(); i++) {
			Arma a = m.jogador.armas.get(i);
			sb.append(i > 0 ? "  ·  " : "").append(a.tipo.nome).append(" Nv ").append(a.nivel);
		}
		txtArmas.definir(sb.toString());

		StringBuilder sp = new StringBuilder("Itens: ");
		boolean algum = false;
		for (TipoPassiva p : TipoPassiva.values()) {
			int nv = m.jogador.nivel(p);
			if (nv > 0) {
				sp.append(algum ? "  ·  " : "").append(p.nome).append(" Nv ").append(nv);
				algum = true;
			}
		}
		txtPassivas.definir(algum ? sp.toString() : "Itens: nenhum");
	}

	private void desenharLevelUp(Mundo m, int w, int h) {
		retangulo(texEscuro, 0, 0, w, h);
		if (m.opcoes != opcoesDesenhadas) {
			opcoesDesenhadas = m.opcoes;
			txtTitulo.definir("Subiu para o nível " + m.experiencia.nivel + "!");
			txtDica.definir("Escolha uma melhoria com as teclas 1, 2 ou 3");
			for (int i = 0; i < m.opcoes.size(); i++) {
				cartas[i].definirImagem(carta(m.opcoes.get(i), i));
			}
		}
		texto(txtTitulo, (w - txtTitulo.largura) / 2f, h * 0.16f);
		texto(txtDica, (w - txtDica.largura) / 2f, h * 0.16f + txtTitulo.altura + 6);

		int n = m.opcoes.size();
		float cw = 300;
		float ch = 200;
		float gap = 28;
		float total = n * cw + (n - 1) * gap;
		float escala = Math.min(1f, (w - 40) / total);
		float x = (w - total * escala) / 2f;
		float y = h * 0.38f;
		for (int i = 0; i < n; i++) {
			retangulo(cartas[i].textura, x, y, cw * escala, ch * escala);
			x += (cw + gap) * escala;
		}
	}

	private static java.awt.image.BufferedImage carta(Melhoria op, int indice) {
		// "default" = PASSIVA (item); evita o falso erro de switch incompleto no editor
		Color borda = switch (op.tipo()) {
			case NOVA_ARMA -> new Color(255, 205, 70);
			case NIVEL_ARMA -> new Color(90, 200, 255);
			default -> new Color(110, 225, 120);
		};
		String etiqueta = "[" + (indice + 1) + "]  " + switch (op.tipo()) {
			case NOVA_ARMA -> "ARMA NOVA";
			case NIVEL_ARMA -> "MELHORAR ARMA";
			default -> "ITEM";
		};
		return Texturas.painel(300, 200, borda, etiqueta, op.titulo(), FONTE_CARTA, op.descricao().split("\n"),
				FONTE_PEQUENA);
	}

	private void desenharFim(Mundo m, int w, int h) {
		retangulo(texEscuro, 0, 0, w, h);
		if (fimDesenhado != m.estado) {
			fimDesenhado = m.estado;
			boolean venceu = m.estado == EstadoJogo.VICTORY;
			List<String> linhas = new ArrayList<>();
			linhas.add("Tempo: " + relogio(m.tempo) + "    Nível: " + m.experiencia.nivel + "    Abates: " + m.abates);
			for (TipoArma t : TipoArma.values()) {
				if (m.estatisticas.acertos(t) > 0) {
					linhas.add(String.format("%s: %d acertos, %.0f de dano, %d abates", t.nome,
							m.estatisticas.acertos(t), m.estatisticas.dano(t), m.estatisticas.abates(t)));
				}
			}
			linhas.add(" ");
			linhas.add("R = jogar de novo    ESC = sair");
			int altura = 86 + 23 * linhas.size(); // titulo + uma linha de texto por item
			painelFim.definirImagem(Texturas.painel(560, altura,
					venceu ? new Color(255, 215, 90) : new Color(230, 70, 70), null,
					venceu ? "VITÓRIA! Você sobreviveu." : "FIM DE JOGO", FONTE_TITULO.deriveFont(32f),
					linhas.toArray(new String[0]), FONTE_PEQUENA));
		}
		float pw = painelFim.largura;
		float ph = painelFim.altura;
		float escala = Math.min(1f, (w - 40) / pw);
		retangulo(painelFim.textura, (w - pw * escala) / 2f, (h - ph * escala) / 2f, pw * escala, ph * escala);
	}

	private static String relogio(float segundos) {
		int s = (int) segundos;
		return String.format("%02d:%02d", s / 60, s % 60);
	}

	private void texto(Texto t, float x, float y) {
		if (t.textura != -1) {
			retangulo(t.textura, x, y, t.largura, t.altura);
		}
	}

	/** Retangulo em pixels, (x, y) = canto superior esquerdo. */
	private void retangulo(int tex, float x, float y, float w, float h) {
		if (w <= 0 || h <= 0) {
			return;
		}
		glBindTexture(GL_TEXTURE_2D, tex);
		modelm.setIdentity();
		vtmp.set(x + w / 2f, y + h / 2f, 0f);
		modelm.translate(vtmp);
		vtmp.set(w / 2f, -h / 2f, 1f); // -h: o eixo y da tela cresce para baixo
		modelm.scale(vtmp);
		enviar(locModel, modelm);
		quad.draw();
	}

	private void enviar(int loc, Matrix4f m) {
		buffer.clear();
		m.storeTranspose(buffer);
		buffer.flip();
		glUniformMatrix4fv(loc, false, buffer);
	}

	public void liberar() {
		txtNivel.liberar();
		txtTempo.liberar();
		txtInfo.liberar();
		txtArmas.liberar();
		txtPassivas.liberar();
		txtTitulo.liberar();
		txtDica.liberar();
		for (Texto c : cartas) {
			c.liberar();
		}
		painelFim.liberar();
		txtControles.liberar();
		txtCura.liberar();
	}
}
