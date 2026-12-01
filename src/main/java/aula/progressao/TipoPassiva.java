package aula.progressao;

/**
 * Itens passivos: so mudam atributos do jogador (ver Jogador.recalcularAtributos).
 */
public enum TipoPassiva {
	FORCA  ("Força",   "+10% de dano",              0.10f, 5),
	FOCO   ("Foco",    "-8% de recarga das armas",  0.08f, 5),
	BOTAS  ("Botas",   "+10% de velocidade",        0.10f, 5),
	IMA    ("Ímã",     "+30% de raio de coleta",    0.30f, 5),
	CORACAO("Coração", "+20 de vida máxima e cura", 20f,   5);

	public final String nome;
	public final String descricao;
	public final float bonusPorNivel;
	public final int nivelMax;

	TipoPassiva(String nome, String descricao, float bonusPorNivel, int nivelMax) {
		this.nome = nome;
		this.descricao = descricao;
		this.bonusPorNivel = bonusPorNivel;
		this.nivelMax = nivelMax;
	}

	/** Atributo afetado, para a carta de melhoria ("Dano +10% → +20%"). */
	public String rotulo() {
		return switch (this) {
			case FORCA -> "Dano";
			case FOCO -> "Recarga";
			case BOTAS -> "Velocidade";
			case IMA -> "Coleta";
			case CORACAO -> "Vida máx.";
		};
	}

	/** Efeito acumulado no nivel n (n = 0: sem o item). */
	public String valor(int n) {
		return switch (this) {
			case FORCA, BOTAS, IMA -> "+" + Math.round(bonusPorNivel * n * 100) + "%";
			case FOCO -> "−" + Math.round(bonusPorNivel * n * 100) + "%";
			case CORACAO -> String.valueOf(Math.round(aula.obj.Jogador.VIDA_BASE + bonusPorNivel * n));
		};
	}
}
