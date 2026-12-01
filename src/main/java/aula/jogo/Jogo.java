package aula.jogo;

import static org.lwjgl.opengl.GL11.*;
import static org.lwjgl.opengl.GL20.glGetUniformLocation;
import static org.lwjgl.opengl.GL20.glUniform1i;

import org.lwjgl.Version;

import aula.armas.TipoArma;
import aula.shaders.StaticShader;

/**
 * Loop principal: le a entrada, atualiza o Mundo (maquina de estados), desenha
 * o mundo e o HUD e mede o FPS a cada segundo.
 *
 * Tambem roda em modo benchmark (Config.segundosBenchmark > 0): um autopiloto
 * joga sozinho, a janela fecha no fim e executar() devolve o RelatorioFps.
 */
public class Jogo {
	public static class Config {
		public int largura = 1500;
		public int altura = 1000;
		public boolean vsync = true;
		/** > 0: roda sozinho por N segundos e fecha. */
		public float segundosBenchmark = 0;
		public boolean autopiloto = false;
		/** Comeca no cenario de estresse (Cenarios.estresse). */
		public boolean estresse = false;
		public int inimigosEstresse = 600;
		/** Tempo para a vitoria (padrao: 5 minutos). */
		public float duracao = Mundo.DURACAO_PADRAO;
		public long semente = System.nanoTime();
		public boolean imprimirFps = true;
		/** Capturas automaticas da tela: segundo do benchmark -> arquivo PNG. */
		public final java.util.TreeMap<Float, String> capturas = new java.util.TreeMap<>();
		/** Se definido, salva o primeiro frame em LEVEL_UP neste arquivo. */
		public String capturaLevelUp = null;
	}

	private final Config cfg;
	private Janela janela;
	private StaticShader shader;
	private Camera camera;
	private final Cena cena = new Cena();
	private final Hud hud = new Hud();
	private Controles controles;
	private Mundo mundo;
	private Autopiloto autopiloto;
	private int fpsAtual = 0;
	private boolean resumoImpresso = false;

	public Jogo() {
		this(new Config());
	}

	public Jogo(Config cfg) {
		this.cfg = cfg;
	}

	public RelatorioFps executar() {
		System.out.println("Hello LWJGL " + Version.getVersion() + "!");

		controles = new Controles(this);
		janela = new Janela(cfg.largura, cfg.altura, "Sobrevivência", controles, cfg.vsync);
		janela.definirCliqueMouse((w, botao, acao, mods) -> controles.botaoMouse(botao, acao));

		RelatorioFps relatorio = new RelatorioFps();
		relatorio.renderer = glGetString(GL_RENDERER) + " | OpenGL " + glGetString(GL_VERSION);
		relatorio.vsync = cfg.vsync;
		System.out.println(relatorio.renderer);

		shader = new StaticShader();
		camera = new Camera(janela.largura(), janela.altura());
		glViewport(0, 0, janela.largura(), janela.altura());
		cena.carregar(shader);
		hud.carregar(shader);
		if (cfg.autopiloto) {
			autopiloto = new Autopiloto();
		}
		novoMundo();

		loop(relatorio);

		hud.liberar();
		janela.destruir();
		return relatorio;
	}

	private void novoMundo() {
		mundo = new Mundo(camera, cfg.semente++);
		mundo.duracaoAlvo = cfg.duracao;
		if (cfg.estresse) {
			Cenarios.estresse(mundo, cfg.inimigosEstresse);
		} else if (cfg.autopiloto) {
			mundo.jogador.invencivel = true;
		}
		resumoImpresso = false;
	}

	/** Teclas 1, 2, 3 na tela de LEVEL_UP. */
	public void escolher(int indice) {
		if (mundo != null) {
			mundo.escolher(indice);
		}
	}

	/** Tecla R depois de GAME_OVER / VICTORY. */
	public void reiniciarSeAcabou() {
		if (mundo != null && (mundo.estado == EstadoJogo.GAME_OVER || mundo.estado == EstadoJogo.VICTORY)) {
			novoMundo();
		}
	}

	private void loop(RelatorioFps relatorio) {
		long inicio = System.nanoTime();
		long anterior = inicio;
		long marcaSegundo = inicio;
		int frames = 0;
		boolean primeiro = true;

		while (!janela.deveFechar()) {
			long agora = System.nanoTime();
			float dt = (agora - anterior) / 1e9f;
			if (!primeiro) {
				relatorio.registrarFrame((agora - anterior) / 1e6f);
			}
			primeiro = false;
			anterior = agora;

			if (janela.consumirRedimensionamento()) {
				glViewport(0, 0, janela.largura(), janela.altura());
				camera.definirTela(janela.largura(), janela.altura());
			}

			// le o botao em cada frame (tambem no LEVEL_UP): um clique dado na tela de
			// escolha e descartado, e nao vira um ataque quando o jogo volta
			boolean atacando = controles.ataque.consumir();
			if (autopiloto != null) {
				autopiloto.controlar(mundo, dt);
			} else {
				mundo.jogador.entradaX = controles.entradaX();
				mundo.jogador.entradaZ = controles.entradaZ();
				mundo.jogador.atacando = atacando;
			}

			mundo.atualizar(dt);
			relatorio.observar(mundo);
			imprimirResumoSeAcabou();

			desenhar(dt);
			capturasPendentes((agora - inicio) / 1e9f);
			janela.trocarBuffers();

			frames++;
			if (agora - marcaSegundo >= 1_000_000_000L) {
				fpsAtual = frames;
				relatorio.registrarSegundo(frames);
				frames = 0;
				marcaSegundo = agora;
				janela.setTitulo(titulo());
				if (cfg.imprimirFps) {
					System.out.println("FPS " + fpsAtual + " | inimigos " + mundo.inimigos.ativos() + " | desenhos "
							+ cena.desenhos + " | " + mundo.estado);
				}
			}

			if (cfg.segundosBenchmark > 0 && (agora - inicio) / 1e9 >= cfg.segundosBenchmark) {
				break;
			}
		}
		relatorio.segundos = (anterior - inicio) / 1e9;
	}

	private void desenhar(float dt) {
		glClearColor(0.07f, 0.09f, 0.07f, 1f);
		glClear(GL_COLOR_BUFFER_BIT | GL_DEPTH_BUFFER_BIT);

		shader.start();
		glEnable(GL_DEPTH_TEST);
		glUniform1i(glGetUniformLocation(shader.programID, "tex"), 0);

		camera.aplicar(shader);
		cena.desenhar(mundo, camera);
		hud.desenhar(mundo, janela.largura(), janela.altura(), fpsAtual, dt);

		shader.stop();
	}

	/** F12 (Controles) pede uma captura para o proximo frame. */
	public void pedirCaptura() {
		capturaPedida = true;
	}

	private boolean capturaPedida = false;
	private int numeroCaptura = 0;

	private void capturasPendentes(float segundos) {
		if (capturaPedida) {
			capturaPedida = false;
			salvarTela("captura_" + (++numeroCaptura) + ".png");
		}
		if (!cfg.capturas.isEmpty() && segundos >= cfg.capturas.firstKey()) {
			salvarTela(cfg.capturas.pollFirstEntry().getValue());
		}
		if (cfg.capturaLevelUp != null && mundo.estado == EstadoJogo.LEVEL_UP) {
			salvarTela(cfg.capturaLevelUp);
			cfg.capturaLevelUp = null;
		}
	}

	/** Le o framebuffer (glReadPixels) e grava um PNG. A linha 0 do OpenGL e a de baixo. */
	private void salvarTela(String arquivo) {
		int w = janela.largura();
		int h = janela.altura();
		java.nio.ByteBuffer px = org.lwjgl.BufferUtils.createByteBuffer(w * h * 4);
		glPixelStorei(GL_PACK_ALIGNMENT, 1);
		glReadPixels(0, 0, w, h, GL_RGBA, GL_UNSIGNED_BYTE, px);
		java.awt.image.BufferedImage img = new java.awt.image.BufferedImage(w, h,
				java.awt.image.BufferedImage.TYPE_INT_RGB);
		for (int y = 0; y < h; y++) {
			for (int x = 0; x < w; x++) {
				int i = (x + (h - 1 - y) * w) * 4;
				int rgb = ((px.get(i) & 0xFF) << 16) | ((px.get(i + 1) & 0xFF) << 8) | (px.get(i + 2) & 0xFF);
				img.setRGB(x, y, rgb);
			}
		}
		try {
			javax.imageio.ImageIO.write(img, "png", new java.io.File(arquivo));
			System.out.println("Captura salva: " + arquivo);
		} catch (java.io.IOException e) {
			System.err.println("Falha ao salvar captura: " + e.getMessage());
		}
	}

	private void imprimirResumoSeAcabou() {
		if (resumoImpresso || (mundo.estado != EstadoJogo.GAME_OVER && mundo.estado != EstadoJogo.VICTORY)) {
			return;
		}
		resumoImpresso = true;
		System.out.printf("== %s em %.1f s | nivel %d | abates %d%n", mundo.estado, mundo.tempo,
				mundo.experiencia.nivel, mundo.abates);
		for (TipoArma t : TipoArma.values()) {
			if (mundo.estatisticas.acertos(t) > 0) {
				System.out.printf("   %-8s %5d acertos  %8.0f dano  %4d abates%n", t.nome,
						mundo.estatisticas.acertos(t), mundo.estatisticas.dano(t), mundo.estatisticas.abates(t));
			}
		}
	}

	private String titulo() {
		int s = (int) mundo.tempo;
		return String.format("Sobrevivência - %02d:%02d - Nível %d - Abates %d - FPS %d", s / 60, s % 60,
				mundo.experiencia.nivel, mundo.abates, fpsAtual);
	}
}
