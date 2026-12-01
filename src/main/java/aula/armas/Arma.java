package aula.armas;

import aula.jogo.Mundo;
import aula.obj.Jogador;

/**
 * Sistema B: arma presa ao inventario do jogador, disparada pelo botao de ataque.
 *
 * Laco de cada arma:
 *   cooldownTimer = max(0, cooldownTimer - dt)          (a recarga anda sempre)
 *   se cooldownTimer == 0 E (jogador.atacando OU tipo.automatica):
 *       ataca e faz cooldownTimer = recargaBase * jogador.multRecarga
 *
 * Clicar durante a recarga nao faz nada (e nao fica guardado para depois); segurar
 * o botao ataca de novo assim que a recarga acaba. Se nao houver como atacar
 * (ex.: Varinha sem inimigo na tela) a arma continua pronta para o proximo clique.
 * A Aura e automatica: age sozinha a cada recarga, com ou sem clique.
 */
public abstract class Arma {
	public final TipoArma tipo;
	public int nivel = 1;
	/** Comeca em 0: toda arma ataca no primeiro frame em que puder. */
	public float cooldownTimer = 0f;
	/** Quantas vezes atacou (usado nos testes). */
	public int ataques = 0;

	protected Arma(TipoArma tipo) {
		this.tipo = tipo;
	}

	public NivelArma stats() {
		return tipo.nivel(nivel);
	}

	public boolean podeEvoluir() {
		return nivel < tipo.nivelMax();
	}

	public void evoluir() {
		if (podeEvoluir()) {
			nivel++;
		}
	}

	/** Dano por acerto ja com o multiplicador do jogador. */
	public float danoAtual(Jogador j) {
		return stats().dano() * j.multDano;
	}

	/** Recarga real ja com o multiplicador do jogador. */
	public float recargaAtual(Jogador j) {
		return stats().recarga() * j.multRecarga;
	}

	/** 0 = acabou de atacar, 1 = pronta (usado na barra de recarga do HUD). */
	public float prontidao(Jogador j) {
		float r = recargaAtual(j);
		return r <= 0f ? 1f : Math.max(0f, Math.min(1f, 1f - cooldownTimer / r));
	}

	public void atualizar(float dt, Mundo m) {
		cooldownTimer = Math.max(0f, cooldownTimer - dt);
		if (cooldownTimer <= 0f && (m.jogador.atacando || tipo.automatica) && atacar(m)) {
			cooldownTimer = recargaAtual(m.jogador);
			ataques++;
		}
	}

	/** Cria os projeteis/hitboxes ou aplica o dano. Retorna false se nao atacou. */
	protected abstract boolean atacar(Mundo m);
}
