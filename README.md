# ClovicBountyHunter

ClovicBountyHunter is a Paper 1.20+ bounty plugin with Vault economy support, tiered bounty progression, tracking compasses, wanted posters, PlaceholderAPI placeholders, WorldGuard region safety checks, and async YAML/MySQL storage.

## Build

```bash
mvn -DskipTests package
```

The compiled plugin jar is created in `target/`.

## Runtime Dependencies

- Paper 1.20+
- Vault
- A Vault-compatible economy plugin

## Optional Hooks

- PlaceholderAPI
- WorldGuard and WorldEdit
- Lands
- SuperiorSkyblock2
- FactionsUUID

## Commands

- `/bounty set <player> <amount>`
- `/bounty list`
- `/bounty poster <player>`
- `/bounty admin clear [player]`
