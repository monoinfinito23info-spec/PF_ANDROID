# PREÇO FÁCIL (Android Modular)

Estado atual da auditoria: bloqueado para build Android até concluir a base Gradle/app.

- `core/`: constantes, validações finitas e `PricingEngine`.
- `data/`: contratos de DAO, preferências e `PrecoFacilRepository` (implementação Room/DataStore pendente).
- `export/`: construção de payload PDF a partir do repositório e helpers SAF (implementação de destino pendente).
- `feature/`: ecrãs vazios removidos temporariamente da base ativa até implementação.
- `app/`: diretórios iniciais sem configuração Gradle nem `AndroidManifest.xml`.
