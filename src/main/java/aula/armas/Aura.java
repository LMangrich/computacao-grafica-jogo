package aula.armas;

import aula.jogo.Mundo;

/**
 * Arquetipo "area de efeito": circulo PASSIVO centrado no jogador (TipoArma.AURA e
 * automatica, nao precisa de clique). A cada tique (recarga) fere todos os inimigos
 * que se sobrepoem ao circulo (teste circulo x circulo da Colisoes).
 */
public class Aura extends Arma {
	/** Duracao do anel desenhado a cada tique (mostra que a aura acabou de ferir). */
	public static final float DURACAO_PULSO = 0.3f;

	/** Inimigos atingidos no ultimo tique (usado nos testes e no efeito visual). */
	public int ultimosAtingidos = 0;
	/** Segundos desde o ultimo tique (a Cena desenha o anel enquanto < DURACAO_PULSO). */
	public float tempoDesdePulso = 99f;

	public Aura() {
		super(TipoArma.AURA);
	}

	public float raioAtual() {
		return stats().area();
	}

	@Override
	public void atualizar(float dt, Mundo m) {
		tempoDesdePulso += dt;
		super.atualizar(dt, m);
	}

	@Override
	protected boolean atacar(Mundo m) {
		ultimosAtingidos = m.colisoes.aplicarAura(m, m.jogador.x, m.jogador.z, raioAtual(), danoAtual(m.jogador),
				tipo, stats().impulso());
		tempoDesdePulso = 0f;
		return true; // o tique acontece mesmo sem ninguem dentro
	}
}
