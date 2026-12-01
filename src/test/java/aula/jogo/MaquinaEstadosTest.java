package aula.jogo;

import static org.junit.jupiter.api.Assertions.*;

import java.util.HashSet;
import java.util.Random;
import java.util.Set;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import aula.TesteUtil;
import aula.armas.TipoArma;
import aula.obj.GemaXP;
import aula.obj.Inimigo;
import aula.obj.Jogador;
import aula.ondas.TipoInimigo;
import aula.progressao.Melhoria;
import aula.progressao.SistemaExperiencia;

/** Maquina de estados, jogador, ima de coleta e camera/chao infinito. */
class MaquinaEstadosTest {
	private static final float DT = TesteUtil.DT;

	private static Mundo mundoComLevelUp() {
		Mundo m = TesteUtil.mundoIsolado();
		m.subirNivelAtivo = true;
		return m;
	}

	@Test
	@DisplayName("comeca em PLAYING com a Varinha e o relogio zerado")
	void estadoInicial() {
		Mundo m = new Mundo(TesteUtil.camera(), 1L);
		assertEquals(EstadoJogo.PLAYING, m.estado);
		assertEquals(0f, m.tempo);
		assertEquals(1, m.jogador.armas.size());
		assertTrue(m.jogador.temArma(TipoArma.VARINHA));
	}

	@Test
	@DisplayName("LEVEL_UP: dt vira 0, nada anda, e aparecem 3 opcoes diferentes")
	void levelUpCongelaOTempo() {
		Mundo m = mundoComLevelUp();
		Inimigo e = m.gerarInimigo(TipoInimigo.RASTEJANTE, 8f, 0f);
		m.jogador.adicionarArma(TipoArma.AURA);
		m.experiencia.ganharXp(SistemaExperiencia.xpNecessario(1));
		m.atualizar(DT);
		assertEquals(EstadoJogo.LEVEL_UP, m.estado);
		assertEquals(3, m.opcoes.size());
		assertEquals(3, new HashSet<>(m.opcoes.stream().map(Melhoria::titulo).toList()).size());

		float tempo = m.tempo;
		float ex = e.x;
		float timer = m.jogador.getArma(TipoArma.AURA).cooldownTimer;
		m.jogador.entradaX = 1f;
		for (int i = 0; i < 100; i++) {
			m.atualizar(0.5f);
		}
		assertEquals(tempo, m.tempo, "relogio parado");
		assertEquals(ex, e.x, "inimigo parado");
		assertEquals(0f, m.jogador.x, "jogador parado");
		assertEquals(timer, m.jogador.getArma(TipoArma.AURA).cooldownTimer, "recarga parada");
	}

	@Test
	@DisplayName("escolher aplica a melhoria e volta para PLAYING")
	void escolherAplicaMelhoria() {
		Mundo m = mundoComLevelUp();
		m.jogador.adicionarArma(TipoArma.VARINHA);
		// procura uma semente em que aparece uma arma nova, para conferir o efeito
		for (int tentativa = 0; tentativa < 50; tentativa++) {
			m.experiencia.ganharXp(m.experiencia.xpNecessario());
			m.atualizar(DT);
			assertEquals(EstadoJogo.LEVEL_UP, m.estado);
			int idx = -1;
			for (int i = 0; i < m.opcoes.size(); i++) {
				if (m.opcoes.get(i).tipo() == Melhoria.Tipo.NOVA_ARMA) {
					idx = i;
				}
			}
			if (idx < 0) {
				assertTrue(m.escolher(0));
				continue;
			}
			TipoArma nova = m.opcoes.get(idx).arma();
			assertTrue(m.escolher(idx));
			assertTrue(m.jogador.temArma(nova));
			assertEquals(EstadoJogo.PLAYING, m.estado);
			return;
		}
		fail("nunca apareceu uma arma nova");
	}

	@Test
	@DisplayName("varias subidas de uma vez viram varias escolhas seguidas")
	void subidasPendentesEncadeiam() {
		Mundo m = mundoComLevelUp();
		int xp = SistemaExperiencia.xpNecessario(1) + SistemaExperiencia.xpNecessario(2)
				+ SistemaExperiencia.xpNecessario(3);
		m.experiencia.ganharXp(xp);
		assertEquals(4, m.experiencia.nivel);
		assertEquals(3, m.experiencia.pendentes);
		m.atualizar(DT);
		assertEquals(EstadoJogo.LEVEL_UP, m.estado);
		assertTrue(m.escolher(0));
		assertEquals(EstadoJogo.LEVEL_UP, m.estado);
		assertTrue(m.escolher(1));
		assertEquals(EstadoJogo.LEVEL_UP, m.estado);
		assertTrue(m.escolher(2));
		assertEquals(EstadoJogo.PLAYING, m.estado);
		assertEquals(0, m.experiencia.pendentes);
	}

	@Test
	@DisplayName("escolhas invalidas sao ignoradas")
	void escolhaInvalida() {
		Mundo m = mundoComLevelUp();
		assertFalse(m.escolher(0), "nao ha escolha em PLAYING");
		m.experiencia.ganharXp(100);
		m.atualizar(DT);
		assertFalse(m.escolher(3));
		assertFalse(m.escolher(-1));
		assertEquals(EstadoJogo.LEVEL_UP, m.estado);
	}

	@Test
	@DisplayName("com 3 armas, nunca oferece arma nova; com tudo no maximo, nao ha nada para oferecer")
	void opcoesRespeitamOInventario() {
		Jogador j = new Jogador();
		j.adicionarArma(TipoArma.VARINHA);
		j.adicionarArma(TipoArma.CHICOTE);
		j.adicionarArma(TipoArma.AURA);
		SistemaExperiencia xp = new SistemaExperiencia();
		Random rnd = new Random(3);
		for (int i = 0; i < 300; i++) {
			for (Melhoria op : xp.sortearOpcoes(j, rnd, 3)) {
				assertNotEquals(Melhoria.Tipo.NOVA_ARMA, op.tipo());
			}
		}
		j.armas.forEach(a -> {
			while (a.podeEvoluir()) {
				a.evoluir();
			}
		});
		for (var p : aula.progressao.TipoPassiva.values()) {
			while (j.aplicarPassiva(p)) {
				// maximo
			}
		}
		assertTrue(xp.sortearOpcoes(j, rnd, 3).isEmpty());
	}

	/** Jogador com as 3 armas e todos os itens no nivel maximo (nada mais para escolher). */
	private static void tudoNoMaximo(Jogador j) {
		j.armas.clear();
		j.adicionarArma(TipoArma.VARINHA);
		j.adicionarArma(TipoArma.CHICOTE);
		j.adicionarArma(TipoArma.AURA);
		j.armas.forEach(a -> {
			while (a.podeEvoluir()) {
				a.evoluir();
			}
		});
		for (var p : aula.progressao.TipoPassiva.values()) {
			while (j.aplicarPassiva(p)) {
				// maximo
			}
		}
	}

	@Test
	@DisplayName("tudo no maximo: subir de nivel cura direto, SEM abrir tela, e liga o aviso da pocao")
	void tudoNoMaximoCuraSemTela() {
		Mundo m = mundoComLevelUp();
		tudoNoMaximo(m.jogador);
		m.jogador.hp = 50f;
		m.jogador.tempoAvisoCura = 0f;

		m.experiencia.ganharXp(m.experiencia.xpNecessario());
		m.atualizar(DT);
		assertEquals(EstadoJogo.PLAYING, m.estado, "nao parou o jogo");
		assertTrue(m.opcoes.isEmpty());
		assertEquals(50f + Mundo.CURA_SEM_OPCOES, m.jogador.hp, 1e-4);
		assertEquals(Mundo.CURA_SEM_OPCOES, m.jogador.avisoCura, 1e-4, "aviso mostra +30");
		assertEquals(Jogador.DURACAO_AVISO_CURA, m.jogador.tempoAvisoCura, 1e-4);

		// duas subidas de uma vez: duas curas, e o aviso soma (+60)
		m.experiencia.ganharXp(m.experiencia.xpNecessario() + SistemaExperiencia.xpNecessario(m.experiencia.nivel + 1));
		m.atualizar(DT);
		assertEquals(EstadoJogo.PLAYING, m.estado);
		assertEquals(50f + 3 * Mundo.CURA_SEM_OPCOES, m.jogador.hp, 1e-4);
		assertEquals(3 * Mundo.CURA_SEM_OPCOES, m.jogador.avisoCura, 1e-4);

		// o aviso some sozinho depois de DURACAO_AVISO_CURA segundos de jogo
		TesteUtil.passos(m, (int) ((Jogador.DURACAO_AVISO_CURA + 0.1f) / DT));
		assertEquals(0f, m.jogador.tempoAvisoCura);
	}

	@Test
	@DisplayName("com a vida cheia a subida de nivel sem opcoes nao cura nada e nao mostra aviso")
	void vidaCheiaSemAviso() {
		Mundo m = mundoComLevelUp();
		tudoNoMaximo(m.jogador);
		m.jogador.hp = m.jogador.hpMax;
		m.jogador.tempoAvisoCura = 0f;
		m.experiencia.ganharXp(m.experiencia.xpNecessario());
		m.atualizar(DT);
		assertEquals(EstadoJogo.PLAYING, m.estado);
		assertEquals(m.jogador.hpMax, m.jogador.hp);
		assertEquals(0f, m.jogador.tempoAvisoCura);
	}

	@Test
	@DisplayName("o aviso mostra a vida REALMENTE recuperada (sem passar da vida maxima), inclusive do Coracao")
	void avisoMostraACuraReal() {
		Jogador j = new Jogador();
		j.hp = 95f;
		assertEquals(5f, j.curar(30f), 1e-4, "so faltavam 5");
		assertEquals(100f, j.hp);
		assertEquals(5f, j.avisoCura, 1e-4);

		Jogador k = new Jogador();
		k.hp = 90f;
		k.aplicarPassiva(aula.progressao.TipoPassiva.CORACAO); // vida max 120, cura 20
		assertEquals(110f, k.hp, 1e-4);
		assertEquals(20f, k.avisoCura, 1e-4);
		assertEquals(Jogador.DURACAO_AVISO_CURA, k.tempoAvisoCura, 1e-4);

		// depois que o aviso some, a proxima cura comeca do zero
		k.tempoAvisoCura = 0f;
		k.curar(4f);
		assertEquals(4f, k.avisoCura, 1e-4);
	}

	@Test
	@DisplayName("GAME_OVER quando hp <= 0, e depois disso nada mais anda")
	void gameOver() {
		Mundo m = TesteUtil.mundoIsolado();
		m.jogador.invencivel = false;
		m.jogador.hp = 5f;
		m.gerarInimigo(TipoInimigo.BRUTO, 0.6f, 0f); // ja encostado
		m.atualizar(DT);
		assertEquals(EstadoJogo.GAME_OVER, m.estado);
		assertEquals(-5f, m.jogador.hp, 1e-4);
		float t = m.tempo;
		m.atualizar(1f);
		assertEquals(t, m.tempo);
	}

	@Test
	@DisplayName("VICTORY quando o tempo chega na duracao alvo")
	void vitoria() {
		Mundo m = new Mundo(TesteUtil.camera(), 2L);
		m.jogador.invencivel = true;
		m.subirNivelAtivo = false;
		m.duracaoAlvo = 3f;
		m.avancar(5f);
		assertEquals(EstadoJogo.VICTORY, m.estado);
		assertTrue(m.tempo >= 3f && m.tempo < 3f + 2 * DT, "parou em " + m.tempo);
	}

	@Test
	@DisplayName("o passo e limitado a DT_MAX (um travamento nao vira um salto)")
	void passoLimitado() {
		Mundo m = TesteUtil.mundoIsolado();
		m.atualizar(2f);
		assertEquals(Mundo.DT_MAX, m.tempo, 1e-6);
	}

	// ======================= jogador =======================

	@Test
	@DisplayName("movimento: normalize(entrada) * velocidade * dt, diagonal nao e mais rapida")
	void movimentoNormalizado() {
		Jogador j = new Jogador();
		j.entradaX = 1f;
		j.entradaZ = 1f;
		for (int i = 0; i < 60; i++) {
			j.SimulaSe(DT);
		}
		assertEquals(Jogador.VELOCIDADE_BASE, Math.hypot(j.x, j.z), 1e-3);
		assertEquals(j.x, j.z, 1e-6);
	}

	@Test
	@DisplayName("lastFacingDirection comeca em (1, 0) e guarda a ultima direcao ao parar")
	void ultimaDirecao() {
		Jogador j = new Jogador();
		assertEquals(1f, j.direcaoX);
		assertEquals(0f, j.direcaoZ);
		j.entradaX = -1f;
		j.entradaZ = -1f;
		j.SimulaSe(DT);
		j.entradaX = 0f;
		j.entradaZ = 0f;
		j.SimulaSe(DT);
		float s = (float) (1 / Math.sqrt(2));
		assertEquals(-s, j.direcaoX, 1e-6);
		assertEquals(-s, j.direcaoZ, 1e-6);
	}

	// ======================= ima de coleta =======================

	@Test
	@DisplayName("ima: gema fora do raio de coleta fica parada")
	void gemaForaDoRaioParada() {
		Mundo m = TesteUtil.mundoIsolado();
		m.experiencia.soltarGema(m.gemas, m.jogador.raioColeta + 1f, 0f, 1);
		GemaXP g = m.gemas.get(0);
		float x = g.x;
		TesteUtil.passos(m, 120);
		assertFalse(g.atraida);
		assertEquals(x, g.x);
		assertEquals(0, m.experiencia.xpTotal);
	}

	@Test
	@DisplayName("ima: dentro do raio a gema acelera ate o jogador e vira XP")
	void gemaDentroDoRaioAcelera() {
		Mundo m = TesteUtil.mundoIsolado();
		m.experiencia.soltarGema(m.gemas, 0f, m.jogador.raioColeta - 0.2f, 3);
		GemaXP g = m.gemas.get(0);
		float velAnterior = 0f;
		float distAnterior = (float) Math.sqrt(g.distancia2(m.jogador));
		int frames = 0;
		while (g.vivo) {
			m.atualizar(DT);
			frames++;
			if (!g.vivo) {
				break;
			}
			assertTrue(g.atraida);
			assertTrue(g.velocidade > velAnterior, "acelerando");
			float d = (float) Math.sqrt(g.distancia2(m.jogador));
			assertTrue(d < distAnterior, "aproximando");
			velAnterior = g.velocidade;
			distAnterior = d;
			assertTrue(frames < 120);
		}
		assertEquals(3, m.experiencia.xpTotal);
		assertEquals(1, m.experiencia.gemasColetadas);
	}

	@Test
	@DisplayName("ima: o item Ima aumenta o raio de coleta em 30% por nivel")
	void itemImaAumentaRaio() {
		Jogador j = new Jogador();
		j.aplicarPassiva(aula.progressao.TipoPassiva.IMA);
		assertEquals(Jogador.RAIO_COLETA_BASE * 1.3f, j.raioColeta, 1e-5);
	}

	// ======================= camera e chao infinito =======================

	@Test
	@DisplayName("camera travada no centro do jogador")
	void cameraTravadaNoJogador() {
		Mundo m = TesteUtil.mundoIsolado();
		m.jogador.entradaX = 1f;
		m.jogador.entradaZ = -0.5f;
		TesteUtil.passos(m, 200);
		assertEquals(m.jogador.x, m.camera.alvoX);
		assertEquals(m.jogador.z, m.camera.alvoZ);
		float[] ndc = m.camera.paraNdc(m.jogador.x, 0f, m.jogador.z);
		assertEquals(0f, ndc[0], 1e-4);
		assertEquals(0f, ndc[1], 1e-4);
	}

	@Test
	@DisplayName("chao infinito: origem do tile = coord - (coord mod tam), tambem para negativos")
	void origemTileComModulo() {
		float t = 4f;
		assertEquals(4f, Camera.origemTile(5.3f, t), 1e-5);
		assertEquals(8f, Camera.origemTile(8f, t), 1e-5);
		assertEquals(-4f, Camera.origemTile(-0.5f, t), 1e-5);
		assertEquals(-4f, Camera.origemTile(-4f, t), 1e-5);
		assertEquals(-1004f, Camera.origemTile(-1001.2f, t), 1e-3);
		Random rnd = new Random(8);
		for (int i = 0; i < 10000; i++) {
			float c = (rnd.nextFloat() - 0.5f) * 10000f;
			float o = Camera.origemTile(c, t);
			assertTrue(o <= c + 1e-3f && c - o < t + 1e-3f, "c = " + c + " origem = " + o);
			assertEquals(0f, Math.abs(o / t - Math.round(o / t)), 1e-3, "origem multipla do tile");
		}
	}

	@Test
	@DisplayName("chao infinito: os tiles desenhados cobrem a area visivel em qualquer posicao")
	void tilesCobremATela() {
		Camera cam = TesteUtil.camera();
		Jogador j = new Jogador();
		Random rnd = new Random(4);
		Set<Long> vistos = new HashSet<>();
		for (int i = 0; i < 200; i++) {
			j.x = (rnd.nextFloat() - 0.5f) * 2000f;
			j.z = (rnd.nextFloat() - 0.5f) * 2000f;
			cam.seguir(j);
			float x0 = Camera.origemTile(cam.minX(), Cena.TAM_TILE);
			float z0 = Camera.origemTile(cam.minZ(), Cena.TAM_TILE);
			// mesma regra do laco da Cena: de x0 ate passar de maxX
			int nx = (int) Math.ceil((cam.maxX() - x0) / Cena.TAM_TILE);
			int nz = (int) Math.ceil((cam.maxZ() - z0) / Cena.TAM_TILE);
			assertTrue(x0 <= cam.minX() && x0 + nx * Cena.TAM_TILE >= cam.maxX());
			assertTrue(z0 <= cam.minZ() && z0 + nz * Cena.TAM_TILE >= cam.maxZ());
			assertTrue(nx * nz < 100, "numero fixo e pequeno de tiles: " + nx * nz);
			vistos.add((long) nx * 1000 + nz);
			for (int k = 0; k < 4; k++) {
				// os cantos da area visivel estao na borda da tela
				float[] ndc = cam.paraNdc(cam.cantoX(k), 0f, cam.cantoZ(k));
				assertEquals(1f, Math.max(Math.abs(ndc[0]), Math.abs(ndc[1])), 1e-3);
			}
		}
		assertTrue(vistos.size() <= 4, "a grade de tiles tem tamanho praticamente constante");
	}
}
