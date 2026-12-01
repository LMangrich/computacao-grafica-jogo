package aula.armas;

/**
 * Atributos de uma arma em um nivel (uma linha da tabela de dados).
 *
 * @param dano        dano base por acerto (multiplicado por jogador.multDano)
 * @param recarga     segundos entre ataques (multiplicado por jogador.multRecarga)
 * @param quantidade  projeteis por ataque (Chicote: 1 = frente, 2 = frente e tras)
 * @param area        raio do projetil / escala do golpe / raio da aura
 * @param velocidade  velocidade do projetil (0 para armas sem projetil)
 * @param duracao     tempo de vida do projetil ou do golpe
 * @param perfuracao  quantos inimigos um projetil atravessa
 * @param impulso     forca do knockback
 * @param descricao   texto mostrado na escolha de melhoria
 */
public record NivelArma(float dano, float recarga, int quantidade, float area, float velocidade, float duracao,
		int perfuracao, float impulso, String descricao) {
}
