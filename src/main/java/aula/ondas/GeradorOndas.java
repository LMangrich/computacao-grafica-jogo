package aula.ondas;

import java.util.Random;

import aula.obj.Inimigo;
import aula.obj.Object3D;
import aula.util.Pool;

/**
 * Sistema C: gerador de ondas guiado por dados (TabelaOndas).
 *
 * Anel de nascimento: sorteia um angulo em [0, 2*pi) e coloca o inimigo a uma
 * distancia fixa R do jogador, logo fora da area visivel da camera
 * (R = canto visivel mais distante + margem, calculado pela Camera).
 *
 * Inimigos que ficaram longe demais (o jogador fugiu deles) sao reciclados:
 * voltam para o anel, perto da acao, em vez de ficarem ocupando o pool.
 */
public class GeradorOndas {
	/** Acima de R * este fator o inimigo e reposicionado no anel. */
	public static final float FATOR_RECICLAGEM = 1.6f;

	private final Onda[] tabela;
	private final float[] proximo;
	private final Random rnd;

	public int gerados = 0;
	/** Nascimentos perdidos porque o pool de inimigos estava cheio. */
	public int descartados = 0;
	public int reciclados = 0;

	public GeradorOndas(Onda[] tabela, Random rnd) {
		this.tabela = tabela;
		this.rnd = rnd;
		this.proximo = new float[tabela.length];
		for (int i = 0; i < tabela.length; i++) {
			proximo[i] = tabela[i].inicio();
		}
	}

	public Onda[] tabela() {
		return tabela;
	}

	/** Pula a linha do tempo para t sem gerar os lotes que ficaram para tras. */
	public void pularPara(float t) {
		for (int i = 0; i < tabela.length; i++) {
			Onda o = tabela[i];
			if (t > o.inicio()) {
				float k = (float) Math.ceil((t - o.inicio()) / o.intervalo());
				proximo[i] = o.inicio() + k * o.intervalo();
			}
		}
	}

	public void atualizar(float tempo, Pool<Inimigo> inimigos, Object3D jogador, float raioSpawn) {
		for (int i = 0; i < tabela.length; i++) {
			Onda o = tabela[i];
			// "while" para nao perder lotes se um frame demorar mais que o intervalo
			while (tempo >= proximo[i] && proximo[i] < o.fim()) {
				for (int q = 0; q < o.quantidade(); q++) {
					gerarNoAnel(o.tipo(), o.multVida(), inimigos, jogador, raioSpawn);
				}
				proximo[i] += o.intervalo();
			}
		}
		reciclarDistantes(inimigos, jogador, raioSpawn);
	}

	/** Nasce um inimigo num ponto aleatorio do anel de raio R em volta do jogador. */
	public Inimigo gerarNoAnel(TipoInimigo tipo, float multVida, Pool<Inimigo> inimigos, Object3D jogador,
			float raioSpawn) {
		Inimigo e = inimigos.obter();
		if (e == null) {
			descartados++;
			return null;
		}
		float ang = rnd.nextFloat() * 2f * (float) Math.PI;
		float r = raioSpawn + tipo.raio;
		e.iniciar(tipo, jogador.x + (float) Math.cos(ang) * r, jogador.z + (float) Math.sin(ang) * r, multVida,
				jogador);
		gerados++;
		return e;
	}

	private void reciclarDistantes(Pool<Inimigo> inimigos, Object3D jogador, float raioSpawn) {
		float limite = raioSpawn * FATOR_RECICLAGEM;
		float limite2 = limite * limite;
		for (int i = 0; i < inimigos.ativos(); i++) {
			Inimigo e = inimigos.get(i);
			if (!e.vivo || e.distancia2(jogador) <= limite2) {
				continue;
			}
			float ang = rnd.nextFloat() * 2f * (float) Math.PI;
			float r = raioSpawn + e.raio;
			e.x = jogador.x + (float) Math.cos(ang) * r;
			e.z = jogador.z + (float) Math.sin(ang) * r;
			e.empX = 0;
			e.empZ = 0;
			reciclados++;
		}
	}
}
