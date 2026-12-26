package ro.stanescus.duogames

/** Descrierea unui joc din catalog. Pur Kotlin (fără Android) ca să poată fi testat aici. */
class Entry(
    val id: String, val name: String, val cat: String, val rules: String,
    val turn: ((String, Long) -> TurnGame)? = null,
    val view: ((Ctx) -> GameView)? = null,
    val rt: (() -> RtGame)? = null,
    val rtView: ((RtGame, Ctx) -> RtView)? = null,
    val variants: List<String> = emptyList(),
    val icon: String = "●"
) {
    val realtime get() = rt != null
    /** Față în față: doar jocurile fără tablă (foi de scor, cărți, text) se întorc spre jucătorul la rând. */
    val rotates get() = Registry.rotateIds.contains(id)
    fun newTurn(variant: String = "", seed: Long = 1L): TurnGame = turn!!(variant, seed)
    /** Față în față (controale rotite) are sens doar fără informații ascunse. */
    val hidden: Boolean by lazy { if (rt != null) false else turn!!("", 1L).hidden }
}

object Registry {
    const val C_STRAT = "Strategie"; const val C_TABLE = "Table clasice"; const val C_CARD = "Cărți"
    const val C_DICE = "Zaruri și table"; const val C_SPORT = "Fizică și sport"; const val C_SKILL = "Minte și abilitate"; const val C_RT = "Timp real"
    val rotateIds = setOf("yahtzee", "farkle", "pig", "shutbox", "razboi", "solitaire", "matematic", "sudoku", "diferente", "simon")
    val categories = listOf(C_STRAT, C_TABLE, C_CARD, C_DICE, C_SPORT, C_SKILL, C_RT)

    private fun t(id: String, name: String, cat: String, icon: String, rules: String, mk: (String, Long) -> TurnGame, v: (Ctx) -> GameView, variants: List<String> = emptyList()) =
        Entry(id, name, cat, rules, turn = mk, view = v, variants = variants, icon = icon)
    private fun r(id: String, name: String, icon: String, rules: String, mk: () -> RtGame, v: (RtGame, Ctx) -> RtView) =
        Entry(id, name, C_RT, rules, rt = mk, rtView = v, icon = icon)

    val all: List<Entry> = listOf(
        // ---- Strategie
        t("xo", "X și 0", C_STRAT, "✕", "Pune pe rând X sau 0 pe tablă 3×3. Primul cu trei în linie câștigă.", { _, s -> TicTacToe() }, { XoView(it) }),
        t("c4", "Connect 4", C_STRAT, "◉", "Lasă discuri să cadă în coloane. Primul care aliniază patru (orizontal, vertical sau diagonal) câștigă.", { _, s -> ConnectFour() }, { C4View(it) }),
        t("gomoku", "Gomoku", C_STRAT, "⚫", "Pe o tablă 15×15 aliniază cinci pietre. Sunt permise mutări oriunde pe intersecții libere.", { _, s -> FiveGame(15, false) }, { FiveView(it) }),
        t("pente", "Pente", C_STRAT, "⚪", "Ca Gomoku, dar poți captura perechi de pietre adversare. Câștigi cu cinci în linie sau cinci capturi.", { _, s -> FiveGame(19, true) }, { FiveView(it) }),
        t("reversi", "Reversi", C_STRAT, "◐", "Plasează o piesă astfel încât să închizi piese adverse între două ale tale; ele se răstoarnă. Cine are mai multe la final câștigă.", { _, s -> Reversi() }, { ReversiView(it) }),
        t("hex", "Hex", C_STRAT, "⬡", "Leagă cele două laturi ale tale ale tablei hexagonale cu un lanț continuu de celule. Nu există remiză.", { _, s -> Hex(11) }, { HexView(it) }),
        t("go9", "Go 9×9", C_STRAT, "⚫", "Înconjoară teritoriu și capturează pietrele adversarului. Ko interzis; la final se numără teritoriul + komi.", { _, s -> Go(9) }, { GoView(it) }),
        t("go19", "Go 19×19", C_STRAT, "⚪", "Go pe tabla completă. Partidele sunt lungi; poți abandona sau spune pas.", { _, s -> Go(19) }, { GoView(it) }),
        t("nim", "Nim", C_STRAT, "❘", "Din grămezi de bețe iei oricâte dintr-o singură grămadă. Cine ia ultimul băț câștigă.", { _, s -> Nim() }, { NimView(it) }),
        t("nimrev", "Nim invers", C_STRAT, "❙", "Ca Nim, dar cine ia ultimul băț pierde.", { _, s -> Nim(misere = true) }, { NimView(it) }),
        t("chomp", "Chomp", C_STRAT, "▦", "Alege un pătrățel din ciocolată: dispar el și tot ce e în dreapta/sus. Cine ia pătrățelul otrăvit pierde.", { _, s -> Chomp() }, { ChompView(it) }),
        t("domineering", "Domineering", C_STRAT, "▭", "Un jucător pune domino vertical, celălalt orizontal. Cine nu mai poate muta pierde.", { _, s -> Domino2(8, false) }, { DominoGridView(it) }),
        t("cram", "Cram", C_STRAT, "▬", "Ambii pun domino în orice orientare pe tabla 6×6. Cine nu mai poate muta pierde.", { _, s -> Domino2(6, true) }, { DominoGridView(it) }),
        t("breakthrough", "Breakthrough", C_STRAT, "♟", "Avansează pionii și ajunge cu unul pe rândul adversarului. Pionii captură în diagonală.", { _, s -> Breakthrough() }, { BreakthroughView(it) }),
        t("morris", "Moara", C_STRAT, "◫", "Plasează apoi mută piese pentru a forma mori (trei în linie) și elimină piese adverse.", { _, s -> Morris() }, { MorrisView(it) }),
        t("mancala", "Oware", C_STRAT, "◔", "Seamănă semințe în sens antiorar și capturează gropi cu 2–3 semințe. Cine adună mai multe câștigă.", { _, s -> Oware() }, { OwareView(it) }),
        t("kalah", "Kalah", C_STRAT, "◕", "Mancala: seamănă semințele și încearcă să le aduni în magazia ta. Ajungi în magazie = mutare în plus.", { _, s -> Kalah() }, { KalahView(it) }),
        t("quarto", "Quarto", C_STRAT, "▣", "Pui piesa pe care ți-o dă adversarul. Cine formează o linie de patru cu o trăsătură comună câștigă.", { _, s -> Quarto() }, { QuartoView(it) }),
        t("trasee", "Trasee feroviare", C_STRAT, "🚆", "Inspirat de jocurile cu trenuri: trage cărți de vagoane și ocupă rute pe harta României cu cărți de culoarea lor (locomotiva ★ ține loc de orice culoare). Bilete: leagă două orașe pentru puncte, altfel le pierzi. Câștigă cine are mai multe puncte; cel mai lung traseu primește 10 bonus.", { v, s -> Trains(s, when (v) { "Puține drumuri" -> 0; "Multe drumuri" -> 2; else -> 1 }) }, { TrainsView(it) }, listOf("Drumuri normale", "Puține drumuri", "Multe drumuri")),
        t("dots", "Puncte și pătrate", C_STRAT, "▫", "Unește două puncte vecine. Cine închide un pătrat îl ia și mută din nou.", { _, s -> DotsBoxes() }, { DotsView(it) }),
        t("sos", "SOS", C_STRAT, "S", "Scrie S sau O. Cine formează cuvântul SOS primește punct și mută din nou.", { _, s -> Sos() }, { SosView(it) }),
        t("cai", "Duel de cai", C_STRAT, "♞", "Mută calul ca la șah pe pătrate libere; pătratul părăsit dispare. Cine nu mai poate muta pierde.", { _, s -> KnightDuel() }, { CaiView(it) }),
        t("isolation", "Izolare", C_STRAT, "◼", "Mută și apoi elimină un pătrat. Rămâne cine mai are unde să se miște.", { _, s -> Isolation() }, { IsolationView(it) }),
        t("amazons", "Amazoane", C_STRAT, "♛", "Mută o regină ca la șah și trage o săgeată care blochează un pătrat. Cine nu mai poate muta pierde.", { _, s -> Amazons() }, { AmazonsView(it) }),
        // ---- Table clasice
        t("chess", "Șah", C_TABLE, "♚", "Șah complet: rocadă, en passant, promovare, șah-mat, pat, repetare și regula celor 50 de mutări.", { _, s -> Chess() }, { ChessView(it) }),
        t("dame8", "Dame 8×8", C_TABLE, "⛀", "Dame clasice: capturile sunt obligatorii, piesele devin regi la capătul tablei.", { _, s -> Draughts(8, false) }, { DraughtsView(it) }),
        t("dame10", "Dame internaționale", C_TABLE, "⛂", "Dame pe 10×10: pionii pot captura și înapoi, regii zboară, se ia drumul cu cele mai multe capturi.", { _, s -> Draughts(10, true) }, { DraughtsView(it) }),
        t("halma", "Halma", C_TABLE, "◆", "Mută-ți toate piesele în colțul opus prin pași și sărituri în lanț.", { _, s -> Halma() }, { HalmaView(it) }),
        t("chinese", "Dame chinezești", C_TABLE, "✶", "Pe tabla stelată, ajunge primul cu toate piesele în triunghiul opus.", { _, s -> ChineseCheckers() }, { ChineseView(it) }),
        t("quoridor", "Quoridor", C_TABLE, "▥", "Ajunge pe latura opusă sau pune ziduri care să-l încetinească pe adversar, fără să-i blochezi complet drumul.", { _, s -> Quoridor() }, { QuoridorView(it) }),
        t("abalone", "Abalone", C_TABLE, "⬢", "Împinge pe tabla hexagonală sferele adversarului în afara tablei. Șase ieșiri câștigă.", { _, s -> Abalone() }, { AbaloneView(it) }),
        t("table", "Table", C_TABLE, "⚂", "Aruncă zarurile și mută-ți piesele spre casă. Primul care le scoate pe toate câștigă.", { _, s -> Table(seed = s) }, { TableView(it) }),
        // ---- Cărți
        t("razboi", "Război", C_CARD, "🂡", "Fiecare întoarce o carte; cea mai mare ia ambele. La egalitate începe războiul.", { _, s -> War(seed = s) }, { WarView(it) }),
        t("hilo", "Mai mare / mai mică", C_CARD, "↕", "Ghicește dacă următoarea carte e mai mare sau mai mică. Greșeala trece rândul.", { _, s -> HigherLower(seed = s) }, { HiLoView(it) }),
        t("blackjack", "Blackjack", C_CARD, "🂱", "Apropie-te de 21 fără să depășești. Câștigă cine strânge mai multe runde.", { _, s -> Blackjack(seed = s) }, { BlackjackView(it) }),
        t("septica", "Septica", C_CARD, "7", "Joc românesc: bați cartea de pe masă cu aceeași valoare sau cu 7; la final contează punctele (10 și as).", { _, s -> Septica(seed = s) }, { SepticaView(it) }),
        t("whist", "Whist", C_CARD, "♠", "Fă prize cu atu. Cine câștigă mai multe prize pe mână adună puncte.", { _, s -> Whist(seed = s) }, { WhistView(it) }),
        t("crazy8", "Crazy Eights", C_CARD, "8", "Aruncă o carte de aceeași culoare sau valoare; 8 schimbă culoarea. Primul fără cărți câștigă.", { _, s -> CrazyEights(seed = s) }, { MacaoView(it, true) }),
        t("macao", "Macao", C_CARD, "🂮", "Ca Crazy Eights, cu cărți speciale: 2 și 3 măresc pedeapsa, 4 sare, 7 repetă, as schimbă culoarea.", { _, s -> Macao(seed = s) }, { MacaoView(it) }),
        t("gofish", "Pescuit de cărți", C_CARD, "🐟", "Cere cărți de o anumită valoare. Dacă nu le are, adversarul spune „Pescuiește”. Formează cvartete.", { _, s -> GoFish(seed = s) }, { GoFishView(it) }),
        t("memorie", "Memorie", C_CARD, "🂠", "Întoarce două cărți: dacă formează o pereche le iei și continui. Cine adună mai multe perechi câștigă.", { _, s -> CardMemory(seed = s) }, { MemoryView(it) }),
        t("gin", "Gin Rummy", C_CARD, "🃏", "Formează seturi și secvențe, scapă de cărțile libere și bate (knock) când ai puține puncte.", { _, s -> GinRummy(seed = s) }, { GinView(it) }),
        t("holdem", "Poker Texas Hold'em", C_CARD, "♥", "Heads-up: două cărți ale tale și cinci comune. Pariază, plătește sau renunță.", { _, s -> Holdem(seed = s) }, { HoldemView(it) }),
        t("solitaire", "Pasians duel", C_CARD, "♣", "Același pasians Klondike pentru amândoi: cine termină primul (sau avansează mai mult) câștigă.", { _, s -> SolitaireDuel(seed = s) }, { SolitaireView(it) }),
        // ---- Zaruri
        t("yahtzee", "Yahtzee", C_DICE, "⚄", "Aruncă cinci zaruri de până la trei ori și completează combinația din foaie. Atinge zarurile pe care vrei să le păstrezi: rămân selectate între aruncări până le deselectezi tu. Varianta cu 3 tabele are trei foi (×1, ×2, ×3), iar la fiecare tură alegi caseta din oricare. Cel mai mare scor câștigă.", { v, s -> Yahtzee(seed = s, sheets = if (v.startsWith("3")) 3 else 1) }, { YahtzeeView(it) }, listOf("O foaie", "3 tabele (×1, ×2, ×3)")),
        t("farkle", "Farkle", C_DICE, "⚅", "Păstrează zaruri care punctează și riscă restul. Dacă nu punctezi, pierzi totul din tură.", { _, s -> Farkle(seed = s) }, { FarkleView(it) }),
        t("pig", "Porcul", C_DICE, "⚀", "Aruncă și adună. Un 1 pierde punctele turei. Primul la 100 câștigă.", { _, s -> Pig(seed = s) }, { PigView(it) }),
        t("shutbox", "Cutia închisă", C_DICE, "▤", "Închide numere a căror sumă e aruncarea. Scorul mic câștigă.", { _, s -> ShutBox(seed = s) }, { ShutBoxView(it) }),
        t("serpi", "Șerpi și scări", C_DICE, "🐍", "Urcă pe scări, alunecă pe șerpi. Primul la 100 câștigă.", { _, s -> SnakesLadders(seed = s) }, { SnakesView(it) }),
        t("ludo", "Nu te supăra frate", C_DICE, "◍", "Scoate piesele cu 6, ocolește tabla și captură piese adverse. Primul care le duce acasă câștigă.", { _, s -> Ludo(seed = s) }, { LudoView(it) }),
        t("domino", "Domino", C_DICE, "🁡", "Potrivește capetele pieselor. Cine rămâne primul fără piese (sau cu mai puține puncte) câștigă.", { v, s -> Domino(v == "Blocat", seed = s) }, { DominoView(it) }, listOf("Clasic", "Blocat")),
        // ---- Minte și abilitate
        t("sudoku", "Sudoku duel", C_SKILL, "9", "Completați același Sudoku pe rând; o cifră greșită costă puncte.", { _, s -> SudokuDuel(seed = s) }, { SudokuView(it) }),
        t("bucla", "Bucla (Slitherlink)", C_SKILL, "◌", "Cifra dintr-o căsuță arată câte laturi ale ei fac parte din buclă. Găsiți o singură buclă închisă. Muchie corectă: +1 și mai muți; greșită: −1 și pierzi rândul.", { v, s -> Bucla(v.substringBefore('×').toIntOrNull() ?: 7, s) }, { BuclaView(it) }, listOf("7×7", "5×5", "10×10")),
        t("puzzle", "Puzzle glisant", C_SKILL, "▢", "Rezolvă mai repede decât adversarul puzzle-ul cu piese glisante.", { _, s -> SlidingDuel(seed = s) }, { SlidingView(it) }),
        t("matematic", "Duel matematic", C_SKILL, "∑", "Răspunde mai repede și corect la calcule.", { _, s -> MathDuel(seed = s) }, { MathView(it) }),
        t("simon", "Simon", C_SKILL, "◈", "Repetă secvența de culori și sunete, tot mai lungă. Cine greșește pierde.", { _, s -> Simon(seed = s) }, { SimonView(it) }),
        t("labirint", "Labirint", C_SKILL, "⌗", "Găsește ieșirea din labirint înaintea adversarului.", { _, s -> MazeDuel(seed = s) }, { MazeView(it) }),
        t("2048", "2048 duel", C_SKILL, "▩", "Alternați mutări pe aceeași tablă 2048. Cine formează cea mai mare piesă / scor adună mai mult.", { _, s -> Game2048(seed = s) }, { G2048View(it) }),
        t("naval", "Bătălia navală", C_SKILL, "⚓", "Plasează-ți flota și scufundă-o pe a adversarului. Cu pasarea telefonului ascunde tabla.", { _, s -> Battleship(seed = s) }, { BattleshipView(it) }),
        t("tangram", "Tangram duel", C_SKILL, "◺", "Așază piesele pe contur; cine umple mai repede câștigă.", { _, s -> TangramDuel() }, { TangramView(it) }),
        t("mahjong", "Mahjong duel", C_SKILL, "🀄", "Scoate perechi de piese libere identice. Cine scoate mai multe câștigă.", { _, s -> MahjongDuel(seed = s) }, { MahjongView(it) }),
        t("diferente", "Găsește diferențele", C_SKILL, "◎", "Găsește primul diferențele dintre două imagini.", { _, s -> SpotDiff(seed = s) }, { SpotView(it) }),
        // ---- Fizică și sport
        t("biliard", "Biliard", C_SPORT, "🎱", "Țintește și lovește bila albă. Băgă-ți bilele în buzunare și apoi bila neagră.", { _, s -> Billiards(seed = s) }, { BilliardsView(it) }),
        t("golf", "Minigolf", C_SPORT, "⛳", "Trage mingea în gaură cu cât mai puține lovituri pe 6 piste.", { _, s -> MiniGolf() }, { GolfView(it) }),
        t("curling", "Curling", C_SPORT, "🥌", "Lansează pietre spre centrul țintei. Cele mai apropiate dau puncte.", { _, s -> Curling() }, { CurlingView(it) }),
        t("bowling", "Bowling", C_SPORT, "🎳", "Aruncă bila și doboară popice. 10 runde, ca la bowling real.", { _, s -> Bowling() }, { BowlingView(it) }),
        t("fotbal", "Fotbal cu degetul", C_SPORT, "⚽", "Plasează jucători și dă șuturi cu degetul. Primul la 3 goluri câștigă.", { _, s -> FingerFootball() }, { FootballView(it) }),
        // ---- Timp real
        r("airhockey", "Air Hockey", "🏒", "Lovește pucul în poarta adversarului cu paleta. Fiecare își mută paleta pe jumătatea lui.", { AirHockey() }, { g, c -> AirHockeyView(g as AirHockey, c) }),
        r("pingpong", "Ping-pong", "🏓", "Mută paleta și întoarce mingea. Primul la 11 puncte câștigă.", { PingPong() }, { g, c -> PingPongView(g as PingPong, c) }),
        r("frangie", "Tragere de frânghie", "🪢", "Apasă cât mai repede pe jumătatea ta pentru a trage frânghia.", { TugOfWar() }, { g, c -> TugView(g as TugOfWar, c) }),
        r("reflexe", "Duel de reflexe", "⚡", "Așteaptă culoarea verde și atinge primul. Start greșit = rundă pierdută.", { ReflexDuel() }, { g, c -> ReflexView(g as ReflexDuel, c) }),
        r("curse", "Cursa de apăsări", "🏁", "Apasă repede dar fără să supraîncălzești. Primul la finish câștigă.", { TapRace() }, { g, c -> RaceView(g as TapRace, c) })
    )
    val byId: Map<String, Entry> = all.associateBy { it.id }
    fun find(id: String): Entry? = byId[id]
    fun search(q: String): List<Entry> { val n = fold(q); return if (n.isEmpty()) all else all.filter { fold(it.name).contains(n) || fold(it.cat).contains(n) } }
    fun fold(s: String): String = java.text.Normalizer.normalize(s.lowercase(), java.text.Normalizer.Form.NFD).replace(Regex("\\p{Mn}+"), "").trim()
}
