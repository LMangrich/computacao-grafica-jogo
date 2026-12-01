package aula.progressao;

import static org.junit.jupiter.api.Assertions.*;

import java.util.Arrays;
import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import aula.armas.Arma;
import aula.armas.TipoArma;
import aula.obj.Jogador;

/** As cartas de LEVEL_UP mostram o nivel e o que muda; escolher a mesma arma a deixa mais forte. */
class MelhoriaTest {

	private static List<String> linhas(Melhoria m) {
		return Arrays.asList(m.descricao().split("\n"));
	}

	private static Arma armaNoNivel(TipoArma t, int nivel) {
		Arma a = t.criar();
		while (a.nivel < nivel) {
			a.evoluir();
		}
		return a;
	}

	@Test
	@DisplayName("carta de arma que voce ja tem: \"Nv X → Y\" e uma linha por atributo que muda")
	void cartaDeNivelDeArma() {
		Melhoria aura = Melhoria.nivelArma(armaNoNivel(TipoArma.AURA, 1));
		assertEquals("Aura  Nv 1 → 2", aura.titulo());
		assertEquals(List.of("Dano 3 → 4", "Raio 1,6 → 1,9"), linhas(aura));

		Melhoria varinha = Melhoria.nivelArma(armaNoNivel(TipoArma.VARINHA, 4));
		assertEquals("Varinha  Nv 4 → 5", varinha.titulo());
		assertEquals(List.of("Dano 15 → 20", "Recarga 1 s → 0,9 s", "Perfuração 1 → 2"), linhas(varinha));

		assertEquals(List.of("Golpeia também para trás"),
				linhas(Melhoria.nivelArma(armaNoNivel(TipoArma.CHICOTE, 1))));
		assertEquals(List.of("Recarga 1,4 s → 1,2 s", "Tamanho 100% → 125%"),
				linhas(Melhoria.nivelArma(armaNoNivel(TipoArma.CHICOTE, 3))));
		assertEquals(List.of("Dano 5 → 6", "Intervalo 0,9 s → 0,8 s", "Raio 2,1 → 2,4"),
				linhas(Melhoria.nivelArma(armaNoNivel(TipoArma.AURA, 3))));
	}

	@Test
	@DisplayName("toda subida de nivel de toda arma tem pelo menos uma linha de mudanca")
	void todaSubidaTemTexto() {
		for (TipoArma t : TipoArma.values()) {
			for (int n = 1; n < t.nivelMax(); n++) {
				Melhoria m = Melhoria.nivelArma(armaNoNivel(t, n));
				assertFalse(m.descricao().isBlank(), t + " " + n);
				assertTrue(m.titulo().contains("Nv " + n + " → " + (n + 1)));
			}
		}
	}

	@Test
	@DisplayName("carta de arma nova: Nv 1 com dano e recarga; a Aura avisa que age sem clicar")
	void cartaDeArmaNova() {
		Melhoria faca = Melhoria.novaArma(TipoArma.FACA);
		assertEquals("Faca  Nv 1", faca.titulo());
		assertEquals(List.of("Arremessa facas para onde você olha", "Dano 8 a cada 0,8 s"), linhas(faca));
		Melhoria aura = Melhoria.novaArma(TipoArma.AURA);
		assertEquals(List.of("Fere sozinha quem chega perto (sem clicar)", "Dano 3 a cada 1 s"), linhas(aura));
	}

	@Test
	@DisplayName("carta de item passivo mostra o total acumulado antes e depois")
	void cartaDeItem() {
		Melhoria forca = Melhoria.passiva(TipoPassiva.FORCA, 2);
		assertEquals("Força  Nv 1 → 2", forca.titulo());
		assertEquals(List.of("+10% de dano", "Dano +10% → +20%"), linhas(forca));
		assertEquals("Coração  Nv 1", Melhoria.passiva(TipoPassiva.CORACAO, 1).titulo());
		assertEquals("Vida máx. 100 → 120", linhas(Melhoria.passiva(TipoPassiva.CORACAO, 1)).get(1));
		assertEquals("Recarga −16% → −24%", linhas(Melhoria.passiva(TipoPassiva.FOCO, 3)).get(1));
	}

	@Test
	@DisplayName("escolher de novo a mesma arma deixa ESSA arma mais forte, sem criar outra")
	void mesmaArmaFicaMaisForte() {
		Jogador j = new Jogador();
		j.adicionarArma(TipoArma.VARINHA);
		Arma varinha = j.getArma(TipoArma.VARINHA);
		float danoAntes = varinha.danoAtual(j);

		Melhoria.nivelArma(varinha).aplicar(j);
		Melhoria.nivelArma(varinha).aplicar(j);

		assertSame(varinha, j.getArma(TipoArma.VARINHA), "e a mesma arma");
		assertEquals(1, j.armas.size(), "nenhuma arma nova ocupou slot");
		assertEquals(3, varinha.nivel);
		assertTrue(varinha.danoAtual(j) > danoAntes);
		assertEquals(TipoArma.VARINHA.nivel(3).quantidade(), varinha.stats().quantidade());
	}
}
