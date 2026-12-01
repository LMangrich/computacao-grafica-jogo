package aula.fisica;

import static org.junit.jupiter.api.Assertions.*;

import java.util.Arrays;
import java.util.HashSet;
import java.util.Random;
import java.util.Set;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import aula.TesteUtil;
import aula.armas.TipoArma;
import aula.jogo.Mundo;
import aula.obj.Inimigo;
import aula.obj.Object3D;
import aula.obj.Projetil;
import aula.ondas.TipoInimigo;
import aula.util.Pool;

/** Deteccao (fase larga e estreita) e resposta das colisoes. */
class ColisoesTest {
	private static final float DT = TesteUtil.DT;

	@Test
	@DisplayName("circulo x circulo: d < r1 + r2 (encostar exatamente nao conta)")
	void circulos() {
		assertTrue(Colisoes.circulos(0, 0, 1, 1.5f, 0, 1));
		assertFalse(Colisoes.circulos(0, 0, 1, 2f, 0, 1), "tangentes");
		assertFalse(Colisoes.circulos(0, 0, 1, 3f, 0, 1));
		assertTrue(Colisoes.circulos(0, 0, 1, 1.2f, 1.2f, 1)); // d = 1,697 < 2
		assertFalse(Colisoes.circulos(0, 0, 1, 1.5f, 1.5f, 1)); // d = 2,12 > 2
	}

	@Test
	@DisplayName("segmento x circulo: pega o tiro que atravessaria o inimigo entre dois frames")
	void segmentoEvitaTunelamento() {
		// projetil anda de x = -1 ate x = +1 num frame; inimigo pequeno em x = 0
		float r = 0.25f + 0.2f;
		assertFalse(Colisoes.circulos(-1f, 0f, 0.2f, 0f, 0f, 0.25f), "no comeco do frame nao encosta");
		assertFalse(Colisoes.circulos(1f, 0f, 0.2f, 0f, 0f, 0.25f), "no fim do frame nao encosta");
		float t = Colisoes.segmentoCirculo(-1f, 0f, 1f, 0f, 0f, 0f, r);
		assertEquals(0.5f, t, 1e-6, "mas o caminho passa pelo centro");
		assertEquals(-1f, Colisoes.segmentoCirculo(-1f, 1f, 1f, 1f, 0f, 0f, r), "passa longe");
		assertEquals(-1f, Colisoes.segmentoCirculo(-3f, 0f, -1f, 0f, 0f, 0f, r), "para antes");
		assertEquals(0f, Colisoes.segmentoCirculo(0.1f, 0f, 0.1f, 0f, 0f, 0f, r), 1e-6, "segmento parado");
	}

	@Test
	@DisplayName("circulo x retangulo orientado (chicote), inclusive girado 45 graus")
	void circuloRetangulo() {
		// retangulo 4 x 1 centrado na origem ao longo de x
		assertTrue(Colisoes.circuloRetangulo(1.9f, 0f, 0.2f, 0, 0, 1, 0, 2f, 0.5f));
		assertTrue(Colisoes.circuloRetangulo(2.1f, 0f, 0.2f, 0, 0, 1, 0, 2f, 0.5f), "raspando a ponta");
		assertFalse(Colisoes.circuloRetangulo(2.3f, 0f, 0.2f, 0, 0, 1, 0, 2f, 0.5f));
		assertFalse(Colisoes.circuloRetangulo(0f, 0.8f, 0.2f, 0, 0, 1, 0, 2f, 0.5f), "do lado");
		// quina: ponto (2,0.5) + 0,2 na diagonal
		assertTrue(Colisoes.circuloRetangulo(2.1f, 0.6f, 0.2f, 0, 0, 1, 0, 2f, 0.5f));
		assertFalse(Colisoes.circuloRetangulo(2.2f, 0.7f, 0.2f, 0, 0, 1, 0, 2f, 0.5f));

		// o mesmo retangulo girado 45 graus
		float s = (float) Math.sqrt(0.5);
		assertTrue(Colisoes.circuloRetangulo(1.4f, 1.4f, 0.2f, 0, 0, s, s, 2f, 0.5f), "na diagonal");
		assertFalse(Colisoes.circuloRetangulo(1.9f, 0f, 0.2f, 0, 0, s, s, 2f, 0.5f), "fora do retangulo girado");
	}

	@Test
	@DisplayName("grade espacial: encontra exatamente os mesmos vizinhos que a forca bruta, sem repetir")
	void gradeIgualAForcaBruta() {
		Random rnd = new Random(11);
		Pool<Object3D> pool = new Pool<>(600, () -> new Object3D(0, 0, 0));
		for (int i = 0; i < 600; i++) {
			Object3D o = pool.obter();
			o.x = (rnd.nextFloat() - 0.5f) * 60f;
			o.z = (rnd.nextFloat() - 0.5f) * 60f;
		}
		GradeEspacial grade = new GradeEspacial(2f, 600);
		grade.construir(pool);
		int[] saida = new int[600];
		for (int q = 0; q < 300; q++) {
			float x = (rnd.nextFloat() - 0.5f) * 70f;
			float z = (rnd.nextFloat() - 0.5f) * 70f;
			float r = rnd.nextFloat() * 5f;
			int n = grade.consultar(x, z, r, saida);
			Set<Integer> candidatos = new HashSet<>();
			for (int i = 0; i < n; i++) {
				assertTrue(candidatos.add(saida[i]), "indice repetido");
			}
			for (int i = 0; i < pool.ativos(); i++) {
				Object3D o = pool.get(i);
				if (Math.hypot(o.x - x, o.z - z) < r) {
					assertTrue(candidatos.contains(i), "a grade perdeu um vizinho");
				}
			}
		}
	}

	@Test
	@DisplayName("separacao por projecao: inimigos no mesmo ponto se afastam ate encostar, o pesado anda menos")
	void separacaoEntreInimigos() {
		Mundo m = TesteUtil.mundoIsolado();
		Inimigo leve = m.gerarInimigo(TipoInimigo.RASTEJANTE, 10f, 0f);
		Inimigo pesado = m.gerarInimigo(TipoInimigo.BRUTO, 10f, 0f);
		leve.velocidade = 0;
		pesado.velocidade = 0;
		m.atualizar(DT);
		assertTrue(leve.distancia2(pesado) > 0, "sairam do mesmo ponto");
		TesteUtil.passos(m, 60);
		float soma = leve.raio + pesado.raio;
		assertEquals(soma, Math.sqrt(leve.distancia2(pesado)), 1e-2, "encostados, sem sobreposicao");
		float andouLeve = (float) Math.hypot(leve.x - 10f, leve.z);
		float andouPesado = (float) Math.hypot(pesado.x - 10f, pesado.z);
		assertEquals(pesado.massa / leve.massa, andouLeve / andouPesado, 1e-2, "deslocamento ~ 1 / massa");
	}

	@Test
	@DisplayName("uma multidao de 300 inimigos em volta do jogador fica sem sobreposicao relevante")
	void multidaoSemSobreposicao() {
		Mundo m = TesteUtil.mundoIsolado();
		Random rnd = new Random(2);
		for (int i = 0; i < 300; i++) {
			m.gerarInimigo(TipoInimigo.RASTEJANTE, (rnd.nextFloat() - 0.5f) * 30f, (rnd.nextFloat() - 0.5f) * 30f);
		}
		TesteUtil.passos(m, 60 * 15);
		float pior = 0f;
		for (int i = 0; i < m.inimigos.ativos(); i++) {
			Inimigo a = m.inimigos.get(i);
			for (int k = i + 1; k < m.inimigos.ativos(); k++) {
				Inimigo b = m.inimigos.get(k);
				float pen = a.raio + b.raio - (float) Math.sqrt(a.distancia2(b));
				pior = Math.max(pior, pen);
			}
			float penJogador = a.raio + m.jogador.raio - (float) Math.sqrt(a.distancia2(m.jogador));
			assertTrue(penJogador < 0.05f, "inimigo dentro do jogador: " + penJogador);
		}
		assertTrue(pior < 0.25f, "maior sobreposicao entre inimigos: " + pior);
	}

	@Test
	@DisplayName("projetil com perfuracao 1 acerta o PRIMEIRO inimigo do caminho, nao o segundo")
	void projetilAcertaOPrimeiroDoCaminho() {
		Mundo m = TesteUtil.mundoIsolado();
		Inimigo longe = TesteUtil.alvoFixo(m, 1.5f, 0f, 100f);
		Inimigo perto = TesteUtil.alvoFixo(m, 0.9f, 0f, 100f);
		Projetil p = m.projeteis.obter();
		// rapido: atravessa os dois num unico frame
		p.iniciar(TipoArma.FACA, -1f, 0f, 1f, 0f, 200f, 0.1f, 7f, 1f, 1, 0f);
		m.atualizar(DT);
		assertEquals(93f, perto.hp, 1e-4);
		assertEquals(100f, longe.hp, 1e-4);
		assertFalse(p.vivo);
	}

	@Test
	@DisplayName("contato: o jogador leva o MAIOR dano entre quem encosta, com 0,5 s de invulnerabilidade")
	void danoDeContatoComIFrames() {
		Mundo m = TesteUtil.mundoIsolado();
		m.jogador.invencivel = false;
		Inimigo fraco = m.gerarInimigo(TipoInimigo.RASTEJANTE, 0.7f, 0f);
		Inimigo forte = m.gerarInimigo(TipoInimigo.BRUTO, -0.9f, 0f);
		fraco.velocidade = 0;
		forte.velocidade = 0;
		m.atualizar(DT);
		assertEquals(100f - TipoInimigo.BRUTO.dano, m.jogador.hp, 1e-4);
		// foram empurrados para fora do jogador (massa "infinita")
		assertEquals(fraco.raio + m.jogador.raio, Math.sqrt(fraco.distancia2(m.jogador)), 1e-4);
		assertEquals(forte.raio + m.jogador.raio, Math.sqrt(forte.distancia2(m.jogador)), 1e-4);

		fraco.velocidade = TipoInimigo.RASTEJANTE.velocidade; // voltam a encostar
		forte.velocidade = TipoInimigo.BRUTO.velocidade;
		TesteUtil.passos(m, 25); // < 0,5 s
		assertEquals(90f, m.jogador.hp, 1e-4, "ainda invulneravel");
		TesteUtil.passos(m, 10); // passou de 0,5 s
		assertEquals(80f, m.jogador.hp, 1e-4);
		assertEquals(2, m.estatisticas.golpesRecebidos);
	}
}
