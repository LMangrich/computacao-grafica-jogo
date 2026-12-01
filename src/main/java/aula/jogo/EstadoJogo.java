package aula.jogo;

/**
 * Maquina de estados do jogo.
 *  PLAYING   relogio, movimento, armas e colisoes rodando
 *  LEVEL_UP  dt = 0 (tudo congelado) ate o jogador escolher uma das 3 melhorias
 *  GAME_OVER jogador.hp <= 0
 *  VICTORY   tempo >= duracaoAlvo
 */
public enum EstadoJogo {
	PLAYING, LEVEL_UP, GAME_OVER, VICTORY
}
