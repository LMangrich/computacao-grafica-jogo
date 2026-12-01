package aula.armas;

import static org.junit.jupiter.api.Assertions.*;

import java.util.stream.Stream;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.MethodSource;

import aula.TesteUtil;
import aula.jogo.Autopiloto;
import aula.jogo.EstadoJogo;
import aula.jogo.Mundo;
import aula.obj.Golpe;
import aula.obj.Inimigo;
import aula.obj.Jogador;
import aula.obj.Projetil;
import aula.progressao.TipoPassiva;

/** As armas estao certas, so atacam quando o jogador ataca e causam o dano correto nas ondas? */
class ArmasTest {
	private static final float DT = TesteUtil.DT;

	// ======================= ataque manual =======================

	@Test
	@DisplayName("sem o botao, as armas de clique nao atacam (mesmo prontas); so a Aura, passiva, age sozinha")
	void semBotaoNaoAtaca() {
		Mundo m = TesteUtil.mundoIsolado();
		m.jogador.atacando = false;
		Inimigo alvo = TesteUtil.alvoFixo(m, 1.5f, 0f, 1000f);
		Arma v = darArma(m, TipoArma.VARINHA, 1);
		Arma c = darArma(m, TipoArma.CHICOTE, 1);
		Arma a = darArma(m, TipoArma.AURA, 1);
		TesteUtil.passos(m, 60 * 3);
		for (Arma arma : new Arma[] { v, c }) {
			assertEquals(0, arma.ataques, arma.tipo + " atacou sem o jogador mandar");
			assertEquals(0f, arma.cooldownTimer, arma.tipo + " deveria estar pronta");
			assertEquals(1f, arma.prontidao(m.jogador), 1e-6);
		}
		assertEquals(3, a.ataques, "a aura agiu sozinha em t = 0, 1 e 2 s");
		assertEquals(1000f - 3 * 3f, alvo.hp, 1e-3, "so o dano da aura");
		assertEquals(0, m.projeteis.ativos());
		assertEquals(0, m.golpes.ativos());
	}

	@Test
	@DisplayName("um clique (um frame com o botao) faz cada arma de clique pronta atacar uma unica vez")
	void umCliqueUmAtaque() {
		Mundo m = TesteUtil.mundoIsolado();
		m.jogador.atacando = false;
		Inimigo alvo = TesteUtil.alvoFixo(m, 1.5f, 0f, 1000f);
		Arma v = darArma(m, TipoArma.VARINHA, 1);
		Arma c = darArma(m, TipoArma.CHICOTE, 1);
		TesteUtil.passos(m, 30);

		m.jogador.atacando = true; // clique
		m.atualizar(DT);
		m.jogador.atacando = false;
		TesteUtil.passos(m, 60 * 3);

		for (Arma arma : new Arma[] { v, c }) {
			assertEquals(1, arma.ataques, arma.tipo.nome);
		}
		assertEquals(1000f - 10f - 15f, alvo.hp, 1e-3, "um tiro e um golpe");
	}

	@Test
	@DisplayName("clicar durante a recarga nao ataca e nao fica guardado para depois")
	void cliqueNaRecargaEPerdido() {
		Mundo m = TesteUtil.mundoIsolado();
		m.jogador.atacando = false;
		TesteUtil.alvoFixo(m, 3f, 0f, 1000f);
		Arma v = darArma(m, TipoArma.VARINHA, 1); // recarga 1,2 s

		m.jogador.atacando = true;
		m.atualizar(DT); // ataca
		m.jogador.atacando = false;
		TesteUtil.passos(m, 30); // 0,5 s: ainda recarregando
		m.jogador.atacando = true;
		m.atualizar(DT); // clique durante a recarga
		m.jogador.atacando = false;
		assertEquals(1, v.ataques);
		TesteUtil.passos(m, 60 * 3); // a recarga acaba, mas ninguem clicou
		assertEquals(1, v.ataques);
		assertEquals(0f, v.cooldownTimer);
	}

	@Test
	@DisplayName("clicar sem parar (ou segurar) nao ataca mais rapido que a recarga")
	void spamDeCliquesRespeitaRecarga() {
		Mundo segurando = TesteUtil.mundoIsolado();
		Mundo clicando = TesteUtil.mundoIsolado();
		for (Mundo m : new Mundo[] { segurando, clicando }) {
			TesteUtil.alvoFixo(m, 3f, 0f, 1e6f);
			darArma(m, TipoArma.VARINHA, 1);
		}
		for (int f = 0; f < 60 * 10; f++) {
			segurando.jogador.atacando = true;
			clicando.jogador.atacando = (f % 2 == 0); // um clique a cada 2 frames
			segurando.atualizar(DT);
			clicando.atualizar(DT);
		}
		int periodo = (int) Math.ceil(1.2f / DT); // frames por recarga
		int esperado = 1 + (60 * 10 - 1) / periodo;
		assertEquals(esperado, segurando.jogador.getArma(TipoArma.VARINHA).ataques, 1);
		assertEquals(esperado, clicando.jogador.getArma(TipoArma.VARINHA).ataques, 1);
	}

	private static Arma darArma(Mundo m, TipoArma tipo, int nivel) {
		assertTrue(m.jogador.adicionarArma(tipo));
		Arma a = m.jogador.getArma(tipo);
		while (a.nivel < nivel) {
			a.evoluir();
		}
		return a;
	}

	// ======================= tabela de dados =======================

	@ParameterizedTest
	@EnumSource(TipoArma.class)
	@DisplayName("tabela: 5 niveis, dano nunca diminui, recarga nunca aumenta, nivel para no maximo")
	void tabelaDeNiveisConsistente(TipoArma tipo) {
		assertEquals(5, tipo.nivelMax());
		for (int n = 2; n <= tipo.nivelMax(); n++) {
			NivelArma a = tipo.nivel(n - 1);
			NivelArma b = tipo.nivel(n);
			assertTrue(b.dano() >= a.dano(), "dano caiu no nivel " + n);
			assertTrue(b.recarga() <= a.recarga(), "recarga subiu no nivel " + n);
			assertTrue(b.quantidade() >= a.quantidade());
			assertTrue(b.area() >= a.area());
			assertFalse(b.descricao().isBlank());
		}
		Arma arma = tipo.criar();
		assertEquals(tipo, arma.tipo);
		for (int i = 0; i < 10; i++) {
			arma.evoluir();
		}
		assertEquals(tipo.nivelMax(), arma.nivel);
		assertFalse(arma.podeEvoluir());
	}

	@Test
	@DisplayName("inventario: no maximo 3 armas e sem repetir")
	void inventarioLimitado() {
		Jogador j = new Jogador();
		assertTrue(j.adicionarArma(TipoArma.VARINHA));
		assertFalse(j.adicionarArma(TipoArma.VARINHA), "arma repetida");
		assertTrue(j.adicionarArma(TipoArma.CHICOTE));
		assertTrue(j.adicionarArma(TipoArma.AURA));
		assertFalse(j.adicionarArma(TipoArma.FACA), "passou do limite de slots");
		assertEquals(Jogador.MAX_ARMAS, j.armas.size());
	}

	// ======================= dano exato em todos os niveis =======================

	static Stream<Arguments> todasAsArmasEmTodosOsNiveis() {
		Stream.Builder<Arguments> b = Stream.builder();
		for (TipoArma t : TipoArma.values()) {
			for (int n = 1; n <= t.nivelMax(); n++) {
				b.add(Arguments.of(t, n, 0));
				b.add(Arguments.of(t, n, 3)); // com Forca nivel 3 (+30% de dano)
			}
		}
		return b.build();
	}

	@ParameterizedTest(name = "{0} nivel {1}, Forca {2}")
	@MethodSource("todasAsArmasEmTodosOsNiveis")
	@DisplayName("cada acerto causa exatamente dano_do_nivel * multDano")
	void danoExatoPorAcerto(TipoArma tipo, int nivel, int nivelForca) {
		Mundo m = TesteUtil.mundoIsolado();
		for (int i = 0; i < nivelForca; i++) {
			m.jogador.aplicarPassiva(TipoPassiva.FORCA);
		}
		Arma arma = darArma(m, tipo, nivel);
		// alvo a 1,5 na frente (direcao padrao (1, 0)): dentro do chicote, da aura e na linha da faca
		Inimigo alvo = TesteUtil.alvoFixo(m, 1.5f, 0f, 1e6f);

		int frames = 0;
		while (m.estatisticas.acertos(tipo) == 0 && frames < 120) {
			m.atualizar(DT);
			frames++;
		}
		float esperado = tipo.nivel(nivel).dano() * (1f + 0.10f * nivelForca);
		int acertos = m.estatisticas.acertos(tipo);
		assertTrue(acertos > 0, "a arma nao acertou o alvo em 2 s");
		assertEquals(esperado, arma.danoAtual(m.jogador), 1e-4);
		assertEquals(esperado, m.estatisticas.danoMinAcerto[tipo.ordinal()], 1e-4);
		assertEquals(esperado, m.estatisticas.danoMaxAcerto[tipo.ordinal()], 1e-4);
		assertEquals(acertos * esperado, 1e6f - alvo.hp, 0.5, "vida perdida = acertos * dano");
		assertEquals(acertos * esperado, m.estatisticas.dano(tipo), 1e-2);
	}

	// ======================= Varinha =======================

	@Test
	@DisplayName("varinha: mira o inimigo mais proximo DENTRO da tela, mesmo havendo um mais perto fora dela")
	void varinhaMiraNoMaisProximoNaTela() {
		Mundo m = TesteUtil.mundoIsolado();
		Inimigo foraDaTela = TesteUtil.alvoFixo(m, 0f, 8.6f, 1000f); // logo abaixo da borda inferior
		Inimigo naTelaPerto = TesteUtil.alvoFixo(m, 8f, -5f, 1000f);
		Inimigo naTelaLonge = TesteUtil.alvoFixo(m, -11f, -6f, 1000f);
		assertFalse(m.camera.naTela(foraDaTela.x, foraDaTela.z), "pre-condicao: fora da tela");
		assertTrue(m.camera.naTela(naTelaPerto.x, naTelaPerto.z), "pre-condicao: na tela");
		assertTrue(m.camera.naTela(naTelaLonge.x, naTelaLonge.z), "pre-condicao: na tela");
		assertTrue(foraDaTela.distancia2(m.jogador) < naTelaPerto.distancia2(m.jogador));

		Varinha v = (Varinha) darArma(m, TipoArma.VARINHA, 1);
		assertSame(naTelaPerto, v.alvoMaisProximo(m));

		m.atualizar(DT);
		assertEquals(1, m.projeteis.ativos());
		Projetil p = m.projeteis.get(0);
		double d = Math.hypot(8f, -5f);
		assertEquals(8f / d, p.dirX, 1e-5);
		assertEquals(-5f / d, p.dirZ, 1e-5);

		TesteUtil.passos(m, 60); // < 1,2 s: ainda nao houve um segundo disparo
		assertEquals(990f, naTelaPerto.hp, 1e-4, "levou um tiro de 10");
		assertEquals(1000f, foraDaTela.hp, "fora da tela nao e alvo");
		assertEquals(0, m.projeteis.ativos(), "projetil consumido no acerto");
	}

	@Test
	@DisplayName("varinha: sem inimigo na tela nao dispara; dispara no frame em que um aparece")
	void varinhaSemAlvoNaoDispara() {
		Mundo m = TesteUtil.mundoIsolado();
		Arma v = darArma(m, TipoArma.VARINHA, 1);
		TesteUtil.alvoFixo(m, 0f, 30f, 100f); // longe e fora da tela
		TesteUtil.passos(m, 120);
		assertEquals(0, v.ataques);
		assertEquals(0, m.projeteis.ativos());
		assertTrue(v.cooldownTimer <= 0f, "fica pronta esperando um alvo");

		TesteUtil.alvoFixo(m, 4f, 0f, 100f);
		m.atualizar(DT);
		assertEquals(1, v.ataques);
		assertEquals(1, m.projeteis.ativos());
	}

	@Test
	@DisplayName("varinha nivel 2: dois projeteis, um em cada um dos dois inimigos mais proximos")
	void varinhaNivel2DoisAlvos() {
		Mundo m = TesteUtil.mundoIsolado();
		Inimigo a = TesteUtil.alvoFixo(m, 3f, 0f, 1000f);
		Inimigo b = TesteUtil.alvoFixo(m, 0f, -4f, 1000f);
		Inimigo c = TesteUtil.alvoFixo(m, -9f, 0f, 1000f);
		darArma(m, TipoArma.VARINHA, 2);
		m.atualizar(DT);
		assertEquals(2, m.projeteis.ativos());
		TesteUtil.passos(m, 60);
		assertEquals(990f, a.hp, 1e-4);
		assertEquals(990f, b.hp, 1e-4);
		assertEquals(1000f, c.hp, 1e-4, "o terceiro mais proximo nao e alvo com 2 projeteis");
	}

	@Test
	@DisplayName("varinha nivel 5: atravessa 2 inimigos em linha e para no segundo")
	void varinhaPerfuracao() {
		Mundo m = TesteUtil.mundoIsolado();
		Inimigo a = TesteUtil.alvoFixo(m, 2f, 0f, 1000f);
		Inimigo b = TesteUtil.alvoFixo(m, 4f, 0f, 1000f);
		Inimigo c = TesteUtil.alvoFixo(m, 6f, 0f, 1000f);
		Arma v = darArma(m, TipoArma.VARINHA, 5);
		m.atualizar(DT); // 3 projeteis (um mirando cada inimigo), todos na mesma linha +x
		assertEquals(3, m.projeteis.ativos());
		TesteUtil.passos(m, 30);
		assertEquals(1, v.ataques);
		assertEquals(1000f - 3 * 20f, a.hp, 1e-3, "os 3 projeteis de 20 passam primeiro por a");
		assertEquals(1000f - 3 * 20f, b.hp, 1e-3, "cada um atravessou a e acertou b");
		assertEquals(1000f, c.hp, 1e-3, "perfuracao 2 acaba em b");
	}

	@Test
	@DisplayName("recarga = base * multRecarga (Foco), e a arma dispara nesse ritmo")
	void recargaUsaMultiplicador() {
		Mundo m = TesteUtil.mundoIsolado();
		m.jogador.aplicarPassiva(TipoPassiva.FOCO);
		m.jogador.aplicarPassiva(TipoPassiva.FOCO);
		assertEquals(0.84f, m.jogador.multRecarga, 1e-6);
		TesteUtil.alvoFixo(m, 3f, 0f, 1e6f);
		Arma v = darArma(m, TipoArma.VARINHA, 1);

		m.atualizar(DT);
		assertEquals(1, v.ataques);
		assertEquals(1.2f * 0.84f, v.cooldownTimer, 1e-5, "timer = recarga base * multiplicador");

		TesteUtil.passos(m, 60 * 10 - 1);
		int esperado = 1 + (int) ((10f - DT) / (Math.ceil(1.2f * 0.84f / DT) * DT));
		assertEquals(esperado, v.ataques, 1);
	}

	// ======================= Chicote =======================

	@Test
	@DisplayName("chicote: acerta so na frente da lastFacingDirection (padrao (1, 0)), uma vez por golpe")
	void chicoteAcertaNaFrente() {
		Mundo m = TesteUtil.mundoIsolado();
		Inimigo frente = TesteUtil.alvoFixo(m, 2f, 0f, 1000f);
		Inimigo tras = TesteUtil.alvoFixo(m, -2f, 0f, 1000f);
		Inimigo lado = TesteUtil.alvoFixo(m, 0f, 3f, 1000f);
		darArma(m, TipoArma.CHICOTE, 1);

		m.atualizar(DT);
		assertEquals(1, m.golpes.ativos());
		Golpe g = m.golpes.get(0);
		assertEquals(1f, g.dirX, 1e-6);
		assertEquals(0f, g.dirZ, 1e-6);
		assertEquals(0.15f, g.duracao, 1e-6);

		TesteUtil.passos(m, 5); // o golpe ainda existe; o inimigo continua dentro dele
		assertEquals(1, m.golpes.ativos());
		assertEquals(985f, frente.hp, 1e-4, "15 de dano, uma unica vez");
		assertEquals(1000f, tras.hp);
		assertEquals(1000f, lado.hp);

		TesteUtil.passos(m, 6); // 0,15 s depois: o golpe acabou
		assertEquals(0, m.golpes.ativos());
	}

	@Test
	@DisplayName("chicote nivel 2: golpeia tambem para tras")
	void chicoteNivel2AcertaAtras() {
		Mundo m = TesteUtil.mundoIsolado();
		Inimigo frente = TesteUtil.alvoFixo(m, 2f, 0f, 1000f);
		Inimigo tras = TesteUtil.alvoFixo(m, -2f, 0f, 1000f);
		darArma(m, TipoArma.CHICOTE, 2);
		TesteUtil.passos(m, 3);
		assertEquals(985f, frente.hp, 1e-4);
		assertEquals(985f, tras.hp, 1e-4);
	}

	@Test
	@DisplayName("chicote: usa a ultima direcao de movimento mesmo com o jogador parado")
	void chicoteUsaUltimaDirecao() {
		Mundo m = TesteUtil.mundoIsolado();
		m.jogador.entradaX = -1f; // anda para a esquerda...
		TesteUtil.passos(m, 10);
		m.jogador.entradaX = 0f; // ...e para
		TesteUtil.passos(m, 10);
		assertEquals(-1f, m.jogador.direcaoX, 1e-6);
		assertEquals(0f, m.jogador.direcaoZ, 1e-6);

		float px = m.jogador.x;
		Inimigo esquerda = TesteUtil.alvoFixo(m, px - 2f, 0f, 1000f);
		Inimigo direita = TesteUtil.alvoFixo(m, px + 2f, 0f, 1000f);
		darArma(m, TipoArma.CHICOTE, 1);
		TesteUtil.passos(m, 3);
		assertEquals(985f, esquerda.hp, 1e-4);
		assertEquals(1000f, direita.hp, 1e-4);
	}

	// ======================= Aura =======================

	@Test
	@DisplayName("aura: dano em todos os inimigos que se sobrepoem ao circulo, a cada tique, e em mais ninguem")
	void auraDanificaQuemEstaDentro() {
		Mundo m = TesteUtil.mundoIsolado();
		Inimigo dentro1 = TesteUtil.alvoFixo(m, 1.0f, 0f, 1000f);
		Inimigo dentro2 = TesteUtil.alvoFixo(m, 0f, -1.5f, 1000f);
		Inimigo naBorda = TesteUtil.alvoFixo(m, -1.9f, 0f, 1000f); // 1,9 < 1,6 + 0,35: se sobrepoe
		Inimigo fora = TesteUtil.alvoFixo(m, 0f, 2.1f, 1000f); // 2,1 > 1,95
		Aura aura = (Aura) darArma(m, TipoArma.AURA, 1);

		m.atualizar(DT); // tique imediato
		assertEquals(3, aura.ultimosAtingidos);
		// tiques em t = 0; 1; 2 -> 3 tiques em 2,1 s
		TesteUtil.passos(m, (int) (2.1f / DT) - 1);
		assertEquals(3, aura.ataques);
		for (Inimigo e : new Inimigo[] { dentro1, dentro2, naBorda }) {
			assertEquals(1000f - 3 * 3f, e.hp, 1e-4);
		}
		assertEquals(1000f, fora.hp, 1e-4);
	}

	@Test
	@DisplayName("aura: o raio cresce com o nivel e o tique respeita a recarga com Foco")
	void auraRaioETique() {
		Mundo m = TesteUtil.mundoIsolado();
		Inimigo e = TesteUtil.alvoFixo(m, 2.1f, 0f, 1000f); // fora no nivel 1 (1,95), dentro no 2 (2,25)
		Aura aura = (Aura) darArma(m, TipoArma.AURA, 1);
		TesteUtil.passos(m, 5);
		assertEquals(1000f, e.hp, 1e-4);
		aura.evoluir();
		assertEquals(1.9f, aura.raioAtual(), 1e-6);
		for (int i = 0; i < 5; i++) {
			m.jogador.aplicarPassiva(TipoPassiva.FOCO); // multRecarga = 1 - 5 * 0,08 = 0,6
		}
		int antes = aura.ataques;
		while (aura.ataques == antes) {
			m.atualizar(DT);
		}
		assertEquals(1.0f * 0.6f, aura.cooldownTimer, 1e-5, "proximo tique em 1,0 * 0,6 s");
		assertEquals(996f, e.hp, 1e-4, "nivel 2 alcanca o inimigo a 2,1: 4 de dano");

		int ticks = aura.ataques;
		TesteUtil.passos(m, 60 * 9);
		assertEquals(Math.round(9f / 0.6f), aura.ataques - ticks, 1, "ritmo de 1 tique a cada 0,6 s");
		assertEquals(1000f - 4f * (aura.ataques - ticks + 1), e.hp, 1e-3);
	}

	@Test
	@DisplayName("aura passiva: fere sozinha no seu ritmo; clicar nao acelera; cada tique mostra o anel")
	void auraPassiva() {
		Mundo semClique = TesteUtil.mundoIsolado();
		Mundo clicando = TesteUtil.mundoIsolado();
		semClique.jogador.atacando = false;
		clicando.jogador.atacando = true;
		Aura[] auras = new Aura[2];
		Inimigo[] alvos = new Inimigo[2];
		Mundo[] mundos = { semClique, clicando };
		for (int i = 0; i < 2; i++) {
			alvos[i] = TesteUtil.alvoFixo(mundos[i], 1.2f, 0f, 1000f);
			auras[i] = (Aura) darArma(mundos[i], TipoArma.AURA, 1);
			TesteUtil.passos(mundos[i], 60 * 5); // tiques em t = 0, 1, 2, 3, 4
		}
		assertEquals(5, auras[0].ataques, "agiu sozinha, sem nenhum clique");
		assertEquals(auras[0].ataques, auras[1].ataques, "segurar o botao nao muda o ritmo da aura");
		assertEquals(1000f - 5 * 3f, alvos[0].hp, 1e-3);

		int antes = auras[0].ataques;
		while (auras[0].ataques == antes) {
			semClique.atualizar(DT);
		}
		assertEquals(0f, auras[0].tempoDesdePulso, 1e-6, "o anel visual recomeca a cada tique");
	}

	@Test
	@DisplayName("aura nao e forte demais: nivel 1 fraca, e cada nivel escolhido aumenta o dano por segundo")
	void auraFracaNoComecoEMaisFortePorNivel() {
		float dpsAnterior = 0f;
		for (int n = 1; n <= TipoArma.AURA.nivelMax(); n++) {
			NivelArma s = TipoArma.AURA.nivel(n);
			float dps = s.dano() / s.recarga();
			assertTrue(dps > dpsAnterior, "nivel " + n + " nao ficou mais forte");
			dpsAnterior = dps;
		}
		NivelArma a1 = TipoArma.AURA.nivel(1);
		NivelArma v1 = TipoArma.VARINHA.nivel(1);
		assertTrue(a1.dano() / a1.recarga() < 0.5f * v1.dano() / v1.recarga(),
				"aura nivel 1 tem menos da metade do dano por segundo da varinha nivel 1");

		// um Rastejante (10 de vida) parado dentro da aura nivel 1 aguenta 3 tiques e cai no 4o
		Mundo m = TesteUtil.mundoIsolado();
		m.jogador.atacando = false;
		Inimigo e = m.gerarInimigo(aula.ondas.TipoInimigo.RASTEJANTE, 1.2f, 0f);
		e.velocidade = 0f;
		darArma(m, TipoArma.AURA, 1);
		TesteUtil.passos(m, (int) (2.5f / DT)); // tiques em 0, 1, 2 s
		assertTrue(e.vivo, "ainda vivo depois de 3 tiques (9 de dano)");
		TesteUtil.passos(m, (int) (0.7f / DT)); // tique em 3 s
		assertFalse(e.vivo, "morre no 4o tique");
	}

	// ======================= Faca =======================

	@Test
	@DisplayName("faca: sai na direcao do olhar e acerta so o que esta nessa linha")
	void facaNaDirecaoDoOlhar() {
		Mundo m = TesteUtil.mundoIsolado();
		m.jogador.entradaZ = -1f; // olha para cima da tela (-z)
		m.atualizar(DT);
		m.jogador.entradaZ = 0f;
		float px = m.jogador.x;
		float pz = m.jogador.z;
		Inimigo cima = TesteUtil.alvoFixo(m, px, pz - 5f, 1000f);
		Inimigo direita = TesteUtil.alvoFixo(m, px + 5f, pz, 1000f);
		darArma(m, TipoArma.FACA, 1);
		m.atualizar(DT);
		Projetil p = m.projeteis.get(0);
		assertEquals(0f, p.dirX, 1e-6);
		assertEquals(-1f, p.dirZ, 1e-6);
		TesteUtil.passos(m, 30);
		assertEquals(992f, cima.hp, 1e-4);
		assertEquals(1000f, direita.hp, 1e-4);
	}

	@Test
	@DisplayName("faca nivel 4: 3 facas paralelas lado a lado")
	void facasParalelas() {
		Mundo m = TesteUtil.mundoIsolado();
		darArma(m, TipoArma.FACA, 4);
		m.atualizar(DT);
		assertEquals(3, m.projeteis.ativos());
		float[] zs = new float[3];
		for (int i = 0; i < 3; i++) {
			Projetil p = m.projeteis.get(i);
			assertEquals(1f, p.dirX, 1e-6);
			zs[i] = p.z;
		}
		java.util.Arrays.sort(zs);
		assertEquals(-Faca.ESPACAMENTO, zs[0], 1e-5);
		assertEquals(0f, zs[1], 1e-5);
		assertEquals(Faca.ESPACAMENTO, zs[2], 1e-5);
	}

	// ======================= contra as ondas de verdade =======================

	@ParameterizedTest
	@EnumSource(TipoArma.class)
	@DisplayName("sozinha contra 90 s das ondas reais: ataca, mata e todo acerto tem o dano da tabela")
	void armaContraAsOndas(TipoArma tipo) {
		Mundo m = new Mundo(TesteUtil.camera(), 2024L);
		m.subirNivelAtivo = false; // nenhuma melhoria muda o dano no meio do teste
		m.jogador.invencivel = true;
		m.jogador.armas.clear();
		Arma arma = darArma(m, tipo, 3);
		Autopiloto bot = new Autopiloto(); // anda em circulos: muda a direcao do olhar

		for (int f = 0; f < 60 * 90; f++) {
			bot.controlar(m, DT);
			m.atualizar(DT);
		}

		assertEquals(EstadoJogo.PLAYING, m.estado);
		float esperado = tipo.nivel(3).dano();
		int acertos = m.estatisticas.acertos(tipo);
		int abates = m.estatisticas.abates(tipo);
		System.out.printf("[ondas] %-8s nv3: %4d ataques, %4d acertos, %4d abates, %6.0f de dano%n", tipo.nome,
				arma.ataques, acertos, abates, m.estatisticas.dano(tipo));

		assertTrue(arma.ataques > 30, "atacou sozinha durante a partida");
		assertTrue(acertos > 40, "acertou as ondas");
		assertTrue(abates > 15, "matou inimigos das ondas");
		assertEquals(esperado, m.estatisticas.danoMinAcerto[tipo.ordinal()], 1e-4);
		assertEquals(esperado, m.estatisticas.danoMaxAcerto[tipo.ordinal()], 1e-4);
		assertEquals(acertos * (double) esperado, m.estatisticas.dano(tipo), 1e-3);
		// todo abate foi desta arma e virou gema: XP coletado + XP no chao = XP dos mortos
		assertEquals(m.abates, abates);
		int xpNoChao = 0;
		for (int i = 0; i < m.gemas.ativos(); i++) {
			xpNoChao += m.gemas.get(i).valor;
		}
		assertEquals(m.estatisticas.xpSolto, m.experiencia.xpTotal + xpNoChao);
	}

	@Test
	@DisplayName("partida com level up ligado: as 3 armas juntas, cada uma com o dano do seu nivel atual")
	void armasJuntasComLevelUp() {
		Mundo m = new Mundo(TesteUtil.camera(), 7L);
		m.jogador.invencivel = true;
		Autopiloto bot = new Autopiloto();
		int levelUps = 0;
		EstadoJogo anterior = m.estado;
		for (int f = 0; f < 60 * 150; f++) {
			bot.controlar(m, DT);
			m.atualizar(DT);
			if (m.estado == EstadoJogo.LEVEL_UP && anterior != EstadoJogo.LEVEL_UP) {
				levelUps++;
			}
			anterior = m.estado;
		}
		assertTrue(levelUps >= 5, "subiu de nivel varias vezes: " + levelUps);
		int somaAbates = 0;
		for (TipoArma t : TipoArma.values()) {
			somaAbates += m.estatisticas.abates(t);
			if (m.estatisticas.acertos(t) > 0) {
				// o dano por acerto fica entre o do nivel 1 e o do nivel atual, com o multiplicador
				Arma a = m.jogador.getArma(t);
				assertNotNull(a, t + " acertou sem estar no inventario");
				float max = a.stats().dano() * m.jogador.multDano + 1e-3f;
				assertTrue(m.estatisticas.danoMaxAcerto[t.ordinal()] <= max);
				assertTrue(m.estatisticas.danoMinAcerto[t.ordinal()] >= t.nivel(1).dano() - 1e-3f);
			}
		}
		assertEquals(m.abates, somaAbates);
		assertTrue(m.abates > 100, "abates: " + m.abates);
	}
}
