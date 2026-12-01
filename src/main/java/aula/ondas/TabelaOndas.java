package aula.ondas;

import static aula.ondas.TipoInimigo.*;

/**
 * Linha do tempo da partida (5 minutos). Para mudar a dificuldade basta editar
 * esta tabela: o GeradorOndas nao tem nenhum numero "escondido" no codigo.
 * Faixas podem se sobrepor; com o tempo entram mais faixas, mais densas e com mais vida.
 */
public final class TabelaOndas {
	private TabelaOndas() {
	}

	public static final Onda[] PADRAO = {
		//        inicio  fim   tipo        intervalo qtd multVida
		new Onda(   0,   60, RASTEJANTE,  1.0f,   2, 1.0f),
		new Onda(  20,   90, VELOZ,       2.0f,   3, 1.0f),
		new Onda(  60,  150, RASTEJANTE,  0.6f,   3, 1.5f),
		new Onda(  90,  180, BRUTO,       3.0f,   2, 1.0f),
		new Onda( 120,  121, ELITE,      99.0f,   1, 1.0f), // um elite unico
		new Onda( 150,  240, VELOZ,       0.7f,   4, 1.5f),
		new Onda( 180,  300, RASTEJANTE,  0.4f,   4, 2.0f),
		new Onda( 210,  300, BRUTO,       1.5f,   3, 1.5f),
		new Onda( 240,  241, ELITE,      99.0f,   2, 1.5f), // dois elites
		new Onda( 270,  300, VELOZ,       0.5f,   5, 2.0f),
	};
}
