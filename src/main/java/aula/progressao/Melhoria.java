package aula.progressao;

import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import aula.armas.Arma;
import aula.armas.NivelArma;
import aula.armas.TipoArma;
import aula.obj.Jogador;

/**
 * Uma das opcoes mostradas na tela de LEVEL_UP.
 *
 * As armas tem niveis: escolher de novo uma arma que voce ja tem deixa ESSA arma
 * mais forte (Nv 1 -> Nv 2), nao cria outra. Por isso o texto da carta mostra o
 * nivel e exatamente o que muda (ex.: "Dano 3 -> 4", "Raio 1,6 -> 1,9").
 * A descricao tem uma linha por item, separadas por '\n'.
 */
public record Melhoria(Tipo tipo, TipoArma arma, TipoPassiva passiva, int nivelNovo, String titulo,
		String descricao) {

	public enum Tipo {
		NOVA_ARMA, NIVEL_ARMA, PASSIVA
	}

	private static final DecimalFormat NUM = new DecimalFormat("0.##",
			DecimalFormatSymbols.getInstance(Locale.forLanguageTag("pt-BR")));

	/** Arma que o jogador ainda nao tem: entra no inventario no nivel 1. */
	public static Melhoria novaArma(TipoArma t) {
		NivelArma n = t.nivel(1);
		List<String> linhas = new ArrayList<>();
		linhas.add(t.descricao + (t.automatica ? " (sem clicar)" : ""));
		linhas.add("Dano " + num(n.dano()) + " a cada " + num(n.recarga()) + " s");
		return new Melhoria(Tipo.NOVA_ARMA, t, null, 1, t.nome + "  Nv 1", String.join("\n", linhas));
	}

	/** Arma que o jogador ja tem: a MESMA arma sobe um nivel. */
	public static Melhoria nivelArma(Arma a) {
		int de = a.nivel;
		int para = a.nivel + 1;
		return new Melhoria(Tipo.NIVEL_ARMA, a.tipo, null, para, a.tipo.nome + "  Nv " + de + " → " + para,
				String.join("\n", diferencas(a.tipo, a.tipo.nivel(de), a.tipo.nivel(para))));
	}

	public static Melhoria passiva(TipoPassiva p, int nv) {
		String titulo = nv == 1 ? p.nome + "  Nv 1" : p.nome + "  Nv " + (nv - 1) + " → " + nv;
		String efeito = p.rotulo() + " " + p.valor(nv - 1) + " → " + p.valor(nv);
		return new Melhoria(Tipo.PASSIVA, null, p, nv, titulo, p.descricao + "\n" + efeito);
	}

	/** Uma linha "Atributo antes → depois" para cada atributo que muda de um nivel para o outro. */
	static List<String> diferencas(TipoArma t, NivelArma x, NivelArma y) {
		List<String> l = new ArrayList<>();
		comparar(l, "Dano", x.dano(), y.dano(), "");
		comparar(l, t.automatica ? "Intervalo" : "Recarga", x.recarga(), y.recarga(), " s");
		switch (t) {
			case VARINHA -> comparar(l, "Projéteis", x.quantidade(), y.quantidade(), "");
			case FACA -> comparar(l, "Facas", x.quantidade(), y.quantidade(), "");
			case CHICOTE -> {
				if (x.quantidade() == 1 && y.quantidade() == 2) {
					l.add("Golpeia também para trás");
				}
				comparar(l, "Tamanho", x.area() * 100f, y.area() * 100f, "%");
			}
			case AURA -> comparar(l, "Raio", x.area(), y.area(), "");
		}
		comparar(l, "Perfuração", x.perfuracao(), y.perfuracao(), "");
		if (l.isEmpty()) {
			l.add(y.descricao());
		}
		return l;
	}

	private static void comparar(List<String> l, String rotulo, float antes, float depois, String unidade) {
		if (antes != depois) {
			l.add(rotulo + " " + num(antes) + unidade + " → " + num(depois) + unidade);
		}
	}

	static String num(float v) {
		return NUM.format(v);
	}

	public void aplicar(Jogador j) {
		switch (tipo) {
			case NOVA_ARMA -> j.adicionarArma(arma);
			case NIVEL_ARMA -> j.getArma(arma).evoluir();
			case PASSIVA -> j.aplicarPassiva(passiva);
		}
	}
}
