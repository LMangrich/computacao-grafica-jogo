package aula.armas;

import aula.jogo.Mundo;
import aula.obj.Golpe;
import aula.obj.Jogador;

/**
 * Arquetipo "golpe direcional": cria uma hitbox retangular PARADA na frente da
 * lastFacingDirection do jogador, que dura 0,15 s. No nivel 2+ cria outra atras.
 */
public class Chicote extends Arma {
	/** Tamanho do retangulo no nivel com area = 1. */
	public static final float COMPRIMENTO = 3.2f;
	public static final float LARGURA = 1.0f;
	/** Distancia do centro do jogador ate o inicio do retangulo. */
	public static final float DESLOCAMENTO = 0.2f;

	public Chicote() {
		super(TipoArma.CHICOTE);
	}

	@Override
	protected boolean atacar(Mundo m) {
		NivelArma n = stats();
		Jogador j = m.jogador;
		float comp = COMPRIMENTO * n.area();
		float larg = LARGURA * n.area();
		float distCentro = DESLOCAMENTO + comp / 2f;
		for (int q = 0; q < n.quantidade(); q++) {
			float s = (q % 2 == 0) ? 1f : -1f; // 0 = frente, 1 = tras
			float dx = j.direcaoX * s;
			float dz = j.direcaoZ * s;
			Golpe g = m.golpes.obter();
			if (g == null) {
				break;
			}
			g.iniciar(tipo, j.x + dx * distCentro, j.z + dz * distCentro, dx, dz, comp / 2f, larg / 2f,
					danoAtual(j), n.duracao(), n.impulso());
		}
		return true;
	}
}
