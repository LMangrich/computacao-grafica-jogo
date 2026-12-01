package aula.fisica;

import aula.armas.TipoArma;
import aula.jogo.Mundo;
import aula.obj.Golpe;
import aula.obj.Inimigo;
import aula.obj.Jogador;
import aula.obj.Projetil;
import aula.util.Pool;

/**
 * Sistema D: deteccao e resposta de colisao no plano XZ.
 *
 * Deteccao (fase estreita):
 *  - circulo x circulo ........ inimigo x inimigo, inimigo x jogador, aura x inimigo
 *  - segmento x circulo ....... projetil x inimigo (caminho do frame inteiro, sem tunelamento)
 *  - circulo x retangulo (OBB)  golpe do chicote x inimigo
 *
 * Resposta:
 *  - projecao: inimigos que se sobrepoem sao afastados ao longo da normal,
 *    na proporcao inversa das massas (nao viram uma pilha num ponto so);
 *    o jogador tem massa "infinita": empurra os inimigos e nao e empurrado;
 *  - impulso: knockback do acerto (Inimigo.receberDano divide pela massa);
 *  - dano: vida do inimigo / do jogador.
 */
public class Colisoes {
	public static final float TAM_CELULA = 2.0f;
	/** Maior raio de inimigo (ELITE = 0,95): margem das consultas na grade. */
	public static final float RAIO_MAX_INIMIGO = 1.0f;
	/** Fracao da sobreposicao corrigida em cada passada entre inimigos (1 = projecao completa). */
	public float relaxamento = 1.0f;
	/**
	 * Passadas de separacao por frame (estilo Gauss-Seidel). Corrigir um par pode
	 * empurrar um inimigo para dentro de outro; repetir a passada espalha a correcao
	 * pela multidao. Medido com 300 inimigos em volta do jogador: 1 passada deixa
	 * sobreposicao maxima de 0,59; 4 passadas, 0,16 (raios somados = 0,70).
	 */
	public int iteracoes = 4;

	private final GradeEspacial grade;
	private final int[] candidatos;

	public Colisoes(int capacidadeInimigos) {
		grade = new GradeEspacial(TAM_CELULA, capacidadeInimigos);
		candidatos = new int[capacidadeInimigos];
	}

	// ======================= testes geometricos =======================

	/** Circulo x circulo sem raiz: d^2 < (r1 + r2)^2. */
	public static boolean circulos(float x1, float z1, float r1, float x2, float z2, float r2) {
		float dx = x1 - x2;
		float dz = z1 - z2;
		float s = r1 + r2;
		return dx * dx + dz * dz < s * s;
	}

	/**
	 * Segmento AB x circulo (C, r). Acha o ponto do segmento mais proximo de C:
	 * t = clamp(((C - A) . (B - A)) / |B - A|^2, 0, 1), P = A + t (B - A).
	 * @return t em [0, 1] se |P - C| < r (ha colisao), ou -1 se nao ha.
	 */
	public static float segmentoCirculo(float ax, float az, float bx, float bz, float cx, float cz, float r) {
		float abx = bx - ax;
		float abz = bz - az;
		float len2 = abx * abx + abz * abz;
		float t = 0f;
		if (len2 > 1e-12f) {
			t = ((cx - ax) * abx + (cz - az) * abz) / len2;
			t = Math.max(0f, Math.min(1f, t));
		}
		float px = ax + abx * t - cx;
		float pz = az + abz * t - cz;
		return (px * px + pz * pz < r * r) ? t : -1f;
	}

	/**
	 * Circulo x retangulo orientado. O retangulo tem centro (rx, rz), eixo longo
	 * unitario (ux, uz), meio comprimento hl e meia largura hw.
	 * 1) leva o centro do circulo para as coordenadas locais do retangulo
	 *    (projecao nos eixos u = (ux, uz) e v = (-uz, ux));
	 * 2) "prende" (clamp) esse ponto dentro do retangulo: e o ponto do retangulo
	 *    mais proximo do circulo;
	 * 3) ha colisao se a distancia ate esse ponto e menor que o raio.
	 */
	public static boolean circuloRetangulo(float cx, float cz, float r, float rx, float rz, float ux, float uz,
			float hl, float hw) {
		float dx = cx - rx;
		float dz = cz - rz;
		float lu = dx * ux + dz * uz;
		float lv = -dx * uz + dz * ux;
		float qu = Math.max(-hl, Math.min(hl, lu));
		float qv = Math.max(-hw, Math.min(hw, lv));
		float du = lu - qu;
		float dv = lv - qv;
		return du * du + dv * dv < r * r;
	}

	// ======================= passo de colisao do frame =======================

	public void verificar(Mundo m) {
		grade.construir(m.inimigos);
		danoDeContato(m); // deteccao antes da resposta: quem encostou neste frame
		for (int k = 0; k < iteracoes; k++) {
			separarInimigos(m.inimigos);
			empurrarParaForaDoJogador(m);
		}
		projeteisContraInimigos(m);
		golpesContraInimigos(m);
	}

	/** Resposta por projecao entre inimigos (cada par uma vez: j > i). */
	private void separarInimigos(Pool<Inimigo> inimigos) {
		for (int i = 0; i < inimigos.ativos(); i++) {
			Inimigo a = inimigos.get(i);
			if (!a.vivo) {
				continue;
			}
			int n = grade.consultar(a.x, a.z, a.raio + RAIO_MAX_INIMIGO, candidatos);
			for (int c = 0; c < n; c++) {
				int j = candidatos[c];
				if (j <= i) {
					continue;
				}
				Inimigo b = inimigos.get(j);
				if (!b.vivo) {
					continue;
				}
				float dx = b.x - a.x;
				float dz = b.z - a.z;
				float soma = a.raio + b.raio;
				float d2 = dx * dx + dz * dz;
				if (d2 >= soma * soma) {
					continue;
				}
				float d = (float) Math.sqrt(d2);
				float nx;
				float nz;
				if (d > 1e-5f) {
					nx = dx / d;
					nz = dz / d;
				} else { // mesmo ponto: qualquer direcao serve, mas deterministica
					float ang = i * 2.39996f;
					nx = (float) Math.cos(ang);
					nz = (float) Math.sin(ang);
					d = 0f;
				}
				float pen = (soma - d) * relaxamento;
				float mt = a.massa + b.massa;
				float pa = pen * (b.massa / mt);
				float pb = pen * (a.massa / mt);
				a.x -= nx * pa;
				a.z -= nz * pa;
				b.x += nx * pb;
				b.z += nz * pb;
			}
		}
	}

	/**
	 * Contato inimigo x jogador: o jogador leva o MAIOR dano entre os inimigos que o
	 * tocam neste frame (respeitando os i-frames).
	 */
	private void danoDeContato(Mundo m) {
		Jogador j = m.jogador;
		int n = grade.consultar(j.x, j.z, j.raio + RAIO_MAX_INIMIGO, candidatos);
		float maiorDano = 0f;
		for (int c = 0; c < n; c++) {
			Inimigo e = m.inimigos.get(candidatos[c]);
			if (e.vivo && e.colideCom(j)) {
				maiorDano = Math.max(maiorDano, e.dano);
			}
		}
		if (maiorDano > 0 && j.receberDano(maiorDano)) {
			m.estatisticas.golpesRecebidos++;
			if (!j.invencivel) {
				m.estatisticas.danoRecebido += maiorDano;
			}
		}
	}

	/** Resposta: o jogador tem massa "infinita", entao so o inimigo e empurrado para fora. */
	private void empurrarParaForaDoJogador(Mundo m) {
		Jogador j = m.jogador;
		int n = grade.consultar(j.x, j.z, j.raio + RAIO_MAX_INIMIGO + 0.5f, candidatos);
		for (int c = 0; c < n; c++) {
			Inimigo e = m.inimigos.get(candidatos[c]);
			if (!e.vivo) {
				continue;
			}
			float dx = e.x - j.x;
			float dz = e.z - j.z;
			float soma = e.raio + j.raio;
			float d2 = dx * dx + dz * dz;
			if (d2 >= soma * soma) {
				continue;
			}
			float d = (float) Math.sqrt(d2);
			float nx;
			float nz;
			if (d > 1e-5f) {
				nx = dx / d;
				nz = dz / d;
			} else {
				nx = -j.direcaoX;
				nz = -j.direcaoZ;
			}
			e.x = j.x + nx * soma;
			e.z = j.z + nz * soma;
		}
	}

	/** Cada projetil acerta primeiro o inimigo mais cedo no seu caminho (menor t). */
	private void projeteisContraInimigos(Mundo m) {
		Pool<Projetil> projeteis = m.projeteis;
		for (int p = 0; p < projeteis.ativos(); p++) {
			Projetil pr = projeteis.get(p);
			if (!pr.vivo) {
				continue;
			}
			float mx = (pr.xAnt + pr.x) * 0.5f;
			float mz = (pr.zAnt + pr.z) * 0.5f;
			float sx = pr.x - pr.xAnt;
			float sz = pr.z - pr.zAnt;
			float meio = (float) Math.sqrt(sx * sx + sz * sz) * 0.5f;
			int n = grade.consultar(mx, mz, meio + pr.raio + RAIO_MAX_INIMIGO, candidatos);

			while (pr.vivo) {
				int melhor = -1;
				float melhorT = 2f;
				for (int c = 0; c < n; c++) {
					Inimigo e = m.inimigos.get(candidatos[c]);
					if (!e.vivo || pr.jaAtingiu(e.id)) {
						continue;
					}
					float t = segmentoCirculo(pr.xAnt, pr.zAnt, pr.x, pr.z, e.x, e.z, e.raio + pr.raio);
					if (t >= 0f && t < melhorT) {
						melhorT = t;
						melhor = candidatos[c];
					}
				}
				if (melhor < 0) {
					break;
				}
				Inimigo e = m.inimigos.get(melhor);
				pr.marcarAtingido(e.id);
				aplicarDano(m, e, pr.dano, pr.origem, pr.dirX * pr.impulso, pr.dirZ * pr.impulso);
				pr.perfuracao--;
				if (pr.perfuracao <= 0) {
					pr.vivo = false;
				}
			}
		}
	}

	private void golpesContraInimigos(Mundo m) {
		Pool<Golpe> golpes = m.golpes;
		for (int g = 0; g < golpes.ativos(); g++) {
			Golpe gp = golpes.get(g);
			if (!gp.vivo) {
				continue;
			}
			int n = grade.consultar(gp.x, gp.z, gp.raio + RAIO_MAX_INIMIGO, candidatos);
			for (int c = 0; c < n; c++) {
				Inimigo e = m.inimigos.get(candidatos[c]);
				if (!e.vivo || !gp.podeAtingir(e.id)) {
					continue;
				}
				if (circuloRetangulo(e.x, e.z, e.raio, gp.x, gp.z, gp.dirX, gp.dirZ, gp.meioComprimento,
						gp.meiaLargura)) {
					gp.marcarAtingido(e.id);
					aplicarDano(m, e, gp.dano, gp.origem, gp.dirX * gp.impulso, gp.dirZ * gp.impulso);
				}
			}
		}
	}

	/**
	 * Tique da aura: dano em todos os inimigos que se sobrepoem ao circulo.
	 * E chamado pela arma (fora do passo de colisao), por isso percorre o pool
	 * direto em vez de usar a grade, que pode estar desatualizada nesse momento.
	 * @return quantos inimigos foram atingidos
	 */
	public int aplicarAura(Mundo m, float x, float z, float raio, float dano, TipoArma origem, float impulso) {
		int atingidos = 0;
		Pool<Inimigo> inimigos = m.inimigos;
		for (int i = 0; i < inimigos.ativos(); i++) {
			Inimigo e = inimigos.get(i);
			if (!e.vivo || !circulos(x, z, raio, e.x, e.z, e.raio)) {
				continue;
			}
			float dx = e.x - x;
			float dz = e.z - z;
			float d = (float) Math.sqrt(dx * dx + dz * dz);
			float ix = d > 1e-5f ? dx / d * impulso : 0f;
			float iz = d > 1e-5f ? dz / d * impulso : 0f;
			aplicarDano(m, e, dano, origem, ix, iz);
			atingidos++;
		}
		return atingidos;
	}

	/** Ponto unico por onde passa todo dano de arma: aplica, registra e trata a morte. */
	public static void aplicarDano(Mundo m, Inimigo e, float dano, TipoArma origem, float impX, float impZ) {
		boolean morreu = e.receberDano(dano, impX, impZ);
		m.estatisticas.registrarAcerto(origem, dano, morreu);
		if (morreu) {
			m.aoMatar(e, origem);
		}
	}
}
