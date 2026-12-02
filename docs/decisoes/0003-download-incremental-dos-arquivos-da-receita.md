# 0003. Download incremental dos arquivos da Receita

**Situação:** aceita. **Regras:** RN06.5, RN06.6. **Requisitos:** RF06, RNF05.

## Contexto

O script roda todo dia e só deve trabalhar quando há novidade. Os arquivos somam cerca de 8 GB de ZIPs, e um download pode ser interrompido ou chegar corrompido.

## Decisão

- **Detecção de mudança:** pelos ETags dos arquivos. Sem mudança, nada é refeito. Se a Receita republicar um arquivo, só ele é baixado de novo e a saída é refeita.
- **Downloads:** 4 por vez. Cada arquivo só é aceito depois de validados o tamanho e o CRC, e um download parcial é retomado em vez de recomeçado.

## Consequências

- Rodar o script de novo é seguro (RNF05).
- Um arquivo corrompido ou incompleto nunca chega ao tratamento.
