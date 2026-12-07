# Recepti (lokalna aplikacija za kolače)

Lokalna aplikacija za spremanje recepata (fokus na balkanske kolače) i ispis u PDF/TXT za fasciklu.
Ne treba baza ni internet – svaki recept je jedna JSON datoteka u `~/Recepti/recepti/`.

## Što zna (backend)
- Recept: naziv, vrsta, opis, izvor, pleh/kalup, količina, priprema, hlađenje, težina, oznake, omiljeni, ocjena
- Sastavni dijelovi (kore, krema, fil, glazura…), svaki sa sastojcima, postupkom, pečenjem i napomenom
- Slaganje i završna obrada, savjeti, čuvanje
- Pretraga bez kvačica, po sastojcima ("orasi"), vrsti, oznaci, omiljenima; hrvatska abeceda
- Preračunavanje na drugi pleh/kalup (po površini)
- Popis za kupnju za više recepata (zbraja g/dag/kg i ml/dl/l)
- Ispis: PDF (A4, širi lijevi rub za bušilicu, svaki recept na novoj stranici), TXT, zbirka svih recepata

Primjeri ispisa: [`primjeri-ispisa/`](primjeri-ispisa/)

## Otvaranje aplikacije
```bash
./gradlew :desktop:run
```
Ili napravi Mac aplikaciju koja se otvara dvoklikom (nastaje u `desktop/build/app/Recepti.app`, može se prebaciti u Applications):
```bash
./gradlew :desktop:packageApp
```
Tema (gumb **◐ Tema** desno u alatnoj traci): *Prati sustav* (zadano, mijenja se zajedno s macOS-om), *Svijetla* ili *Tamna*. Odabir se pamti. Pregled ispisa uvijek ostaje bijel jer prikazuje papir.

Tipkovnica (popis i u aplikaciji: gumb **⌨ Prečaci** ili F1):
- Tab ide polje po polje, uključujući „+ sastojak” i „+ korak” (Enter ih aktivira)
- Enter u sastojku ili koraku doda novi redak; Enter u praznom zadnjem retku ga makne i prijeđe dalje (sastojci → postupak → pečenje)
- ⇧Enter novi red unutar koraka; ⌥↑/⌥↓ pomiče redak; ⌘⌫ briše redak
- ⌘N novi recept, ⌘⇧N novi dio, ⌘S spremi, ⌘D kopija, ⌘P ispis PDF, ⌘F traži, ⌘L popis recepata
- Vremena se mogu upisati kao raspon: `10-12` (ispis: 10–12 min); veličina pleha nije obavezna

## Naredbeni redak (bez sučelja)
```bash
./gradlew :desktop:run --args="primjeri"
./gradlew :desktop:run --args="izvoz čupavci pdf"
./gradlew :desktop:run --args="pleh čupavci 20 30"
./gradlew :desktop:run --args="zbirka pdf"
./gradlew :desktop:run --args="kupnja čupavci kremšnite"
```
Ispisi se spremaju u `~/Recepti/izvoz/`. Mapa podataka se mijenja s `RECEPTI_HOME=/neka/mapa`.

## Testovi
```bash
./gradlew :desktop:test
```
