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

## GUI z grafiką (resource pack)
1. W `config.yml` ustaw `gui.style: resourcepack`.
2. Wrzuć `Rynek-ResourcePack.zip` na hosting (np. GitHub Releases) i wpisz link w `gui.resource-pack.url`
   oraz `send-on-join: true` (albo ustaw paczkę w `server.properties`).
3. Grafiki generuje `tools/generate_pack.py` (pip install pillow) – można je zmieniać i generować od nowa.
Oferty/Potwierdzenie zakupu zostają w zwykłym wyglądzie.
