"""Testes da carga no PostgreSQL. Usam um banco simulado: nenhum psql é executado de verdade.

Executar: python -m unittest discover data/scripts
"""

import json
import tempfile
import threading
import time
import unittest
from pathlib import Path
from unittest import mock

import carregar_banco as cb
from carregar_banco import Banco, DbConfig, EstadoCarga, LOAD_ORDER, LoadError, carregar
from rf_layout import LAYOUTS

COMPETENCIA = "2026-11"
ETAGS = {"Empresas0.zip": "a", "Empresas1.zip": "b"}
ASSINATURA = cb.assinatura_de(ETAGS)

# CSVs de cada tabela e quantos registros cada um tem (o conteúdo dos arquivos não importa aqui).
ARQUIVOS = {
    "cnaes": {"Cnaes": 3}, "motivos": {"Motivos": 3}, "municipios": {"Municipios": 3},
    "naturezas": {"Naturezas": 3}, "paises": {"Paises": 3}, "qualificacoes": {"Qualificacoes": 3},
    "empresas": {"Empresas0": 5, "Empresas1": 4}, "estabelecimentos": {"Estabelecimentos0": 7},
    "socios": {"Socios0": 2}, "simples": {"Simples": 1},
}
ESPERADO = {t: sum(f.values()) for t, f in ARQUIVOS.items()}
LINHAS_POR_CSV = {f"{stem}.csv": n for files in ARQUIVOS.values() for stem, n in files.items()}


def make_output(root: Path, erros: dict | None = None, skip_csv: str | None = None) -> Path:
    out = root / COMPETENCIA
    for tabela, files in ARQUIVOS.items():
        (out / tabela).mkdir(parents=True)
        for stem in files:
            if f"{stem}.csv" != skip_csv:
                (out / tabela / f"{stem}.csv").write_text("x", encoding="utf-8")
    report = {
        "tabelas": {t: {"records": n} for t, n in ESPERADO.items()},
        "arquivos": {f"{t}/{stem}": {"records": n} for t, files in ARQUIVOS.items() for stem, n in files.items()},
        "erros": erros or {},
    }
    (out / "relatorio_processamento.json").write_text(json.dumps(report), encoding="utf-8")
    return out


class FakeBanco:
    """Banco em memória com a mesma interface de Banco; registra o que foi feito."""

    def __init__(self, atual=None, contagens=None, ausentes=(), falha_em=None, objetos_pendentes=(), pausa=0.0,
                 orfaos=None, descartes=None, indices_criados=False, indices_falham=False, contagens_gravadas=None):
        self.eventos: list = []
        self.indices_criados = indices_criados  # o que aplicar_indices devolve: criou algo?
        self.indices_falham = indices_falham
        self.orfaos = dict(orfaos or {})  # órfãos por tabela que a carga vai trazer nos CSVs
        self.descartes = dict(descartes or {})
        self.contagens_gravadas = dict(contagens_gravadas) if contagens_gravadas else None  # carga_contagens
        self.atual = atual
        self.tabelas = dict(contagens or {t: 0 for t in LOAD_ORDER})
        self.carregados: set[str] = set()
        self.ausentes = list(ausentes)
        self.falha_em = falha_em
        self.objetos = list(objetos_pendentes)  # (tabela, nome) retirados e ainda não recriados
        self.pausa = pausa
        self._lock = threading.Lock()
        self._ativos = self.max_ativos = 0

    def verificar(self): self.eventos.append("verificar")
    def tabelas_ausentes(self, tabelas): return self.ausentes
    def garantir_controle(self): self.eventos.append("controle")
    def status_atual(self): return self.atual
    def contagens(self, tabelas): return dict(self.tabelas)
    def arquivos_carregados(self, competencia): return set(self.carregados)
    def analisar(self, tabelas): self.eventos.append(("analisar", tuple(tabelas)))

    def aplicar_indices(self, script):
        self.eventos.append("indices")
        if self.indices_falham:
            raise LoadError("extensão pg_trgm indisponível")
        return self.indices_criados

    def iniciar_carga(self, competencia, assinatura):
        self.eventos.append("truncate")
        self.tabelas = {t: 0 for t in LOAD_ORDER}
        self.carregados = set()
        self.descartes = {}
        self.contagens_gravadas = None
        self.atual = EstadoCarga(competencia, assinatura, "carregando")

    def descartados(self, competencia): return dict(self.descartes)

    def remover_orfaos(self, competencia, tabela):
        self.eventos.append(("orfaos", tabela))
        n = self.orfaos.pop(tabela, 0)
        self.tabelas[tabela] -= n
        if n:
            self.descartes[tabela] = self.descartes.get(tabela, 0) + n
        return n, "11111111" if n else ""

    def registrar_inicio(self, competencia, assinatura):
        self.eventos.append("registrar_inicio")
        self.contagens_gravadas = None
        self.atual = EstadoCarga(competencia, assinatura, "carregando")

    def desmontar(self, tabelas):
        self.eventos.append(("desmontar", tuple(tabelas)))
        self.objetos += [(t, f"{t}_pkey") for t in tabelas] + [("estabelecimentos", "fk_estab_empresa")]

    def objetos_pendentes(self):
        return list(self.objetos)

    def restaurar(self, tabela, nome):
        self.eventos.append(("restaurar", nome))
        self.objetos.remove((tabela, nome))

    def carregar_arquivo(self, tabela, colunas, csv, competencia):
        with self._lock:
            self._ativos += 1
            self.max_ativos = max(self.max_ativos, self._ativos)
        try:
            if self.pausa:
                time.sleep(self.pausa)
            if csv.name == self.falha_em:
                raise LoadError("falha simulada")
            with self._lock:
                self.eventos.append(("carga", csv.name))
                self.tabelas[tabela] += LINHAS_POR_CSV[csv.name]
                self.carregados.add(csv.name)
        finally:
            with self._lock:
                self._ativos -= 1

    def concluir(self, competencia, contagens):
        self.eventos.append("concluir")
        self.contagens_gravadas = dict(contagens)
        self.atual = EstadoCarga(competencia, self.atual.assinatura, "concluida")

    def adotar(self, competencia, assinatura, contagens):
        self.eventos.append("adotar")
        self.contagens_gravadas = dict(contagens)
        self.atual = EstadoCarga(competencia, assinatura, "concluida")

    def tem_contagens(self, competencia): return self.contagens_gravadas is not None

    def gravar_contagens(self, competencia, contagens):
        self.eventos.append("gravar_contagens")
        self.contagens_gravadas = dict(contagens)

    def cargas(self):
        return [e[1] for e in self.eventos if isinstance(e, tuple) and e[0] == "carga"]

    def indice(self, evento):
        return self.eventos.index(evento)


class CarregarTest(unittest.TestCase):
    def setUp(self):
        self._tmp = tempfile.TemporaryDirectory()
        self.addCleanup(self._tmp.cleanup)
        self.out = make_output(Path(self._tmp.name))

    def run_carga(self, banco, etags=ETAGS, force=False, jobs=1):
        return carregar(banco, self.out, COMPETENCIA, etags, force=force, jobs=jobs)

    def test_first_load_truncates_drops_constraints_loads_then_restores(self):
        banco = FakeBanco()
        self.assertEqual(self.run_carga(banco), "carregada")
        self.assertEqual(banco.eventos[:3], ["verificar", "controle", "truncate"])
        self.assertEqual(len(banco.cargas()), sum(len(f) for f in ARQUIVOS.values()))

        # as chaves saem ANTES de qualquer carga e voltam DEPOIS de todas, antes de ANALYZE/conclusão
        desmontar = ("desmontar", ("empresas", "estabelecimentos", "socios", "simples"))
        primeira = min(banco.indice(("carga", n)) for n in banco.cargas())
        ultima = max(banco.indice(("carga", n)) for n in banco.cargas())
        self.assertLess(banco.indice(desmontar), primeira)
        restauros = [i for i, e in enumerate(banco.eventos) if isinstance(e, tuple) and e[0] == "restaurar"]
        self.assertEqual(len(restauros), 5)
        self.assertGreater(min(restauros), ultima)
        self.assertEqual(banco.eventos[-2:], [("analisar", LOAD_ORDER), "concluir"])
        self.assertLess(max(restauros), banco.indice("indices"))
        self.assertLess(banco.indice("indices"), banco.indice(("analisar", LOAD_ORDER)))
        self.assertEqual(banco.objetos, [])
        self.assertEqual(banco.atual.status, "concluida")

    def test_orphans_are_removed_after_the_load_and_before_the_keys_come_back(self):
        banco = FakeBanco(orfaos={"simples": 1})
        self.assertEqual(self.run_carga(banco), "carregada")  # a conferência de contagens passa: o órfão veio nos CSVs
        ultima = max(banco.indice(("carga", n)) for n in banco.cargas())
        primeira_chave = min(i for i, e in enumerate(banco.eventos) if isinstance(e, tuple) and e[0] == "restaurar")
        self.assertGreater(banco.indice(("orfaos", "simples")), ultima)
        self.assertLess(banco.indice(("orfaos", "simples")), primeira_chave)
        self.assertEqual(banco.descartes, {"simples": 1})
        self.assertEqual(banco.atual.status, "concluida")

    def test_resume_after_orphans_were_removed_still_matches_the_report(self):
        # queda depois da limpeza e antes de recriar as chaves: o banco tem 1 linha a menos que o relatório
        contagens = {**ESPERADO, "simples": ESPERADO["simples"] - 1}
        banco = FakeBanco(atual=EstadoCarga(COMPETENCIA, ASSINATURA, "carregando"), contagens=contagens,
                          objetos_pendentes=[("simples", "simples_pkey")], descartes={"simples": 1})
        banco.carregados = set(LINHAS_POR_CSV)
        self.assertEqual(self.run_carga(banco), "carregada")
        self.assertEqual(banco.cargas(), [])

    def test_missing_rows_that_were_not_discarded_are_still_an_error(self):
        contagens = {**ESPERADO, "simples": ESPERADO["simples"] - 1}  # falta uma e ninguém a descartou
        banco = FakeBanco(atual=EstadoCarga(COMPETENCIA, ASSINATURA, "carregando"), contagens=contagens,
                          objetos_pendentes=[("simples", "simples_pkey")])
        banco.carregados = set(LINHAS_POR_CSV)
        with self.assertRaisesRegex(LoadError, "simples"):
            self.run_carga(banco)
        self.assertNotEqual(banco.atual.status, "concluida")

    def test_no_orphan_cleanup_when_there_are_no_keys_to_restore(self):
        banco = FakeBanco(atual=EstadoCarga(COMPETENCIA, ASSINATURA, "carregando"), contagens=ESPERADO)
        banco.carregados = set(LINHAS_POR_CSV)
        self.run_carga(banco)
        self.assertNotIn(("orfaos", "simples"), banco.eventos)

    def test_lookup_tables_never_lose_their_keys(self):
        banco = FakeBanco()
        self.run_carga(banco)
        desmontados = [e[1] for e in banco.eventos if isinstance(e, tuple) and e[0] == "desmontar"]
        self.assertEqual(len(desmontados), 1)
        self.assertTrue(set(desmontados[0]) <= set(cb.BIG_TABLES))

    def test_only_big_tables_with_pending_files_are_dismantled(self):
        # empresas já está inteira no banco (carga manual); só o resto precisa perder as chaves
        banco = FakeBanco(atual=EstadoCarga(COMPETENCIA, ASSINATURA, "carregando"))
        for tabela in ("cnaes", "motivos", "municipios", "naturezas", "paises", "qualificacoes", "empresas"):
            for stem, n in ARQUIVOS[tabela].items():
                banco.carregados.add(f"{stem}.csv"); banco.tabelas[tabela] += n
        self.run_carga(banco)
        self.assertIn(("desmontar", ("estabelecimentos", "socios", "simples")), banco.eventos)
        self.assertNotIn("empresas", [e[1] for e in banco.eventos if isinstance(e, tuple) and e[0] == "desmontar"][0])

    def test_files_are_loaded_concurrently_up_to_the_job_limit(self):
        banco = FakeBanco(pausa=0.05)
        self.run_carga(banco, jobs=3)
        self.assertEqual(len(banco.cargas()), sum(len(f) for f in ARQUIVOS.values()))
        self.assertGreaterEqual(banco.max_ativos, 2)
        self.assertLessEqual(banco.max_ativos, 3)
        self.assertEqual(banco.tabelas, ESPERADO)

    def test_biggest_files_are_started_first(self):
        for nome in ("Estabelecimentos0", "Socios0"):
            (self.out / nome.rstrip("0").lower() / f"{nome}.csv").write_text("x" * 1000, encoding="utf-8")
        banco = FakeBanco()
        self.run_carga(banco)
        self.assertEqual(set(banco.cargas()[:2]), {"Estabelecimentos0.csv", "Socios0.csv"})

    def test_restore_runs_even_when_every_file_was_already_loaded(self):
        # queda durante a recriação das chaves: tudo carregado, objetos ainda pendentes
        banco = FakeBanco(atual=EstadoCarga(COMPETENCIA, ASSINATURA, "carregando"), contagens=ESPERADO,
                          objetos_pendentes=[("empresas", "empresas_pkey")])
        banco.carregados = set(LINHAS_POR_CSV)
        self.assertEqual(self.run_carga(banco), "carregada")
        self.assertEqual(banco.cargas(), [])
        self.assertIn(("restaurar", "empresas_pkey"), banco.eventos)
        self.assertFalse(any(isinstance(e, tuple) and e[0] == "desmontar" for e in banco.eventos))
        self.assertEqual(banco.atual.status, "concluida")

    def test_partial_manual_load_is_resumed_without_truncate(self):
        # o que o carregar_banco.ps1 deixa: arquivos registrados, sem carga_status
        banco = FakeBanco(atual=None)
        for tabela in ("cnaes", "motivos", "municipios", "naturezas", "paises", "qualificacoes", "empresas"):
            for stem, n in ARQUIVOS[tabela].items():
                banco.carregados.add(f"{stem}.csv"); banco.tabelas[tabela] += n
        banco.carregados.add("Estabelecimentos0.csv"); banco.tabelas["estabelecimentos"] += 7
        self.assertEqual(self.run_carga(banco), "carregada")
        self.assertNotIn("truncate", banco.eventos)
        self.assertIn("registrar_inicio", banco.eventos)
        self.assertEqual(banco.cargas(), ["Socios0.csv", "Simples.csv"])

    def test_already_loaded_does_nothing(self):
        banco = FakeBanco(atual=EstadoCarga(COMPETENCIA, ASSINATURA, "concluida"), contagens=ESPERADO)
        self.assertEqual(self.run_carga(banco), "ja_carregada")
        self.assertNotIn("truncate", banco.eventos)
        self.assertEqual(banco.cargas(), [])

    def apagar_csvs(self):
        for csv in self.out.rglob("*.csv"):
            csv.unlink()

    def test_already_loaded_does_not_need_the_csvs_anymore(self):
        self.apagar_csvs()  # espaço liberado depois da carga; só o relatório e o estado ficam
        banco = FakeBanco(atual=EstadoCarga(COMPETENCIA, ASSINATURA, "concluida"), contagens=ESPERADO)
        self.assertEqual(self.run_carga(banco), "ja_carregada")
        self.assertNotIn("truncate", banco.eventos)

    def test_adoption_does_not_need_the_csvs_either(self):
        self.apagar_csvs()
        banco = FakeBanco(atual=None, contagens=ESPERADO)
        self.assertEqual(self.run_carga(banco), "adotada")

    def test_csvs_are_still_required_when_there_is_something_to_load(self):
        self.apagar_csvs()
        casos = {
            "carga interrompida": FakeBanco(atual=EstadoCarga(COMPETENCIA, ASSINATURA, "carregando")),
            "competência nova": FakeBanco(atual=EstadoCarga("2026-10", "outra", "concluida")),
            "forçado": FakeBanco(atual=EstadoCarga(COMPETENCIA, ASSINATURA, "concluida"), contagens=ESPERADO),
        }
        for nome, banco in casos.items():
            with self.subTest(nome), self.assertRaisesRegex(LoadError, "CSVs ausentes"):
                self.run_carga(banco, force=nome == "forçado")
            self.assertNotIn("truncate", banco.eventos)

    def test_interrupted_load_resumes_without_truncate(self):
        banco = FakeBanco(atual=EstadoCarga(COMPETENCIA, ASSINATURA, "carregando"))
        # o que já tinha sido carregado antes da interrupção
        for tabela in ("cnaes", "motivos", "municipios", "naturezas", "paises", "qualificacoes"):
            for stem, n in ARQUIVOS[tabela].items():
                banco.carregados.add(f"{stem}.csv"); banco.tabelas[tabela] += n
        banco.carregados.add("Empresas0.csv"); banco.tabelas["empresas"] += 5
        self.assertEqual(self.run_carga(banco), "carregada")
        self.assertNotIn("truncate", banco.eventos)
        self.assertEqual(banco.cargas(), ["Empresas1.csv", "Estabelecimentos0.csv", "Socios0.csv", "Simples.csv"])

    def test_new_competencia_or_republished_file_reloads_everything(self):
        concluida = EstadoCarga("2026-10", "outra", "concluida")
        banco = FakeBanco(atual=concluida, contagens={t: 99 for t in LOAD_ORDER})
        self.assertEqual(self.run_carga(banco), "carregada")
        self.assertEqual(banco.eventos[2], "truncate")
        self.assertEqual(banco.tabelas, ESPERADO)

        # mesma competência, mas a Receita republicou um arquivo (outro ETag)
        banco = FakeBanco(atual=EstadoCarga(COMPETENCIA, ASSINATURA, "concluida"), contagens=ESPERADO)
        self.run_carga(banco, etags={**ETAGS, "Empresas1.zip": "republicado"})
        self.assertIn("truncate", banco.eventos)

    def test_force_reloads_even_if_up_to_date(self):
        banco = FakeBanco(atual=EstadoCarga(COMPETENCIA, ASSINATURA, "concluida"), contagens=ESPERADO)
        self.assertEqual(self.run_carga(banco, force=True), "carregada")
        self.assertIn("truncate", banco.eventos)

    def test_manual_load_with_matching_counts_is_adopted_not_reloaded(self):
        banco = FakeBanco(atual=None, contagens=ESPERADO)
        self.assertEqual(self.run_carga(banco), "adotada")
        self.assertNotIn("truncate", banco.eventos)
        self.assertEqual(banco.cargas(), [])
        self.assertEqual(banco.atual, EstadoCarga(COMPETENCIA, ASSINATURA, "concluida"))

    def test_no_control_and_different_counts_truncates(self):
        banco = FakeBanco(atual=None, contagens={**ESPERADO, "empresas": 1})
        self.assertEqual(self.run_carga(banco), "carregada")
        self.assertIn("truncate", banco.eventos)

    def test_nothing_is_erased_if_preflight_fails(self):
        casos = {
            "tabela ausente no banco": FakeBanco(ausentes=["socios"]),
        }
        for nome, banco in casos.items():
            with self.subTest(nome), self.assertRaises(LoadError):
                self.run_carga(banco)
            self.assertNotIn("truncate", banco.eventos)

        with tempfile.TemporaryDirectory() as tmp:  # CSV do relatório ausente em disco
            out = make_output(Path(tmp), skip_csv="Empresas1.csv")
            banco = FakeBanco()
            with self.assertRaisesRegex(LoadError, "Empresas1.csv"):
                carregar(banco, out, COMPETENCIA, ETAGS)
            self.assertNotIn("truncate", banco.eventos)

        with tempfile.TemporaryDirectory() as tmp:  # tratamento com erros
            out = make_output(Path(tmp), erros={"Empresas3.zip": "boom"})
            banco = FakeBanco()
            with self.assertRaisesRegex(LoadError, "erros"):
                carregar(banco, out, COMPETENCIA, ETAGS)
            self.assertEqual(banco.eventos, [])

    def test_failure_in_a_file_stops_and_stays_resumable(self):
        banco = FakeBanco(falha_em="Empresas1.csv")
        with self.assertRaises(LoadError):
            self.run_carga(banco)
        self.assertEqual(banco.atual.status, "carregando")  # não foi marcado como concluído
        self.assertIn("Empresas0.csv", banco.carregados)
        self.assertNotIn("Estabelecimentos0.csv", banco.carregados)

        banco.falha_em = None  # próxima execução: retoma sem esvaziar
        eventos_antes = len(banco.eventos)
        self.run_carga(banco)
        self.assertNotIn("truncate", banco.eventos[eventos_antes:])
        self.assertEqual(banco.atual.status, "concluida")

    def test_count_mismatch_after_load_is_an_error(self):
        banco = FakeBanco()
        original = banco.carregar_arquivo

        def carrega_a_menos(tabela, colunas, csv, competencia):
            original(tabela, colunas, csv, competencia)
            if csv.name == "Socios0.csv":
                banco.tabelas["socios"] -= 1

        banco.carregar_arquivo = carrega_a_menos
        with self.assertRaisesRegex(LoadError, "socios"):
            self.run_carga(banco)
        self.assertNotEqual(banco.atual.status, "concluida")


    def test_indexes_are_applied_when_there_is_nothing_to_load(self):
        # banco novo carregado à mão ou já concluído, mas sem os índices de busca
        banco = FakeBanco(atual=EstadoCarga(COMPETENCIA, ASSINATURA, "concluida"), contagens=ESPERADO,
                          indices_criados=True)
        self.assertEqual(self.run_carga(banco), "ja_carregada")
        self.assertIn("indices", banco.eventos)
        self.assertEqual(banco.eventos[-1], ("analisar", ("estabelecimentos",)))  # só o que os índices novos precisam
        self.assertNotIn("truncate", banco.eventos)

    def test_nothing_to_load_and_indexes_already_there_does_not_analyze(self):
        banco = FakeBanco(atual=EstadoCarga(COMPETENCIA, ASSINATURA, "concluida"), contagens=ESPERADO)
        self.run_carga(banco)
        self.assertIn("indices", banco.eventos)
        self.assertFalse(any(isinstance(e, tuple) and e[0] == "analisar" for e in banco.eventos))  # ANALYZE é caro

    def test_adopted_load_also_gets_the_indexes(self):
        banco = FakeBanco(atual=None, contagens=ESPERADO, indices_criados=True)
        self.assertEqual(self.run_carga(banco), "adotada")
        self.assertIn("indices", banco.eventos)
        self.assertEqual(banco.eventos[-1], ("analisar", ("estabelecimentos",)))

    def test_index_failure_keeps_the_load_resumable(self):
        banco = FakeBanco(indices_falham=True)
        with self.assertRaisesRegex(LoadError, "os dados foram carregados.*pg_trgm"):
            self.run_carga(banco)
        self.assertEqual(banco.tabelas, ESPERADO)  # nada foi desfeito
        self.assertNotEqual(banco.atual.status, "concluida")

        banco.indices_falham = False  # corrigido: a execução seguinte só aplica os índices, sem recarregar
        antes = len(banco.eventos)
        self.assertEqual(self.run_carga(banco), "carregada")
        self.assertNotIn("truncate", banco.eventos[antes:])
        self.assertFalse(any(isinstance(e, tuple) and e[0] == "carga" for e in banco.eventos[antes:]))
        self.assertEqual(banco.atual.status, "concluida")

    def test_missing_index_script_is_caught_before_anything_is_erased(self):
        banco = FakeBanco()
        with mock.patch.object(cb, "INDICES_SQL", Path(self._tmp.name) / "nao_existe.sql"):
            with self.assertRaisesRegex(LoadError, "script de índices ausente"):
                self.run_carga(banco)
        self.assertNotIn("truncate", banco.eventos)


    # ---- contagens por tabela, gravadas para a API informar a situação da base (RF09)

    def test_completed_load_records_report_counts(self):
        banco = FakeBanco()
        self.run_carga(banco)
        self.assertEqual(banco.contagens_gravadas, ESPERADO)

    def test_recorded_counts_discount_the_discarded_orphans(self):
        banco = FakeBanco(orfaos={"simples": 1})
        self.run_carga(banco)
        self.assertEqual(banco.contagens_gravadas, {**ESPERADO, "simples": ESPERADO["simples"] - 1})

    def test_adopted_load_records_the_counts(self):
        banco = FakeBanco(atual=None, contagens=ESPERADO)
        self.run_carga(banco)
        self.assertEqual(banco.contagens_gravadas, ESPERADO)

    def test_nothing_to_load_fills_in_missing_counts(self):
        banco = FakeBanco(atual=EstadoCarga(COMPETENCIA, ASSINATURA, "concluida"), contagens=ESPERADO,
                          descartes={"simples": 1})
        self.assertEqual(self.run_carga(banco), "ja_carregada")
        self.assertEqual(banco.contagens_gravadas, {**ESPERADO, "simples": ESPERADO["simples"] - 1})

    def test_nothing_to_load_does_not_rewrite_existing_counts(self):
        banco = FakeBanco(atual=EstadoCarga(COMPETENCIA, ASSINATURA, "concluida"), contagens=ESPERADO,
                          contagens_gravadas=ESPERADO)
        self.run_carga(banco)
        self.assertNotIn("gravar_contagens", banco.eventos)

    def test_count_mismatch_does_not_record_counts(self):
        banco = FakeBanco()
        original = banco.carregar_arquivo

        def carrega_a_menos(tabela, colunas, csv, competencia):
            original(tabela, colunas, csv, competencia)
            if csv.name == "Socios0.csv":
                banco.tabelas["socios"] -= 1

        banco.carregar_arquivo = carrega_a_menos
        with self.assertRaises(LoadError):
            self.run_carga(banco)
        self.assertIsNone(banco.contagens_gravadas)

    def test_restarting_a_load_clears_the_recorded_counts(self):
        banco = FakeBanco(atual=EstadoCarga("2026-10", "outra", "concluida"), contagens={t: 99 for t in LOAD_ORDER},
                          contagens_gravadas={t: 99 for t in LOAD_ORDER})
        self.run_carga(banco)
        self.assertEqual(banco.contagens_gravadas, ESPERADO)  # as de 2026-10 não sobraram, só as da carga nova


class PlanTest(unittest.TestCase):
    def test_load_order_covers_all_layouts(self):
        self.assertEqual(set(LOAD_ORDER), set(LAYOUTS))

    def test_signature_changes_when_any_etag_changes(self):
        self.assertEqual(cb.assinatura_de(ETAGS), cb.assinatura_de(dict(reversed(ETAGS.items()))))
        self.assertNotEqual(cb.assinatura_de(ETAGS), cb.assinatura_de({**ETAGS, "Empresas0.zip": "z"}))


class BancoSqlTest(unittest.TestCase):
    """Confere o SQL e a chamada ao psql, sem executá-lo."""

    def setUp(self):
        patcher = mock.patch.object(cb, "find_psql", return_value="psql")
        patcher.start()
        self.addCleanup(patcher.stop)
        self.banco = Banco(DbConfig(host="h", port=5433, user="u", database="d"))

    def capture(self, metodo, *args, **kwargs):
        with mock.patch.object(self.banco, "_run", return_value="") as run:
            getattr(self.banco, metodo)(*args, **kwargs)
        return run.call_args

    def test_start_truncates_every_table_in_one_transaction(self):
        sql = self.capture("iniciar_carga", COMPETENCIA, ASSINATURA).args[0]
        self.assertTrue(sql.startswith("BEGIN;") and sql.rstrip().endswith("COMMIT;"))
        self.assertIn(f"TRUNCATE {', '.join(LOAD_ORDER)} RESTART IDENTITY;", sql)  # todas juntas (chaves estrangeiras)
        self.assertIn(f"'{COMPETENCIA}', '{ASSINATURA}', 'carregando'", sql)

    def test_file_load_is_copy_plus_registration_in_one_transaction(self):
        csv = Path("saida") / "empresas" / "Empresas0.csv"
        call = self.capture("carregar_arquivo", "empresas", LAYOUTS["empresas"].columns, csv, COMPETENCIA)
        sql = call.args[0]
        self.assertTrue(sql.startswith("BEGIN;") and sql.rstrip().endswith("COMMIT;"))
        self.assertIn("\\copy empresas (cnpj_basico, razao_social, natureza_juridica,", sql)
        self.assertIn("FROM 'Empresas0.csv' WITH (FORMAT csv, HEADER true, DELIMITER ';', NULL 'NULL', ENCODING 'UTF8')", sql)
        self.assertIn("INSERT INTO carga_arquivos", sql)
        self.assertEqual(call.kwargs["cwd"], csv.parent)  # nome relativo: evita acentos no caminho
        self.assertEqual(call.kwargs["settings"], {"synchronous_commit": "off"})

    def test_dismantle_saves_definitions_before_dropping_in_one_transaction(self):
        sql = self.capture("desmontar", ("estabelecimentos", "socios")).args[0]
        self.assertTrue(sql.startswith("BEGIN;") and sql.rstrip().endswith("COMMIT;"))
        self.assertIn("'public.estabelecimentos'::regclass, 'public.socios'::regclass", sql)
        # chaves estrangeiras de outras tabelas que apontam para estas também saem (dependem da primária)
        self.assertIn("c.confrelid = ANY", sql)
        self.assertIn("pg_get_constraintdef(c.oid)", sql)
        self.assertIn("pg_get_indexdef", sql.replace("i.indexdef", "pg_get_indexdef"))  # índices fora de constraints
        self.assertLess(sql.index("INSERT INTO carga_objetos"), sql.index("DROP CONSTRAINT"))
        # estrangeiras antes das primárias, e primárias antes dos índices
        self.assertIn("CASE tipo WHEN 'fk' THEN 0 WHEN 'pk' THEN 1 ELSE 2 END", sql)

    def test_restore_order_is_primary_keys_then_indexes_then_foreign_keys(self):
        with mock.patch.object(self.banco, "_run", return_value="empresas|empresas_pkey\nsocios|fk_x") as run:
            self.assertEqual(self.banco.objetos_pendentes(), [("empresas", "empresas_pkey"), ("socios", "fk_x")])
        self.assertIn("CASE tipo WHEN 'pk' THEN 0 WHEN 'index' THEN 1 ELSE 2 END", run.call_args.args[0])

    def test_restore_runs_with_big_maintenance_memory_and_escapes_names(self):
        call = self.capture("restaurar", "empresas", "x'; DROP TABLE empresas; --")
        self.assertIn("x''; DROP TABLE empresas; --", call.args[0])  # aspas escapadas: vira texto, não comando
        self.assertEqual(call.kwargs["settings"]["maintenance_work_mem"], "1GB")

    def test_conclusion_marks_status_and_records_counts_in_one_transaction(self):
        contagens = {t: i + 1 for i, t in enumerate(LOAD_ORDER)}
        sql = self.capture("concluir", COMPETENCIA, contagens).args[0]
        self.assertTrue(sql.startswith("BEGIN;") and sql.rstrip().endswith("COMMIT;"))
        self.assertIn(f"UPDATE carga_status SET status = 'concluida', concluido_em = now() WHERE competencia = '{COMPETENCIA}'", sql)
        self.assertIn(f"DELETE FROM carga_contagens WHERE competencia = '{COMPETENCIA}'", sql)
        for tabela, qtd in contagens.items():
            self.assertIn(f"('{COMPETENCIA}', '{tabela}', {qtd})", sql)

    def test_adoption_registers_status_and_counts_in_one_transaction(self):
        sql = self.capture("adotar", COMPETENCIA, ASSINATURA, dict(ESPERADO)).args[0]
        self.assertTrue(sql.startswith("BEGIN;") and sql.rstrip().endswith("COMMIT;"))
        self.assertIn("'concluida', now()", sql)
        self.assertIn("DELETE FROM carga_contagens;", sql)
        self.assertIn(f"('{COMPETENCIA}', 'simples', {ESPERADO['simples']})", sql)

    def test_start_and_resume_clear_the_recorded_counts(self):
        self.assertIn("DELETE FROM carga_contagens;", self.capture("iniciar_carga", COMPETENCIA, ASSINATURA).args[0])
        self.assertIn("DELETE FROM carga_contagens;", self.capture("registrar_inicio", COMPETENCIA, ASSINATURA).args[0])

    def test_control_tables_include_the_counts(self):
        self.assertIn("CREATE TABLE IF NOT EXISTS carga_contagens", cb.CONTROL_DDL)

    def test_filling_in_missing_counts_is_one_transaction(self):
        sql = self.capture("gravar_contagens", COMPETENCIA, dict(ESPERADO)).args[0]
        self.assertTrue(sql.startswith("BEGIN;") and sql.rstrip().endswith("COMMIT;"))
        self.assertNotIn("carga_status", sql)

    def test_has_counts_reads_the_competencia(self):
        with mock.patch.object(self.banco, "_run", return_value="0"):
            self.assertFalse(self.banco.tem_contagens(COMPETENCIA))
        with mock.patch.object(self.banco, "_run", return_value="10") as run:
            self.assertTrue(self.banco.tem_contagens(COMPETENCIA))
        self.assertIn(f"competencia = '{COMPETENCIA}'", run.call_args.args[0])

    def test_start_also_clears_the_discard_counts(self):
        sql = self.capture("iniciar_carga", COMPETENCIA, ASSINATURA).args[0]
        self.assertIn("DELETE FROM carga_descartes;", sql)

    def test_orphan_removal_deletes_and_counts_in_one_statement(self):
        with mock.patch.object(self.banco, "_run", return_value="2|24417449,11111111") as run:
            self.assertEqual(self.banco.remover_orfaos(COMPETENCIA, "simples"), (2, "24417449,11111111"))
        sql = run.call_args.args[0]
        self.assertIn("DELETE FROM simples f WHERE NOT EXISTS", sql)
        self.assertIn("e.cnpj_basico = f.cnpj_basico", sql)
        self.assertIn("INSERT INTO carga_descartes", sql)  # na mesma instrução: a contagem não se perde numa queda
        self.assertIn(f"'{COMPETENCIA}', 'simples'", sql)
        self.assertEqual(run.call_args.kwargs["settings"], {"work_mem": "1GB"})

        with mock.patch.object(self.banco, "_run", return_value="0|"):
            self.assertEqual(self.banco.remover_orfaos(COMPETENCIA, "simples"), (0, ""))

    def test_orphan_removal_refuses_tables_outside_the_list(self):
        with self.assertRaises(LoadError):
            self.banco.remover_orfaos(COMPETENCIA, "empresas; DROP TABLE empresas")

    def test_discard_counts_parsing(self):
        with mock.patch.object(self.banco, "_run", return_value="simples|2"):
            self.assertEqual(self.banco.descartados(COMPETENCIA), {"simples": 2})
        with mock.patch.object(self.banco, "_run", return_value=""):
            self.assertEqual(self.banco.descartados(COMPETENCIA), {})

    def test_resume_without_truncating_only_registers_the_start(self):
        sql = self.capture("registrar_inicio", COMPETENCIA, ASSINATURA).args[0]
        self.assertNotIn("TRUNCATE", sql)
        self.assertIn("'carregando'", sql)

    def test_hostile_file_name_is_refused(self):
        with self.assertRaises(LoadError):
            self.banco.carregar_arquivo("empresas", ("a",), Path("x") / "e'; DROP TABLE empresas; --.csv", COMPETENCIA)

    def test_parsing_of_psql_output(self):
        with mock.patch.object(self.banco, "_run", return_value="empresas|5\nsocios|2"):
            self.assertEqual(self.banco.contagens(("empresas", "socios")), {"empresas": 5, "socios": 2})
        with mock.patch.object(self.banco, "_run", return_value=f"{COMPETENCIA}|{ASSINATURA}|concluida"):
            self.assertEqual(self.banco.status_atual(), EstadoCarga(COMPETENCIA, ASSINATURA, "concluida"))
        with mock.patch.object(self.banco, "_run", return_value=""):
            self.assertIsNone(self.banco.status_atual())
            self.assertEqual(self.banco.tabelas_ausentes(LOAD_ORDER), [])

    def test_psql_never_prompts_for_password_and_reports_errors(self):
        proc = mock.Mock(returncode=0, stdout=b"1\n", stderr=b"")
        with mock.patch.object(cb.subprocess, "run", return_value=proc) as run:
            self.assertEqual(self.banco._run("SELECT 1"), "1")
        cmd, kwargs = run.call_args.args[0], run.call_args.kwargs
        self.assertIn("-w", cmd)  # nunca pede senha (tarefa agendada não tem console)
        self.assertIn("ON_ERROR_STOP=1", cmd)
        self.assertEqual(cmd[cmd.index("-h") + 1], "h")
        self.assertEqual(cmd[cmd.index("-p") + 1], "5433")
        self.assertEqual(kwargs["env"]["PGCLIENTENCODING"], "UTF8")
        self.assertNotIn("PGPASSWORD", " ".join(cmd))
        self.assertEqual(kwargs["input"], b"SELECT 1")  # bytes: o modo texto do Windows trocaria \n por \r\n

        proc = mock.Mock(returncode=2, stdout=b"", stderr="FATAL: autenticação falhou".encode("utf-8"))
        with mock.patch.object(cb.subprocess, "run", return_value=proc):
            with self.assertRaisesRegex(LoadError, "autenticação falhou"):
                self.banco._run("SELECT 1")

    def test_session_settings_go_through_pgoptions_and_keep_existing_ones(self):
        proc = mock.Mock(returncode=0, stdout=b"", stderr=b"")
        with mock.patch.object(cb.subprocess, "run", return_value=proc) as run, \
                mock.patch.dict(cb.os.environ, {"PGOPTIONS": "-c lock_timeout=5s"}):
            self.banco._run("SELECT 1", settings={"synchronous_commit": "off", "maintenance_work_mem": "1GB"})
        self.assertEqual(run.call_args.kwargs["env"]["PGOPTIONS"],
                         "-c lock_timeout=5s -c synchronous_commit=off -c maintenance_work_mem=1GB")

        with mock.patch.object(cb.subprocess, "run", return_value=proc) as run, \
                mock.patch.dict(cb.os.environ, {}, clear=False):
            cb.os.environ.pop("PGOPTIONS", None)
            self.banco._run("SELECT 1")
        self.assertNotIn("PGOPTIONS", run.call_args.kwargs["env"])  # sem settings, nada é alterado


    def test_apply_indexes_runs_the_script_with_big_maintenance_memory_and_reports_creation(self):
        with tempfile.TemporaryDirectory() as tmp:
            script = Path(tmp) / "indices.sql"
            script.write_text("CREATE INDEX IF NOT EXISTS idx_x ON t (c);\n", encoding="utf-8")
            with mock.patch.object(self.banco, "_run", side_effect=["10", "", "12"]) as run:
                self.assertTrue(self.banco.aplicar_indices(script))  # 10 -> 12 objetos: criou
            self.assertEqual(run.call_args_list[1].args[0], "CREATE INDEX IF NOT EXISTS idx_x ON t (c);\n")
            self.assertEqual(run.call_args_list[1].kwargs["settings"]["maintenance_work_mem"], "1GB")
            with mock.patch.object(self.banco, "_run", side_effect=["12", "", "12"]):
                self.assertFalse(self.banco.aplicar_indices(script))  # já existiam: nada mudou

    def test_the_real_index_script_is_idempotent_and_leaves_analyze_to_the_loader(self):
        sql = cb.INDICES_SQL.read_text(encoding="utf-8")
        for c in (c.strip() for c in sql.split(";") if c.strip()):
            comando = " ".join(l for l in c.splitlines() if not l.strip().startswith("--"))
            if comando.startswith(("CREATE INDEX", "CREATE EXTENSION", "CREATE STATISTICS")):
                self.assertIn("IF NOT EXISTS", comando, comando)
            self.assertFalse(comando.startswith("ANALYZE"), "o carregador já executa o ANALYZE")
        self.assertIn("idx_estab_cnae_uf_sit", sql)


if __name__ == "__main__":
    unittest.main()
