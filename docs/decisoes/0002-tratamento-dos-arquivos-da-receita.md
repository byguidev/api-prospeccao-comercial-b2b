# 0002. Tratamento dos arquivos da Receita

**Situação:** aceita. **Regras:** RN07.6, RN07.7. **Requisito:** RF07.

## Contexto

Os arquivos brutos têm acentos corrompidos (a letra acentuada virou `?`). Trocar o `?` por uma letra errada é pior do que deixá-lo, porque troca um dado visivelmente defeituoso por um dado errado que parece correto. O tratamento também roda por muito tempo, e uma interrupção não pode deixar um CSV incompleto passando por pronto.

## Decisão

- **Acentos:** um `?` só vira letra acentuada quando a palavra acentuada aparece ao menos 3 vezes e responde por 90% ou mais das grafias possíveis. Casos ambíguos, como `AM?LIA`, ficam como estão.
- **Gravação:** cada CSV é gravado com a extensão `.tmp` e só é renomeado ao terminar.

## Consequências

- Alguns `?` continuam no resultado, e isso é intencional.
- Uma execução interrompida deixa só arquivos `.tmp`, que a nova execução refaz. Os CSVs com o nome final estão sempre completos, e é por isso que `--skip-existing` pode pulá-los com segurança.
