package aula.obj;

import java.util.ArrayList;

import aula.armas.Arma;
import aula.armas.TipoArma;
import aula.progressao.TipoPassiva;

/**
 * Sistema A (jogador): movimento 2D, direcao do olhar, vida e inventario.
 *
 * Movimento: posicao += normalize(entrada) * velocidade * dt.
 * Normalizar a entrada impede que andar na diagonal seja sqrt(2) vezes mais rapido.
 */
public class Jogador extends Object3D {
	public static final int MAX_ARMAS = 3;
	public static final float VELOCIDADE_BASE = 5f;
	public static final float RAIO_COLETA_BASE = 2.5f;
	public static final float VIDA_BASE = 100f;
	/** Depois de levar dano o jogador fica imune por este tempo (i-frames). */
	public static final float INVULNERAVEL_APOS_DANO = 0.5f;

	/** Entrada de movimento (teclado, autopiloto ou testes escrevem aqui). */
	public float entradaX = 0;
	public float entradaZ = 0;

	/**
	 * Botao de ataque neste frame (clique esquerdo ou Espaco). As armas so atacam
	 * quando ele esta ativo E a recarga delas ja terminou.
	 */
	public boolean atacando = false;

	/** lastFacingDirection: ultima direcao de movimento, comeca em (1, 0). */
	public float direcaoX = 1;
	public float direcaoZ = 0;
	public boolean movendo = false;

	public float hpMax = VIDA_BASE;
	public float hp = VIDA_BASE;
	public float velocidade = VELOCIDADE_BASE;
	/** pickupRadius: gemas dentro deste raio sao puxadas pelo ima. */
	public float raioColeta = RAIO_COLETA_BASE;
	public float multDano = 1f;
	/** cooldownMultiplier: recarga das armas = recarga base * multRecarga. */
	public float multRecarga = 1f;
	public float invulneravel = 0f;

	/** Tempo que o aviso de cura (pocao + "+N" no canto superior esquerdo) fica na tela. */
	public static final float DURACAO_AVISO_CURA = 2.5f;
	/** Vida recuperada mostrada no aviso (curas seguidas se somam enquanto ele aparece). */
	public float avisoCura = 0f;
	/** Segundos que o aviso de cura ainda fica na tela (0 = escondido). */
	public float tempoAvisoCura = 0f;
	/** Usado so no benchmark de FPS para a partida nao acabar no meio da medicao. */
	public boolean invencivel = false;

	public final ArrayList<Arma> armas = new ArrayList<>(MAX_ARMAS);
	public final int[] nivelPassiva = new int[TipoPassiva.values().length];

	public Jogador() {
		super(0, 0, 0);
		raio = 0.5f;
	}

	@Override
	public void SimulaSe(float dt) {
		float len2 = entradaX * entradaX + entradaZ * entradaZ;
		movendo = len2 > 1e-6f;
		if (movendo) {
			float inv = 1f / (float) Math.sqrt(len2);
			float nx = entradaX * inv;
			float nz = entradaZ * inv;
			x += nx * velocidade * dt;
			z += nz * velocidade * dt;
			direcaoX = nx;
			direcaoZ = nz;
		}
		if (invulneravel > 0) {
			invulneravel = Math.max(0f, invulneravel - dt);
		}
		if (tempoAvisoCura > 0) {
			tempoAvisoCura = Math.max(0f, tempoAvisoCura - dt);
		}
	}

	/**
	 * Recupera vida sem passar de hpMax e liga o aviso do HUD com o quanto foi
	 * realmente recuperado. Com a vida cheia nada acontece (e nao aparece aviso).
	 * @return vida recuperada de fato
	 */
	public float curar(float quantidade) {
		float ganho = Math.max(0f, Math.min(hpMax, hp + quantidade) - hp);
		if (ganho > 0f) {
			hp += ganho;
			avisoCura = (tempoAvisoCura > 0f ? avisoCura : 0f) + ganho;
			tempoAvisoCura = DURACAO_AVISO_CURA;
		}
		return ganho;
	}

	/** Aplica dano de contato. Retorna false se o jogador ainda estava imune. */
	public boolean receberDano(float dano) {
		if (invulneravel > 0 || dano <= 0) {
			return false;
		}
		if (!invencivel) {
			hp -= dano;
		}
		invulneravel = INVULNERAVEL_APOS_DANO;
		return true;
	}

	// ---------------- inventario ----------------

	public Arma getArma(TipoArma tipo) {
		for (int i = 0; i < armas.size(); i++) {
			if (armas.get(i).tipo == tipo) {
				return armas.get(i);
			}
		}
		return null;
	}

	public boolean temArma(TipoArma tipo) {
		return getArma(tipo) != null;
	}

	public boolean slotsLivres() {
		return armas.size() < MAX_ARMAS;
	}

	/** Coloca uma arma nova no inventario (nivel 1). Falha se nao ha slot ou se ja tem. */
	public boolean adicionarArma(TipoArma tipo) {
		if (!slotsLivres() || temArma(tipo)) {
			return false;
		}
		armas.add(tipo.criar());
		return true;
	}

	public int nivel(TipoPassiva p) {
		return nivelPassiva[p.ordinal()];
	}

	public boolean aplicarPassiva(TipoPassiva p) {
		if (nivel(p) >= p.nivelMax) {
			return false;
		}
		nivelPassiva[p.ordinal()]++;
		recalcularAtributos();
		if (p == TipoPassiva.CORACAO) {
			curar(p.bonusPorNivel);
		}
		return true;
	}

	/** Atributos = base modificada pelos niveis dos itens passivos. */
	public void recalcularAtributos() {
		multDano = 1f + TipoPassiva.FORCA.bonusPorNivel * nivel(TipoPassiva.FORCA);
		multRecarga = 1f - TipoPassiva.FOCO.bonusPorNivel * nivel(TipoPassiva.FOCO);
		velocidade = VELOCIDADE_BASE * (1f + TipoPassiva.BOTAS.bonusPorNivel * nivel(TipoPassiva.BOTAS));
		raioColeta = RAIO_COLETA_BASE * (1f + TipoPassiva.IMA.bonusPorNivel * nivel(TipoPassiva.IMA));
		hpMax = VIDA_BASE + TipoPassiva.CORACAO.bonusPorNivel * nivel(TipoPassiva.CORACAO);
		hp = Math.min(hp, hpMax);
	}
}
