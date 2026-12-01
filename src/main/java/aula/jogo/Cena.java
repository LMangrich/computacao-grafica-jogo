package aula.jogo;

import static org.lwjgl.opengl.GL11.*;
import static org.lwjgl.opengl.GL13.GL_TEXTURE0;
import static org.lwjgl.opengl.GL13.glActiveTexture;
import static org.lwjgl.opengl.GL20.glGetUniformLocation;
import static org.lwjgl.opengl.GL20.glUniformMatrix4fv;

import java.awt.Color;
import java.nio.FloatBuffer;

import org.lwjgl.BufferUtils;
import org.lwjgl.util.vector.Matrix4f;
import org.lwjgl.util.vector.Vector3f;

import aula.Model.Model;
import aula.Model.VboCube;
import aula.Model.VboQuad;
import aula.armas.Arma;
import aula.armas.Aura;
import aula.armas.TipoArma;
import aula.obj.GemaXP;
import aula.obj.Golpe;
import aula.obj.Inimigo;
import aula.obj.Jogador;
import aula.obj.ObjModel;
import aula.obj.Particula;
import aula.obj.Projetil;
import aula.ondas.TipoInimigo;
import aula.shaders.ShaderProgram;
import aula.util.Recursos;
import aula.util.TextureLoader;
import aula.util.Texturas;

/**
 * Modelos, texturas e o desenho do Mundo. E a unica parte do mundo 3D que
 * chama OpenGL. Modelos placeholder: jogador = x-35 (ObjModel do trabalho
 * anterior), elite = tank.obj, demais inimigos/projeteis/gemas = VboCube.
 */
public class Cena {
	public static final float TAM_TILE = 4f;
	private static final float ESCALA_JOGADOR = 0.012f;
	private static final float ESCALA_ELITE = 0.0115f;
	private static final float MEIO_PI = (float) (Math.PI / 2);
	private static final Vector3f EIXO_X = new Vector3f(1, 0, 0);
	private static final Vector3f EIXO_Y = new Vector3f(0, 1, 0);

	private ObjModel modeloJogador;
	private ObjModel modeloElite;
	private VboCube cubo;
	private VboQuad quad;

	private int texJogador;
	private int texChaoA;
	private int texChaoB;
	private int texBranca;
	private int texGolpe;
	private int texAura;
	private int texOnda;
	private int texSombra;
	/** Espessura do anel da onda de choque (fracao do raio). */
	private static final float ESPESSURA_ONDA = 0.25f;
	private final int[] texInimigo = new int[TipoInimigo.values().length];
	private final int[] texArma = new int[TipoArma.values().length];
	private final int[] texGema = new int[3];

	private int locModel;
	private int texAtual = -1;
	private final Matrix4f modelm = new Matrix4f();
	private final FloatBuffer buffer = BufferUtils.createFloatBuffer(16);
	private final Vector3f vtmp = new Vector3f();
	/** Chamadas de desenho no ultimo frame (informativo). */
	public int desenhos;

	public void carregar(ShaderProgram shader) {
		modeloJogador = new ObjModel();
		modeloJogador.loadObj(Recursos.caminho("x-35_obj.obj"));
		modeloJogador.load();
		modeloElite = new ObjModel();
		modeloElite.loadObj(Recursos.caminho("tank.obj"));
		modeloElite.load();
		System.out.println("Faces: jogador " + modeloJogador.f.size() + ", elite " + modeloElite.f.size());

		cubo = new VboCube();
		cubo.load();
		quad = new VboQuad();
		quad.load();

		texJogador = TextureLoader.loadTexture(TextureLoader.loadImage(Recursos.caminho("x35text.jpg")));
		texChaoA = Texturas.carregar(Texturas.chao(new Color(52, 88, 46), 1));
		texChaoB = Texturas.carregar(Texturas.chao(new Color(58, 96, 50), 2));
		texBranca = Texturas.carregar(Texturas.solida(Color.WHITE));
		texSombra = Texturas.carregar(Texturas.sombra());

		texInimigo[TipoInimigo.RASTEJANTE.ordinal()] = bloco(205, 60, 60);
		texInimigo[TipoInimigo.VELOZ.ordinal()] = bloco(235, 150, 40);
		texInimigo[TipoInimigo.BRUTO.ordinal()] = bloco(135, 70, 180);
		texInimigo[TipoInimigo.ELITE.ordinal()] = bloco(120, 30, 30);

		texArma[TipoArma.VARINHA.ordinal()] = bloco(90, 220, 255);
		texArma[TipoArma.FACA.ordinal()] = bloco(225, 225, 235);
		texGolpe = Texturas.carregar(Texturas.solida(new Color(255, 245, 170, 190)));
		texAura = Texturas.carregar(Texturas.circulo(new Color(190, 140, 255), 55, 170));
		texOnda = Texturas.carregar(Texturas.anel(new Color(235, 220, 255), ESPESSURA_ONDA, 150));
		texArma[TipoArma.CHICOTE.ordinal()] = texGolpe;
		texArma[TipoArma.AURA.ordinal()] = texAura;

		texGema[0] = bloco(70, 140, 255);
		texGema[1] = bloco(60, 220, 110);
		texGema[2] = bloco(255, 80, 80);

		locModel = glGetUniformLocation(shader.programID, "model");
	}

	private static int bloco(int r, int g, int b) {
		return Texturas.carregar(Texturas.bloco(new Color(r, g, b)));
	}

	/** Desenha o mundo. O shader ja esta ativo e a camera ja enviou projection/view. */
	public void desenhar(Mundo m, Camera cam) {
		texAtual = -1;
		desenhos = 0;
		glActiveTexture(GL_TEXTURE0);

		desenharChao(cam);

		// ---------- opacos ----------
		for (int i = 0; i < m.gemas.ativos(); i++) {
			GemaXP g = m.gemas.get(i);
			int tex = g.valor >= 10 ? texGema[2] : (g.valor >= 2 ? texGema[1] : texGema[0]);
			desenhar(cubo, tex, g.x, 0.35f + 0.08f * (float) Math.sin(g.anim * 4f), g.z, 0.13f, 0.22f, 0.13f,
					g.anim * 2f, 0);
		}

		for (int i = 0; i < m.inimigos.ativos(); i++) {
			Inimigo e = m.inimigos.get(i);
			if (!e.vivo) {
				continue;
			}
			int tex = e.piscar > 0 ? texBranca : texInimigo[e.tipo.ordinal()];
			// gira para encarar o jogador: o eixo +z local vai para (dirX, dirZ)
			float ang = (float) Math.atan2(e.dirX, e.dirZ);
			if (e.tipo == TipoInimigo.ELITE) {
				desenhar(modeloElite, tex, e.x, 0f, e.z, ESCALA_ELITE, ESCALA_ELITE, ESCALA_ELITE, ang, 0);
			} else {
				float pulo = 0.12f * Math.abs((float) Math.sin(m.tempo * 9f + e.id));
				desenhar(cubo, tex, e.x, e.raio + pulo, e.z, e.raio, e.raio, e.raio, ang, 0);
			}
		}

		for (int i = 0; i < m.projeteis.ativos(); i++) {
			Projetil p = m.projeteis.get(i);
			if (!p.vivo) {
				continue;
			}
			int tex = texArma[p.origem.ordinal()];
			if (p.origem == TipoArma.FACA) {
				desenhar(cubo, tex, p.x, p.y, p.z, 0.07f, 0.05f, 0.35f, (float) Math.atan2(p.dirX, p.dirZ), 0);
			} else {
				float r = p.raio * 0.8f;
				desenhar(cubo, tex, p.x, p.y, p.z, r, r, r, p.ang, 0);
			}
		}

		for (int i = 0; i < m.particulas.ativos(); i++) {
			Particula p = m.particulas.get(i);
			if (p.vivo) {
				desenhar(cubo, texInimigo[p.tipo.ordinal()], p.x, p.y, p.z, p.raio, p.raio, p.raio, p.ang, 0);
			}
		}

		Jogador j = m.jogador;
		boolean piscando = j.invulneravel > 0 && ((int) (j.invulneravel * 20f) % 2 == 1);
		if (!piscando) {
			float ang = (float) Math.atan2(j.direcaoX, j.direcaoZ);
			desenhar(modeloJogador, texJogador, j.x, 0.45f, j.z, ESCALA_JOGADOR, ESCALA_JOGADOR, ESCALA_JOGADOR,
					ang, 0);
		}

		// ---------- translucidos (sem escrever no depth buffer) ----------
		glEnable(GL_BLEND);
		glBlendFunc(GL_SRC_ALPHA, GL_ONE_MINUS_SRC_ALPHA);
		glDepthMask(false);

		desenhar(quad, texSombra, j.x, 0.02f, j.z, 0.8f, 0.8f, 1f, 0, -MEIO_PI);

		for (int i = 0; i < j.armas.size(); i++) {
			Arma a = j.armas.get(i);
			if (a instanceof Aura aura) {
				float r = aura.raioAtual();
				desenhar(quad, texAura, j.x, 0.04f, j.z, r, r, 1f, m.tempo * 0.5f, -MEIO_PI);
				// a cada tique, um anel suave sai do centro e chega na borda: "a aura feriu agora"
				float t = aura.tempoDesdePulso / Aura.DURACAO_PULSO;
				if (t < 1f) {
					float ro = r * (0.2f + 0.8f * t) / (1f - ESPESSURA_ONDA / 2f); // meio do anel chega em r
					desenhar(quad, texOnda, j.x, 0.06f, j.z, ro, ro, 1f, 0, -MEIO_PI);
				}
			}
		}

		for (int i = 0; i < m.golpes.ativos(); i++) {
			Golpe g = m.golpes.get(i);
			if (!g.vivo) {
				continue;
			}
			float f = 0.35f + 0.65f * Math.max(0f, g.vida / g.duracao); // afina ate sumir
			desenhar(cubo, texGolpe, g.x, g.y, g.z, g.meiaLargura * f, 0.04f, g.meioComprimento,
					(float) Math.atan2(g.dirX, g.dirZ), 0);
		}

		glDepthMask(true);
		glDisable(GL_BLEND);
	}

	/**
	 * Chao infinito: tiles de TAM_TILE so na area visivel, a partir de
	 * origemTile(minimo visivel) = coord - (coord mod TAM_TILE).
	 * O xadrez usa o indice do tile, que nao muda quando a camera anda.
	 */
	private void desenharChao(Camera cam) {
		float x0 = Camera.origemTile(cam.minX(), TAM_TILE);
		float z0 = Camera.origemTile(cam.minZ(), TAM_TILE);
		float x1 = cam.maxX();
		float z1 = cam.maxZ();
		float meio = TAM_TILE / 2f;
		for (float tx = x0; tx < x1; tx += TAM_TILE) {
			int ix = Math.round(tx / TAM_TILE);
			for (float tz = z0; tz < z1; tz += TAM_TILE) {
				int iz = Math.round(tz / TAM_TILE);
				int tex = ((ix + iz) & 1) == 0 ? texChaoA : texChaoB;
				desenhar(quad, tex, tx + meio, 0f, tz + meio, meio, meio, 1f, 0, -MEIO_PI);
			}
		}
	}

	/** model = T(x, y, z) * Ry(angY) * Rx(angX) * S(sx, sy, sz) */
	private void desenhar(Model model, int tex, float x, float y, float z, float sx, float sy, float sz, float angY,
			float angX) {
		if (tex != texAtual) {
			glBindTexture(GL_TEXTURE_2D, tex);
			texAtual = tex;
		}
		modelm.setIdentity();
		vtmp.set(x, y, z);
		modelm.translate(vtmp);
		if (angY != 0) {
			modelm.rotate(angY, EIXO_Y);
		}
		if (angX != 0) {
			modelm.rotate(angX, EIXO_X);
		}
		vtmp.set(sx, sy, sz);
		modelm.scale(vtmp);

		buffer.clear();
		modelm.storeTranspose(buffer);
		buffer.flip();
		glUniformMatrix4fv(locModel, false, buffer);

		model.draw();
		desenhos++;
	}
}
