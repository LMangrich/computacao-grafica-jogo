package aula.ondas;

import static org.junit.jupiter.api.Assertions.*;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Random;
import java.util.Set;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import aula.TesteUtil;
import aula.jogo.Camera;
import aula.jogo.Mundo;
import aula.obj.Inimigo;
import aula.obj.Jogador;
import aula.obj.Object3D;
import aula.util.Pool;

/** Os inimigos miram e perseguem corretamente o personagem principal? */
class PerseguicaoInimigosTest {
	private static final float DT = TesteUtil.DT;

	@Test
	@DisplayName("de qualquer direcao, o inimigo anda exatamente para normalize(jogador - inimigo)")
	void direcaoApontaParaOJogadorDeQualquerLado() {
		Object3D jogador = new Object3D(3f, 0f, -2f);
		for (int k = 0; k < 16; k++) {
			for (float r : new float[] { 0.9f, 5f, 25f }) {
				double ang = k * Math.PI / 8;
				float ex = jogador.x + (float) Math.cos(ang) * r;
				float ez = jogador.z + (float) Math.sin(ang) * r;
				Inimigo e = new Inimigo();
				e.iniciar(TipoInimigo.RASTEJANTE, ex, ez, 1f, jogador);

				e.SimulaSe(DT);

				float esperadoX = (jogador.x - ex) / r;
				float esperadoZ = (jogador.z - ez) / r;
				assertEquals(esperadoX, e.dirX, 1e-5, "dirX no angulo " + k);
				assertEquals(esperadoZ, e.dirZ, 1e-5, "dirZ no angulo " + k);
				// o deslocamento do frame e direcao * velocidade * dt
				float passo = TipoInimigo.RASTEJANTE.velocidade * DT;
				assertEquals(esperadoX * passo, e.x - ex, 1e-5);
				assertEquals(esperadoZ * passo, e.z - ez, 1e-5);
				assertTrue(e.distancia2(jogador) < r * r, "ficou mais perto");
			}
		}
	}

	@ParameterizedTest
	@EnumSource(TipoInimigo.class)
	@DisplayName("a velocidade de perseguicao de cada tipo e a da tabela")
	void velocidadeIgualAoTipo(TipoInimigo tipo) {
		Object3D jogador = new Object3D(0, 0, 0);
		Inimigo e = new Inimigo();
		e.iniciar(tipo, 7f, -4f, 1f, jogador);
		e.SimulaSe(DT);
		assertEquals(tipo.velocidade, Math.hypot(e.vx, e.vz), 1e-4);
	}

	@Test
	@DisplayName("inimigo em cima do jogador nao gera NaN")
	void mesmoPontoNaoGeraNaN() {
		Object3D jogador = new Object3D(1f, 0f, 1f);
		Inimigo e = new Inimigo();
		e.iniciar(TipoInimigo.VELOZ, 1f, 1f, 1f, jogador);
		e.SimulaSe(DT);
		assertFalse(Float.isNaN(e.x) || Float.isNaN(e.z) || Float.isNaN(e.dirX));
	}

	@ParameterizedTest
	@EnumSource(TipoInimigo.class)
	@DisplayName("no mundo completo a distancia cai a cada frame ate encostar no jogador, no tempo previsto")
	void aproximacaoMonotonaAteOContato(TipoInimigo tipo) {
		Mundo m = TesteUtil.mundoIsolado();
		Inimigo e = m.gerarInimigo(tipo, -15f, 0f);
		float contato = tipo.raio + m.jogador.raio;
		float anterior = (float) Math.sqrt(e.distancia2(m.jogador));
		int frames = 0;
		while (anterior > contato + 1e-3f && frames < 3000) {
			m.atualizar(DT);
			frames++;
			float d = (float) Math.sqrt(e.distancia2(m.jogador));
			assertTrue(d < anterior, "a distancia aumentou no frame " + frames);
			anterior = d;
		}
		float esperado = (15f - contato) / tipo.velocidade;
		assertEquals(esperado, frames * DT, 2 * DT, "tempo ate o contato");
		assertEquals(contato, anterior, 1e-3, "parou encostado, sem atravessar o jogador");
	}

	@Test
	@DisplayName("inimigos seguem um jogador que anda em circulo e todos o alcancam")
	void seguemOJogadorEmMovimento() {
		Mundo m = TesteUtil.mundoIsolado();
		Jogador j = m.jogador;
		// Perseguicao pura (sempre na direcao atual do alvo) so alcanca quem anda em
		// circulo se o perseguidor for mais rapido; mais lento, ele cai num circulo
		// interno e fica para tras (curva de perseguicao). Por isso o jogador anda a
		// 2,5 u/s aqui, mais devagar que o Veloz (3,6 u/s).
		j.velocidade = 2.5f;
		Inimigo[] es = new Inimigo[8];
		boolean[] encostou = new boolean[8];
		for (int k = 0; k < 8; k++) {
			double a = k * Math.PI / 4;
			es[k] = m.gerarInimigo(TipoInimigo.VELOZ, (float) Math.cos(a) * 12f, (float) Math.sin(a) * 12f);
		}
		float[] antesX = new float[8];
		float[] antesZ = new float[8];
		for (int f = 0; f < 60 * 20; f++) {
			float t = f * DT;
			j.entradaX = (float) Math.cos(t);
			j.entradaZ = (float) Math.sin(t);
			for (int k = 0; k < 8; k++) {
				antesX[k] = es[k].x;
				antesZ[k] = es[k].z;
			}
			m.atualizar(DT);
			for (int k = 0; k < 8; k++) {
				Inimigo e = es[k];
				// o jogador anda primeiro no frame; o inimigo mira na posicao NOVA dele,
				// a partir de onde o inimigo estava antes do frame
				float vx = j.x - antesX[k];
				float vz = j.z - antesZ[k];
				float d = (float) Math.sqrt(vx * vx + vz * vz);
				if (d > 1e-3f) {
					float dot = (e.dirX * vx + e.dirZ * vz) / d;
					assertTrue(dot > 0.9999f, "inimigo " + k + " nao estava mirando o jogador (cos = " + dot + ")");
				}
				if (Math.sqrt(e.distancia2(j)) <= e.raio + j.raio + 1e-3) {
					encostou[k] = true;
				}
			}
		}
		// Quem chega por ultimo fica na segunda fileira: a colisao entre inimigos nao
		// deixa atravessar quem ja esta encostado. Entao: a maioria encosta no jogador
		// e todos terminam colados nele (1a ou 2a fileira: contato + um diametro).
		int encostaram = 0;
		for (int k = 0; k < 8; k++) {
			encostaram += encostou[k] ? 1 : 0;
			float segundaFileira = es[k].raio + j.raio + 2 * es[k].raio + 0.15f;
			assertTrue(Math.sqrt(es[k].distancia2(j)) < segundaFileira, "inimigo " + k + " ficou para tras");
		}
		assertTrue(encostaram >= 5, "encostaram no jogador: " + encostaram);
	}

	@Test
	@DisplayName("ondas reais: todos os inimigos nascidos convergem e cercam o jogador, que leva o dano certo")
	void inimigosDaOndaCercamOJogador() {
		Onda[] tabela = { new Onda(0, 5, TipoInimigo.RASTEJANTE, 1f, 2, 1f) }; // 5 lotes x 2 = 10
		Mundo m = new Mundo(TesteUtil.camera(), 99L, tabela);
		m.jogador.armas.clear();
		m.subirNivelAtivo = false;

		Map<Integer, float[]> antes = new HashMap<>();
		int verificados = 0;
		for (int f = 0; f < 60 * 15; f++) {
			antes.clear();
			for (int i = 0; i < m.inimigos.ativos(); i++) {
				Inimigo e = m.inimigos.get(i);
				antes.put(e.id, new float[] { e.x, e.z });
			}
			m.atualizar(DT);
			for (int i = 0; i < m.inimigos.ativos(); i++) {
				Inimigo e = m.inimigos.get(i);
				float[] p = antes.get(e.id);
				if (p == null) {
					continue; // nasceu neste frame
				}
				float vx = m.jogador.x - p[0];
				float vz = m.jogador.z - p[1];
				float d = (float) Math.sqrt(vx * vx + vz * vz);
				if (d > 1e-3f) {
					float dot = (e.dirX * vx + e.dirZ * vz) / d;
					assertTrue(dot > 0.9999f, "inimigo " + e.id + " nao mirava o jogador (cos = " + dot + ")");
					verificados++;
				}
			}
		}
		assertTrue(verificados > 5000);
		assertEquals(10, m.ondas.gerados);
		assertEquals(10, m.inimigos.ativos());
		for (int i = 0; i < m.inimigos.ativos(); i++) {
			Inimigo e = m.inimigos.get(i);
			assertTrue(Math.sqrt(e.distancia2(m.jogador)) < 2.2, "inimigo " + e.id + " nao chegou ao jogador");
		}
		// dano de contato: so o dano do tipo, uma vez a cada 0,5 s (i-frames)
		assertTrue(m.estatisticas.golpesRecebidos > 5);
		assertEquals(m.estatisticas.golpesRecebidos * TipoInimigo.RASTEJANTE.dano, m.estatisticas.danoRecebido, 1e-3);
		assertEquals(Jogador.VIDA_BASE - m.estatisticas.danoRecebido, m.jogador.hp, 1e-3);
	}

	@Test
	@DisplayName("anel de nascimento: raio fixo, sempre fora da tela, angulos espalhados")
	void anelDeNascimentoForaDaTela() {
		Camera cam = TesteUtil.camera();
		Jogador j = new Jogador();
		j.x = 100f;
		j.z = -50f;
		cam.seguir(j);
		float R = cam.raioSpawn();
		GeradorOndas g = new GeradorOndas(new Onda[0], new Random(5));
		Pool<Inimigo> pool = new Pool<>(10, Inimigo::new);
		int[] quadrantes = new int[4];
		for (int i = 0; i < 4000; i++) {
			TipoInimigo tipo = TipoInimigo.values()[i % 4];
			Inimigo e = g.gerarNoAnel(tipo, 1f, pool, j, R);
			assertEquals(R + tipo.raio, Math.sqrt(e.distancia2(j)), 1e-3, "raio do anel");
			// o corpo inteiro (centro +- raio) esta fora da tela
			assertFalse(cam.naTela(e.x, e.z));
			assertFalse(cam.naTela(e.x + e.raio, e.z));
			assertFalse(cam.naTela(e.x - e.raio, e.z));
			assertFalse(cam.naTela(e.x, e.z + e.raio));
			assertFalse(cam.naTela(e.x, e.z - e.raio));
			quadrantes[(e.x >= j.x ? 0 : 1) + (e.z >= j.z ? 0 : 2)]++;
			e.vivo = false;
			pool.recolher();
		}
		for (int q : quadrantes) {
			assertTrue(q > 850 && q < 1150, "angulos mal distribuidos: " + java.util.Arrays.toString(quadrantes));
		}
		// e o proprio jogador esta na tela, no centro
		assertTrue(cam.naTela(j.x, j.z));
	}

	@Test
	@DisplayName("tabela de ondas: cada tipo so nasce dentro da sua faixa de tempo e na quantidade da tabela")
	void tabelaDeOndasRespeitaAsFaixas() {
		Onda[] tabela = TabelaOndas.PADRAO;
		GeradorOndas g = new GeradorOndas(tabela, new Random(1));
		Pool<Inimigo> pool = new Pool<>(20000, Inimigo::new);
		Object3D jogador = new Object3D(0, 0, 0);
		float R = 19f;

		Map<TipoInimigo, Integer> contagem = new HashMap<>();
		Set<Integer> framesComElite = new HashSet<>();
		float t = 0;
		int f = 0;
		while (t < 302f) {
			f++;
			t = f * DT;
			int antes = pool.ativos();
			g.atualizar(t, pool, jogador, R);
			for (int i = antes; i < pool.ativos(); i++) {
				TipoInimigo tipo = pool.get(i).tipo;
				contagem.merge(tipo, 1, Integer::sum);
				boolean permitido = false;
				for (Onda o : tabela) {
					if (o.tipo() == tipo && t >= o.inicio() && t < o.fim() + DT) {
						permitido = true;
					}
				}
				assertTrue(permitido, tipo + " nasceu fora da sua faixa, em t = " + t);
				if (tipo == TipoInimigo.ELITE) {
					framesComElite.add(f);
				}
			}
		}
		// quantidade esperada = mesmo laco de float do gerador
		Map<TipoInimigo, Integer> esperado = new HashMap<>();
		for (Onda o : tabela) {
			int lotes = 0;
			for (float p = o.inicio(); p < o.fim(); p += o.intervalo()) {
				lotes++;
			}
			esperado.merge(o.tipo(), lotes * o.quantidade(), Integer::sum);
		}
		assertEquals(esperado, contagem);
		assertEquals(3, contagem.get(TipoInimigo.ELITE), "1 elite aos 2:00 e 2 aos 4:00");
		assertEquals(2, framesComElite.size(), "elites nascem em exatamente dois momentos");
		assertEquals(0, g.descartados);
	}

	@Test
	@DisplayName("inimigo que ficou longe demais volta para o anel (mesmo objeto, mesmo id)")
	void inimigosDistantesSaoReciclados() {
		Mundo m = TesteUtil.mundoIsolado();
		float R = m.camera.raioSpawn();
		Inimigo e = m.gerarInimigo(TipoInimigo.RASTEJANTE, 2.5f * R, 0f);
		int id = e.id;
		m.ondasAtivas = true; // o gerador tambem faz a reciclagem
		m.atualizar(DT);
		assertTrue(e.vivo);
		assertEquals(id, e.id);
		assertEquals(1, m.ondas.reciclados);
		assertTrue(Math.sqrt(e.distancia2(m.jogador)) <= R + e.raio + 1e-3);
	}
}
