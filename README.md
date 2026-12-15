# Rynek

Plugin rynku graczy (Paper/Spigot 1.18+, Java 17, wymaga Vault + pluginu ekonomii).

## Komendy
- `/ah`, `/rynek` – otwiera rynek (też `/ah open`)
- `/ah sell <cena>`, `/rynek sprzedaj <cena>` – wystawia przedmiot z ręki (`48k`, `1.2m`, `250000`)
- `/ah oferty` – twoje oferty
- `/ah reload` – przeładowanie (`rynek.admin`)

## Uprawnienia
- `rynek.use` (domyślnie wszyscy), `rynek.admin` (OP)
- `rynek.limit.<liczba>` – własny limit ofert

## Budowanie
`mvn package` -> `target/Rynek.jar`. Na GitHubie JAR buduje się sam (Actions -> Artifacts).
Wersję API zmienisz w `pom.xml` (`paper-api`).

## Pliki
`config.yml` (ustawienia, blacklista, słowa kluczowe kategorii), `messages.yml` (wszystkie teksty;
tagi `<sc>małe kapitaliki</sc>`, `<g:#od:#do>gradient</g>`, `&#RRGGBB`).
