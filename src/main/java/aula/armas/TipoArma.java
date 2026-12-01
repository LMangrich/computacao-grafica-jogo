package aula.armas;

/**
 * Tabela de dados das armas: cada arma tem uma lista de niveis (nivel 1 = indice 0).
 * Para balancear o jogo basta mudar os numeros aqui.
 */
public enum TipoArma {
	/** Arquetipo 1: projetil no alvo mais proximo dentro da tela. */
	VARINHA("Varinha", "Atira no inimigo mais próximo", false,
		//            dano recarga qtd  area  veloc dur  perf impulso
		new NivelArma(10, 1.20f, 1, 0.20f, 12f, 1.6f, 1, 2.0f, "Atira no inimigo mais próximo"),
		new NivelArma(10, 1.20f, 2, 0.20f, 12f, 1.6f, 1, 2.0f, "+1 projétil"),
		new NivelArma(15, 1.20f, 2, 0.20f, 12f, 1.6f, 1, 2.0f, "+5 de dano"),
		new NivelArma(15, 1.00f, 3, 0.20f, 13f, 1.6f, 1, 2.0f, "+1 projétil, recarga menor"),
		new NivelArma(20, 0.90f, 3, 0.22f, 14f, 1.6f, 2, 2.5f, "+5 de dano, atravessa 2 inimigos")),

	/** Arquetipo 2: golpe direcional parado na frente do jogador por 0,15 s. */
	CHICOTE("Chicote", "Golpe na direção em que você olha", false,
		new NivelArma(15, 1.40f, 1, 1.00f, 0f, 0.15f, 0, 4.0f, "Golpe à frente"),
		new NivelArma(15, 1.40f, 2, 1.00f, 0f, 0.15f, 0, 4.0f, "Golpeia também para trás"),
		new NivelArma(22, 1.40f, 2, 1.00f, 0f, 0.15f, 0, 4.0f, "+7 de dano"),
		new NivelArma(22, 1.20f, 2, 1.25f, 0f, 0.15f, 0, 5.0f, "+25% de área, recarga menor"),
		new NivelArma(32, 1.20f, 2, 1.25f, 0f, 0.15f, 0, 5.0f, "+10 de dano")),

	/**
	 * Arquetipo 3: area de efeito PASSIVA em volta do jogador (a unica arma que age
	 * sozinha, sem clique). Fraca no nivel 1; cada nivel escolhido a deixa mais forte.
	 * Recarga = intervalo entre os tiques de dano.
	 */
	AURA("Aura", "Fere sozinha quem chega perto", true,
		new NivelArma(3, 1.00f, 1, 1.60f, 0f, 0f, 0, 1.0f, "Fere sozinha quem chega perto"),
		new NivelArma(4, 1.00f, 1, 1.90f, 0f, 0f, 0, 1.0f, "+1 de dano, raio maior"),
		new NivelArma(5, 0.90f, 1, 2.10f, 0f, 0f, 0, 1.2f, "+1 de dano, tique mais rápido"),
		new NivelArma(6, 0.80f, 1, 2.40f, 0f, 0f, 0, 1.2f, "+1 de dano, raio maior"),
		new NivelArma(7, 0.70f, 1, 2.70f, 0f, 0f, 0, 1.5f, "+1 de dano, raio maior, tique mais rápido")),

	/** Extra: projetil reto na lastFacingDirection (usa a direcao do olhar como o Chicote). */
	FACA("Faca", "Arremessa facas para onde você olha", false,
		new NivelArma( 8, 0.80f, 1, 0.15f, 16f, 1.0f, 1, 1.5f, "Faca na direção do olhar"),
		new NivelArma( 8, 0.80f, 2, 0.15f, 16f, 1.0f, 1, 1.5f, "+1 faca"),
		new NivelArma(12, 0.80f, 2, 0.15f, 16f, 1.0f, 1, 1.5f, "+4 de dano"),
		new NivelArma(12, 0.70f, 3, 0.15f, 18f, 1.0f, 2, 1.5f, "+1 faca, atravessa 2 inimigos"),
		new NivelArma(16, 0.60f, 3, 0.15f, 18f, 1.0f, 2, 2.0f, "+4 de dano, recarga menor"));

	public final String nome;
	public final String descricao;
	/** true = ataca sozinha a cada recarga; false = so ataca com clique/Espaco. */
	public final boolean automatica;
	private final NivelArma[] niveis;

	TipoArma(String nome, String descricao, boolean automatica, NivelArma... niveis) {
		this.nome = nome;
		this.descricao = descricao;
		this.automatica = automatica;
		this.niveis = niveis;
	}

	/** Atributos do nivel n (1..nivelMax). */
	public NivelArma nivel(int n) {
		return niveis[n - 1];
	}

	public int nivelMax() {
		return niveis.length;
	}

	public Arma criar() {
		return switch (this) {
			case VARINHA -> new Varinha();
			case CHICOTE -> new Chicote();
			case AURA -> new Aura();
			case FACA -> new Faca();
		};
	}
}
