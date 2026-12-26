# DUO Games — jurnal de modificări

## 1.0.0 (versiunea inițială)
- 70 de jocuri pentru 1–2 jucători, toate desenate pe Canvas (fără WebView, fără imagini externe).
- 4 niveluri AI: Începător, Mediu, Avansat, Expert (alpha-beta, MCTS sau Monte Carlo cu determinizare, după joc).
- Moduri: contra calculatorului, față în față (controale de sus rotite la 180°), pasând telefonul (ecran de acoperire pentru informații ascunse).
- Undo/Redo pe mai multe niveluri, salvare automată, „Continuă”, istoric, statistici, favorite, recente, căutare, categorii, „Surprinde-mă”.
- Sunete sintetizate în cod, vibrații fără permisiuni, temă deschisă/întunecată, adaptare la ecran pliabil (după mărime, nu după model).
- Interfață în română, cu diacritice. Funcționează complet offline, fără permisiuni.

## 1.0.1
- Față în față: întregul joc se rotește cu 180° spre jucătorul la rând (scris, cărți, foi de scor), butoane simetrice în ambele capete, carduri de pauză/rezultat duble. Se poate opri din Setări.

## 1.0.2
- Rotirea față în față se aplică doar jocurilor fără tablă (Yahtzee, Farkle, Porcul, Cutia închisă, Război, Pasians, Duel matematic, Sudoku, Diferențe, Simon). Jocurile cu tablă rămân fixe.

## 1.0.3
- Setare per joc „Întoarce jocul 180° spre jucătorul la rând” (Setări rapide din joc, salvată pe fiecare joc).
- Șah: corectate piesele (tipurile erau decalate: pionii apăreau ca ture etc.); în față în față piesele negre sunt întoarse spre jucătorul de sus.
- Amazoane: piesa e reprezentată ca regină.
- Iconiță nouă a aplicației (zar + piesă, verde salvie/crem) în res/mipmap-*, referită din AndroidManifest.xml. Notă: Răzvan Builder generează singur manifestul și nu folosește resurse, deci acolo iconița implicită rămâne până la suportul de resurse.

## 1.0.4
- La final, cardul de rezultat anunță câștigătorul și punctele fiecărui jucător la toate jocurile pe puncte (Yahtzee, Farkle, Pig, Reversi, Go, Oware, Kalah, Puncte și cutii, SOS, cărți, bowling, golf etc.).

## 1.0.5
- Mod nou „Doi jucători, prin Bluetooth” (jocuri pe rând, nu cele în timp real): gazda alege jocul și varianta, oaspetele intră din lista de dispozitive asociate. Se trimit doar mutările (jocurile sunt deterministe din seed).
- Permisiuni noi în manifest: BLUETOOTH, BLUETOOTH_ADMIN (până la Android 11) și BLUETOOTH_CONNECT. Răzvan Builder nu are încă permisiuni: acolo modul Bluetooth afișează o eroare, restul aplicației merge normal.
- Limite: fără undo/revanșă/salvare în partidele Bluetooth; tabla nu se întoarce pentru oaspete; telefoanele trebuie asociate în prealabil din Setări; netestat pe telefoane reale.

## 1.0.6
- Joc nou, nr. 71: **Bucla (Slitherlink)**, în „Minte și abilitate”, variante 5×5, 7×7, 10×10. Puzzle cu soluție unică, generat din seed pe telefon.
- Reguli pe doi: ambii caută aceeași buclă. Muchie corectă = +1 și mai muți; greșită = −1, apare ✕ și pierzi rândul. Câștigă cine are mai multe puncte când bucla e completă. Merge contra calculatorului (4 niveluri), față în față, pasând telefonul și prin Bluetooth.
- Limite: puzzle-ul 10×10 se generează în ~1–3 secunde la start; netestat pe telefon; calculatorul „simte” bucla cu o probabilitate care crește cu nivelul (nu deduce logic).

## 1.0.7
- Meniu: plăcuțe mult mai mici (3–4 pe rând pe telefon), fiecare cu o imagine reprezentativă a jocului (scena reală, după câteva mutări) și numele dedesubt.

## 1.0.12
- „Trasee feroviare” folosește acum grafica ta: cele 9 cărți (roșu, albastru, galben, verde, portocaliu, mov, negru, alb, locomotivă) și biletul de destinație (șablon curățat de text și de linie; orașele, punctele și linia se desenează în joc).
- Imaginile sunt în `app/src/main/res/drawable-nodpi/` (trcard0–8.png, trticket.png); sunt încărcate la cerere.
- Harta, pista de scor și piesele rămân desenate în cod, pentru că rutele, orașele și vagoanele se schimbă în timpul jocului. Dacă trimiți harta fără rute și piesele separate, le pot folosi și pe ele.

## 1.0.11
- „Trasee feroviare” refăcut vizual după modelul trimis de tine: temă bleumarin cu ornamente aurii, panouri „Harta României — tabla de joc”, „Cărți de tren”, „Bilete de destinație”.
- Harta pe pergament are pistă de scor numerotată pe margine (0–103) cu jetoane pentru fiecare jucător, legendă, titlu și etichete cu majuscule.
- 8 culori de cărți (roșu, albastru, galben, verde, portocaliu, mov, negru, alb) cu vagoane ilustrate și locomotivă curcubeu; pachet de 110 cărți.
- Bilete cu bordură crem, titlu, puncte și harta mică cu linia dintre orașe.
- Păstrate: variantele „Drumuri normale / Puține drumuri / Multe drumuri”.
- Limitări: nu a fost rulat pe telefon; partidele salvate din versiunile anterioare la acest joc pot să nu se mai reia. Fără nume sau siglă comerciale în aplicație.

## 1.0.10
- „Trasee feroviare”: grafică nouă, aerisită — hartă cu aspect de pergament, relief umbrit, râuri (Dunăre, Mureș, Olt, Siret, Prut, Jiu), Marea Neagră cu valuri, etichete discrete pentru orașe.
- Rutele sunt trenuri de vagoane cu ferestre, cu umbră; rutele duble sunt desenate paralel.
- Cărți ilustrate cu tipuri diferite de vagoane (marfar, pasageri, cisternă, vagon de serviciu) și locomotivă, cu nume; piesele din mână au contor.
- Bilete cu hartă mică și linia dintre orașe; panou nou de alegere a biletelor; antet cu informații pe jucător.
- Setare nouă la joc: „Drumuri normale” / „Puține drumuri” (44 de rute, fără rute duble) / „Multe drumuri” (98 de rute, mai multe duble).
- Limitări: nu a fost rulat pe telefon; partidele salvate din 1.0.8/1.0.9 la acest joc pot să nu se mai reia.

## 1.0.9
- „Trasee feroviare” mult mai detaliat: hartă a României cu 33 de orașe la poziții geografice, contur de țară, Dunăre, Marea Neagră și Carpați.
- 73 de rute (lungimi după distanța reală), dintre care mai multe duble: în doi jucători se poate ocupa o singură rută din pereche.
- 45 de vagoane și 82 de cărți (14 pe culoare + 12 locomotive) pentru fiecare partidă.
- Bilete: la start primești 3 și păstrezi cel puțin 2; mai târziu tragi 3 și păstrezi cel puțin 1 (panou de alegere). Orașele biletelor neîndeplinite sunt evidențiate pe hartă.
- Scor: puncte pe rută (1/2/4/7/10), bilete (+/−), 10 puncte pentru drumul cel mai lung. Calculatorul alege bilete și trasee după costul rămas.
- Limitări: nu a fost rulat pe telefon; fără tuneluri/feriboturi; compatibilitatea cu salvările vechi ale jocului „trasee” nu e garantată (jocurile salvate din 1.0.8 pot să nu se mai reia).

## 1.0.8
- Joc nou, nr. 72: **Trasee feroviare** (Strategie): joc original de tip construit rute, pe harta României (17 orașe, 33 de rute). Tragi cărți de vagoane (5 culori + locomotivă ★ joker) sau ocupi rute plătind cu cărți; bilete cu două orașe de legat (+/− puncte); ultima rundă când cuiva îi rămân ≤2 vagoane; bonus 10 pentru cel mai lung traseu. Contra calculatorului (4 niveluri), pasând telefonul și prin Bluetooth (cărțile sunt ascunse).
- Nu folosește numele, harta sau grafica jocului comercial „Ticket to Ride” (protejate), ci o hartă și reguli simplificate proprii.

## 1.0.13
- Online prin internet: ecranul „Online” (buton în meniu) arată jucătorii conectați și dacă sunt liberi sau într-un joc.
- Invitații la orice joc pentru doi (cu variantă): alegi jucătorul și jocul, el primește „Acceptă/Refuză”; ambii joacă pe telefonul lor.
- Mod nou „Online” și în fereastra de pornire a fiecărui joc.
- Permisiune nouă: INTERNET (doar pentru modul Online). Serverul (Cloudflare Worker) trebuie publicat separat; fără el modul Online nu se conectează.

## 1.0.14
- Online: mesajele de eroare spun acum motivul (fără server / jucător deconectat), ecranul arată detalii de conexiune, invitația reîncearcă automat după reconectare, schimbarea numelui se vede imediat la ceilalți.

## 1.0.15
- Online: versiunea apare în ecranul Online, iar mesajul de eroare la invitație arată răspunsul serverului (pentru diagnostic).

## 1.0.16
- Online: corectat blocajul la invitație (apelul de rețea rula pe firul principal al Android și era refuzat). Invitația se trimite acum în fundal.

## 1.0.17
- Yahtzee: zarurile păstrate rămân selectate între aruncări (până le deselectezi tu sau se termină tura).
- Yahtzee: variantă nouă „3 tabele (×1, ×2, ×3)”: trei foi pe jucător, la fiecare tură alegi caseta din oricare; 39 de runde. Joker, bonus 35 și bonus Yahtzee se aplică pe fiecare foaie.
