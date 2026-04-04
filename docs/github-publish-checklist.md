# Checklist de Publicacao no GitHub

## Ja confirmado neste workspace

- codigo-fonte organizado em Android, desktop, protocolo e runtime grafico compartilhado
- `.gitignore`, `.gitattributes` e `.editorconfig` na raiz
- chaves, senhas e keystore fora do historico principal do Git
- creditos, changelog, politica de versionamento e guia de contribuicao presentes
- licenca, NOTICE e orientacao de marca presentes
- guia de calibracao e roteiro da comunidade revisados
- pacote desktop com firmwares e guias incluidos
- artefatos grandes mantidos fora do historico principal do Git

## Antes de publicar uma nova release

- atualizar `VERSION`
- executar `scripts/sync-version.ps1`
- revisar `CHANGELOG.md`
- gerar APKs Android e instalador desktop
- atualizar `releases/RELEASE_NOTES_*.md`
- conferir se o pacote desktop inclui `resources/firmware` e `resources/docs`

## Estrategia recomendada

- publicar no repositorio apenas codigo-fonte e documentacao
- publicar APKs e instalador em GitHub Releases
- manter arquivos de assinatura e credenciais apenas na maquina local
