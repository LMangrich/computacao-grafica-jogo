package aula.util;

import java.util.function.Supplier;

import aula.obj.Object3D;

/**
 * Object Pool: todos os objetos sao criados UMA vez, no inicio da partida.
 *
 * Os ativos ficam compactados em [0, ativos) e os livres em [ativos, capacidade).
 *  - obter()    "acorda" um objeto livre (nenhum new durante o jogo, nada para o GC);
 *  - recolher() devolve ao pool os que morreram (vivo == false), trocando cada um
 *               com o ultimo ativo: O(1) por objeto e a lista nunca fica com buracos.
 *
 * Quem chama obter() e responsavel por reiniciar o estado do objeto (metodo iniciar()).
 */
public final class Pool<T extends Object3D> {
	private final Object[] itens;
	private int ativos = 0;

	public Pool(int capacidade, Supplier<T> fabrica) {
		itens = new Object[capacidade];
		for (int i = 0; i < capacidade; i++) {
			T t = fabrica.get();
			t.vivo = false;
			itens[i] = t;
		}
	}

	/** Retorna um objeto livre ja marcado como vivo, ou null se o pool esgotou. */
	@SuppressWarnings("unchecked")
	public T obter() {
		if (ativos == itens.length) {
			return null;
		}
		T t = (T) itens[ativos++];
		t.vivo = true;
		return t;
	}

	/** i-esimo objeto ativo (0 <= i < ativos()). */
	@SuppressWarnings("unchecked")
	public T get(int i) {
		return (T) itens[i];
	}

	public int ativos() {
		return ativos;
	}

	public int capacidade() {
		return itens.length;
	}

	/** Devolve ao pool todos os objetos com vivo == false (chamado uma vez por frame). */
	public void recolher() {
		int i = 0;
		while (i < ativos) {
			if (((Object3D) itens[i]).vivo) {
				i++;
				continue;
			}
			ativos--;
			Object tmp = itens[i];
			itens[i] = itens[ativos];
			itens[ativos] = tmp;
		}
	}

	public void limpar() {
		for (int i = 0; i < ativos; i++) {
			((Object3D) itens[i]).vivo = false;
		}
		ativos = 0;
	}
}
