package aula.ondas;

/**
 * Uma linha da tabela de ondas (faixa de tempo).
 * Enquanto inicio <= tempo < fim, a cada "intervalo" segundos nascem
 * "quantidade" inimigos do "tipo", com a vida multiplicada por "multVida".
 *
 * Equivale ao objeto JSON
 *   { "inicio": 60, "fim": 150, "tipo": "RASTEJANTE", "intervalo": 0.6, "quantidade": 3, "multVida": 1.5 }
 */
public record Onda(float inicio, float fim, TipoInimigo tipo, float intervalo, int quantidade, float multVida) {

	/** Quantos lotes esta onda solta do inicio ao fim (o primeiro sai em t = inicio). */
	public int lotes() {
		return (int) Math.ceil((fim - inicio) / intervalo);
	}
}
