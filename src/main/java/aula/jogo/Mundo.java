package aula.jogo;

import java.util.List;
import java.util.Random;

import aula.armas.Arma;
import aula.armas.TipoArma;
import aula.fisica.Colisoes;
import aula.obj.GemaXP;
import aula.obj.Golpe;
import aula.obj.Inimigo;
import aula.obj.Jogador;
import aula.obj.Particula;
import aula.obj.Projetil;
import aula.ondas.GeradorOndas;
import aula.ondas.Onda;
import aula.ondas.TabelaOndas;
import aula.ondas.TipoInimigo;
import aula.progressao.Estatisticas;
import aula.progressao.Melhoria;
import aula.progressao.SistemaExperiencia;
import aula.util.Pool;

/**
 * Estado da partida + maquina de estados. Nao chama OpenGL: o Jogo desenha o
 * Mundo, e os testes usam o Mundo direto, sem janela.
 *
 * Os 5 sistemas, na ordem em que rodam a cada frame em PLAYING:
 *   A. Jogador e camera ..... Jogador.SimulaSe + Camera.seguir
 *   C. Ondas ................ GeradorOndas (nascimento no anel) + Inimigo.SimulaSe (perseguicao)
 *   B. Armas ................ Arma.atualizar (cooldown -> projeteis, golpes, aura)
 *   D. Colisoes ............. Colisoes.verificar (dano, separacao, contato)
 *   E. Experiencia .......... SistemaExperiencia (ima, coleta, subir de nivel)
 * Todos os objetos que nascem e morrem vem de Pools criados aqui.
 */
public class Mundo {
	public static final float DURACAO_PADRAO = 5 * 60f;
	/** Limite do passo: um travamento longo nao vira um salto enorme (tunelamento). */
	public static final float DT_MAX = 1f / 20f;
	public static final int MAX_INIMIGOS = 800;
	public static final int MAX_PROJETEIS = 400;
	public static final int MAX_GOLPES = 32;
	public static final int MAX_GEMAS = 1500;
	public static final int MAX_PARTICULAS = 1500;
	public static final int PARTICULAS_POR_MORTE = 5;
	public static final int OPCOES_LEVEL_UP = 3;
	/** Vida recuperada numa subida de nivel quando nao ha mais nenhuma melhoria para escolher. */
	public static final float CURA_SEM_OPCOES = 30f;

	public final Random rnd;
	public final Camera camera;
	public final Jogador jogador = new Jogador();

	public final Pool<Inimigo> inimigos = new Pool<>(MAX_INIMIGOS, Inimigo::new);
	public final Pool<Projetil> projeteis = new Pool<>(MAX_PROJETEIS, Projetil::new);
	public final Pool<Golpe> golpes = new Pool<>(MAX_GOLPES, Golpe::new);
	public final Pool<GemaXP> gemas = new Pool<>(MAX_GEMAS, GemaXP::new);
	public final Pool<Particula> particulas = new Pool<>(MAX_PARTICULAS, Particula::new);

	public final GeradorOndas ondas;
	public final Colisoes colisoes = new Colisoes(MAX_INIMIGOS);
	public final SistemaExperiencia experiencia = new SistemaExperiencia();
	public final Estatisticas estatisticas = new Estatisticas();

	public EstadoJogo estado = EstadoJogo.PLAYING;
	public float tempo = 0f;
	public float duracaoAlvo = DURACAO_PADRAO;
	public int abates = 0;
	/** Opcoes mostradas enquanto estado == LEVEL_UP. */
	public List<Melhoria> opcoes = List.of();

	/** Os testes desligam para controlar exatamente quais inimigos existem. */
	public boolean ondasAtivas = true;
	/** Os testes desligam para isolar uma arma (nenhuma melhoria muda o dano no meio do teste). */
	public boolean subirNivelAtivo = true;

	public Mundo(Camera camera, long semente) {
		this(camera, semente, TabelaOndas.PADRAO);
	}

	public Mundo(Camera camera, long semente, Onda[] tabela) {
		this.camera = camera;
		this.rnd = new Random(semente);
		this.ondas = new GeradorOndas(tabela, new Random(semente * 31 + 7));
		jogador.adicionarArma(TipoArma.VARINHA); // arma inicial
		camera.seguir(jogador);
	}

	/**
	 * Um passo do jogo. Em LEVEL_UP, GAME_OVER e VICTORY o dt vira 0 e nada anda.
	 */
	public void atualizar(float dtReal) {
		float dt = (estado == EstadoJogo.PLAYING) ? Math.min(dtReal, DT_MAX) : 0f;
		if (dt <= 0f) {
			return;
		}
		simular(dt);
	}

	private void simular(float dt) {
		tempo += dt;

		// A. jogador e camera travada nele
		jogador.SimulaSe(dt);
		camera.seguir(jogador);

		// C. ondas: nascimentos da tabela e perseguicao
		if (ondasAtivas) {
			ondas.atualizar(tempo, inimigos, jogador, camera.raioSpawn());
		}
		for (int i = 0; i < inimigos.ativos(); i++) {
			Inimigo e = inimigos.get(i);
			if (e.vivo) {
				e.SimulaSe(dt);
			}
		}

		// projeteis e golpes que ja existiam andam/envelhecem antes das armas criarem novos:
		// assim todo golpe/projetil novo passa pelo menos uma vez pela colisao
		for (int i = 0; i < projeteis.ativos(); i++) {
			Projetil p = projeteis.get(i);
			if (p.vivo) {
				p.SimulaSe(dt);
			}
		}
		for (int i = 0; i < golpes.ativos(); i++) {
			Golpe g = golpes.get(i);
			if (g.vivo) {
				g.SimulaSe(dt);
			}
		}

		// B. armas: atacam se o botao de ataque esta ativo e a recarga acabou
		for (int i = 0; i < jogador.armas.size(); i++) {
			Arma a = jogador.armas.get(i);
			a.atualizar(dt, this);
		}

		// D. colisoes
		colisoes.verificar(this);

		// E. experiencia
		experiencia.atualizar(dt, gemas, jogador);

		for (int i = 0; i < particulas.ativos(); i++) {
			Particula p = particulas.get(i);
			if (p.vivo) {
				p.SimulaSe(dt);
			}
		}

		// devolve ao pool tudo o que morreu neste frame
		inimigos.recolher();
		projeteis.recolher();
		golpes.recolher();
		gemas.recolher();
		particulas.recolher();

		// transicoes da maquina de estados
		if (jogador.hp <= 0) {
			estado = EstadoJogo.GAME_OVER;
		} else if (tempo >= duracaoAlvo) {
			estado = EstadoJogo.VICTORY;
		} else if (experiencia.pendentes > 0) {
			if (subirNivelAtivo) {
				abrirLevelUp();
			} else {
				experiencia.pendentes = 0;
			}
		}
	}

	/**
	 * Trata as subidas de nivel pendentes. Se ha melhorias para escolher, abre a tela
	 * de LEVEL_UP. Se tudo ja esta no maximo, nao ha o que escolher: a subida vira uma
	 * cura direta (CURA_SEM_OPCOES), sem parar o jogo; o HUD mostra a pocao com "+N".
	 */
	private void abrirLevelUp() {
		while (experiencia.pendentes > 0) {
			List<Melhoria> sorteadas = experiencia.sortearOpcoes(jogador, rnd, OPCOES_LEVEL_UP);
			if (!sorteadas.isEmpty()) {
				opcoes = sorteadas;
				estado = EstadoJogo.LEVEL_UP;
				return;
			}
			jogador.curar(CURA_SEM_OPCOES);
			experiencia.pendentes--;
		}
		opcoes = List.of();
		estado = EstadoJogo.PLAYING;
	}

	/**
	 * Escolha do jogador na tela de LEVEL_UP (indice 0..2).
	 * Se ainda houver subidas pendentes, mostra outra escolha; senao volta a PLAYING.
	 */
	public boolean escolher(int indice) {
		if (estado != EstadoJogo.LEVEL_UP || indice < 0 || indice >= opcoes.size()) {
			return false;
		}
		opcoes.get(indice).aplicar(jogador);
		experiencia.pendentes--;
		abrirLevelUp();
		return true;
	}

	/** Chamado pela Colisoes quando um inimigo chega a hp <= 0. */
	public void aoMatar(Inimigo e, TipoArma origem) {
		abates++;
		estatisticas.xpSolto += e.tipo.xp;
		experiencia.soltarGema(gemas, e.x, e.z, e.tipo.xp);
		float r = e.raio * 0.3f;
		for (int i = 0; i < PARTICULAS_POR_MORTE; i++) {
			Particula p = particulas.obter();
			if (p == null) {
				break;
			}
			p.iniciar(e.x, e.raio, e.z, r, e.tipo, rnd);
		}
	}

	/** Cria um inimigo numa posicao exata (testes e cenario de estresse). */
	public Inimigo gerarInimigo(TipoInimigo tipo, float x, float z) {
		Inimigo e = inimigos.obter();
		if (e != null) {
			e.iniciar(tipo, x, z, 1f, jogador);
		}
		return e;
	}

	/** Avanca "segundos" de jogo em passos de 1/60 s (so anda em PLAYING). */
	public void avancar(float segundos) {
		int passos = Math.round(segundos * 60f);
		for (int i = 0; i < passos && estado == EstadoJogo.PLAYING; i++) {
			atualizar(1f / 60f);
		}
	}
}
