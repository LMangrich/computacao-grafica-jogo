package aula.armas;

import aula.jogo.Mundo;
import aula.obj.Jogador;
import aula.obj.Projetil;

/**
 * Projetil reto na lastFacingDirection. Varias facas saem paralelas, lado a lado
 * (deslocadas na perpendicular), como os dois lasers do trab_movimentacao_M2.
 */
public class Faca extends Arma {
	public static final float ESPACAMENTO = 0.35f;

	public Faca() {
		super(TipoArma.FACA);
	}

	@Override
	protected boolean atacar(Mundo m) {
		NivelArma n = stats();
		Jogador j = m.jogador;
		float dx = j.direcaoX;
		float dz = j.direcaoZ;
		float px = -dz; // perpendicular a direcao
		float pz = dx;
		for (int i = 0; i < n.quantidade(); i++) {
			float off = (i - (n.quantidade() - 1) / 2f) * ESPACAMENTO;
			Projetil p = m.projeteis.obter();
			if (p == null) {
				break;
			}
			p.iniciar(tipo, j.x + px * off, j.z + pz * off, dx, dz, n.velocidade(), n.area(), danoAtual(j),
					n.duracao(), n.perfuracao(), n.impulso());
		}
		return true;
	}
}
