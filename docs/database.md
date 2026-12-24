# Banco SQLDelight

Cobre o antigo §9 (Dados, módulos e dependências) na parte §9.1 (Banco SQLDelight). As preferências
estão em [preferences.md](preferences.md), o backup em [backup-restore.md](backup-restore.md) e as
dependências em modules-and-dependencies.md.

## Behavior

### Banco SQLDelight

Próxima migração: `3.sqm` (schema atual v3 → v4), depois incrementais na ordem (`4.sqm`…). A
verificação de migrações do SQLDelight e testes de migração (`LibraryMigrationTest` ampliado) são
obrigatórios em toda mudança; o schema completo também precisa pós-migrar de v1/v2 para a versão
nova.

## Edge cases

- O schema completo pós-migra de v1/v2 para a versão nova, além de v3 → v4 (acima).
- Exclusão de obra apaga em cascata membros de merge, destaques e `search_metadata` (`ON DELETE
  CASCADE`, acima).
