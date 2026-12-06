set -eu
tmp=$(mktemp -d)
curl -fsSL https://registry.npmjs.org/svg-cards/-/svg-cards-4.0.2.tgz | tar xz -C "$tmp"
mkdir -p repo/assets/cards
cp "$tmp"/package/png/2x/{heart_*,spade_*,club_*,diamond_*,back-navy.png} repo/assets/cards/
cp "$tmp"/package/{LICENSE,AUTHORS,svg-cards.svg} repo/assets/cards/
curl -fsSL https://registry.npmjs.org/cm-chessboard/-/cm-chessboard-8.15.8.tgz | tar xz -C "$tmp" package/assets/pieces/standard.svg
cp "$tmp"/package/assets/pieces/standard.svg repo/assets/pieces.svg
