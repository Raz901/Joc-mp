# DUO • Jocuri
58 de jocuri și variante pentru doi jucători pe un telefon. Interfața HTML/JS rulează local în Android WebView. Deschide assets/index.html pentru test în browser. Șahul folosește chess.js 0.10.3 (licența BSD inclusă).

Pentru compilare, din directorul părinte al checkout-ului numit repo, rulează bash repo/build.sh cu Java 21, Python 3, ecj-3.33.0.jar, dx-1.7.jar, android-4.1.1.4.jar din Maven Central, apksig-8.5.2.jar și executabilul aapt2 8.5.2-11315950 din Google Maven. Creează local duo.p12 cu alias duo și pune parola într-un fișier pass în directorul părinte. Nu include cheia sau parola în Git.

## Versiunea 1.3
58 de jocuri și variante, inclusiv Go. Mod local în doi sau contra telefonului. La prima compilare, art.sh descarcă SVG-cards 4.0.2 de David Bellot și colaboratorii proiectului htdebeer/SVG-cards (LGPL-2.1, sursă și licență în APK) și standard.svg din cm-chessboard 8.15.8 (Cburnett, Rfc1394 și shaack, CC BY-SA 3.0, https://creativecommons.org/licenses/by-sa/3.0/). Grafica este inclusă local, aplicația nu folosește internet.
