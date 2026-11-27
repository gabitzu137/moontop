# MoonRP (MoonCity) - Forge 1.20.1

Mod scris de la zero. Toate sistemele sunt pe server; clientul doar afiseaza meniurile.
Instaleaza-l pe server SI la jucatori.

## Taste (client)
- **J** - meniul de vanzare
- **Y** / **N** - accepta / refuza oferta primita (poti schimba tastele in Controls -> MoonRP)

## Comenzi
Bani (economie interna):
- `/bani`, `/bani plateste <jucator> <suma>`
- admin: `/bani admin da <jucator> <suma>`, `/bani admin seteaza <jucator> <suma>`

Vanzare / anunturi:
- `/vinde` (acelasi meniu ca tasta J), `/anunt` (deschide meniul de anunturi, 50$ per anunt)
- admin: `/moonrp anunt <text>` (gratis), `/moonrp npc anunturi|vanzare` (pune un NPC in locul tau), `/moonrp npc sterge` (sterge NPC-urile aflate la max 4 blocuri)

Selectie (admin): `/selectie pos1`, `/selectie pos2`

Case:
- admin: `/casa creeaza <nume> <pret>`, `/casa sterge <nume>`
- jucatori: `/casa lista`, `/casa info`, `/casa cumpara`, `/casa vinde`, `/casa adauga <jucator>`, `/casa scoate <jucator>`
- Casele sunt protejate: altii nu pot sparge, pune blocuri sau deschide lazi (adminii pot).

Sindicate: `/sindicat creeaza|invita|accepta|paraseste|dai-afara|desfiinteaza|info|lista`

Teritorii (admin): `/teritoriu creeaza <nume>` (din selectie), `/teritoriu atribuie <teritoriu> <sindicat>`, `/teritoriu elibereaza <teritoriu>`, `/teritoriu sterge <nume>`, `/teritoriu lista`

## Compilare pe GitHub
Pune toate fisierele in repo. La fiecare commit, tab-ul **Actions** ruleaza `build`;
jar-ul gata apare la **Artifacts -> moonrp-jar**.
