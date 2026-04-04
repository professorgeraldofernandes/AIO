# Politica de Versionamento

Esta suite usa Semantic Versioning (`MAJOR.MINOR.PATCH`).

## Significado

- `MAJOR`: mudancas incompativeis de protocolo, empacotamento ou fluxo
- `MINOR`: novos recursos compativeis, novos transportes, novos templates de hardware ou melhorias grandes de UX
- `PATCH`: correcao de bug, ajuste de empacotamento, melhoria de diagnostico ou correcao de documentacao

## Versao atual

- `1.1.0`

## Regra do `versionCode` no Android

- `versionCode = MAJOR * 10000 + MINOR * 100 + PATCH`
- exemplo: `1.1.0 -> 10100`

## Fluxo recomendado de release

1. Atualizar `VERSION`.
2. Executar `scripts/sync-version.ps1`.
3. Atualizar `CHANGELOG.md`.
4. Gerar APKs Android e instalador desktop.
5. Atualizar notas de release e documentacao.
6. Publicar o codigo no GitHub.
7. Publicar binarios no GitHub Releases, fora do historico principal do Git.
