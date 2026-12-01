package aula.progressao;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;

import aula.armas.Arma;
import aula.armas.TipoArma;
import aula.obj.GemaXP;
import aula.obj.Jogador;
import aula.util.Pool;

/**
 * Sistema E: experiencia, ima de coleta e sorteio das melhorias.
 *
 * Ima: gema parada ate entrar no raio de coleta (pickupRadius). Dali em diante
 * fica "atraida" e ACELERA em direcao ao jogador (v += a*dt) ate encostar nele
 * (teste circulo x circulo), quando vira XP.
 */
public class SistemaExperiencia {
	public static final float ACELERACAO_IMA = 40f;

	public int nivel = 1;
	public int xp = 0;
	public int xpTotal = 0;
	/** Subidas de nivel que ainda nao viraram escolha (varias de uma vez sao possiveis). */
	public int pendentes = 0;
	public int gemasColetadas = 0;

	/** XP necessario para passar do nivel atual para o proximo. */
	public int xpNecessario() {
		return xpNecessario(nivel);
	}

	public static int xpNecessario(int nivel) {
		return 5 + (nivel - 1) * 7;
	}

	public void ganharXp(int valor) {
		xp += valor;
		xpTotal += valor;
		while (xp >= xpNecessario()) {
			xp -= xpNecessario();
			nivel++;
			pendentes++;
		}
	}

	public void soltarGema(Pool<GemaXP> gemas, float x, float z, int valor) {
		GemaXP g = gemas.obter();
		if (g != null) {
			g.iniciar(x, z, valor);
		} else if (gemas.ativos() > 0) {
			// pool cheio: a experiencia nao se perde, soma numa gema que ja existe
			gemas.get(gemas.ativos() - 1).valor += valor;
		}
	}

	public void atualizar(float dt, Pool<GemaXP> gemas, Jogador j) {
		float coleta2 = j.raioColeta * j.raioColeta;
		for (int i = 0; i < gemas.ativos(); i++) {
			GemaXP g = gemas.get(i);
			if (!g.vivo) {
				continue;
			}
			g.anim += dt;
			float dx = j.x - g.x;
			float dz = j.z - g.z;
			float d2 = dx * dx + dz * dz;
			if (!g.atraida && d2 < coleta2) {
				g.atraida = true;
			}
			if (g.atraida) {
				g.velocidade += ACELERACAO_IMA * dt;
				float d = (float) Math.sqrt(d2);
				if (d > 1e-6f) {
					float passo = Math.min(g.velocidade * dt, d);
					g.x += dx / d * passo;
					g.z += dz / d * passo;
				}
			}
			if (g.colideCom(j)) {
				ganharXp(g.valor);
				gemasColetadas++;
				g.vivo = false;
			}
		}
	}

	/**
	 * Sorteia ate n melhorias diferentes entre: subir nivel de arma que o jogador tem,
	 * arma nova (se ha slot livre) e passivas que nao estao no maximo.
	 */
	public List<Melhoria> sortearOpcoes(Jogador j, Random rnd, int n) {
		List<Melhoria> todas = new ArrayList<>();
		for (Arma a : j.armas) {
			if (a.podeEvoluir()) {
				todas.add(Melhoria.nivelArma(a));
			}
		}
		if (j.slotsLivres()) {
			for (TipoArma t : TipoArma.values()) {
				if (!j.temArma(t)) {
					todas.add(Melhoria.novaArma(t));
				}
			}
		}
		for (TipoPassiva p : TipoPassiva.values()) {
			if (j.nivel(p) < p.nivelMax) {
				todas.add(Melhoria.passiva(p, j.nivel(p) + 1));
			}
		}
		Collections.shuffle(todas, rnd);
		// lista vazia = tudo no maximo: o Mundo cura direto em vez de abrir a tela de escolha
		return new ArrayList<>(todas.subList(0, Math.min(n, todas.size())));
	}
}
