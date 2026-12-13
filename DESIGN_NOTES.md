# North Avenue

The home screen pairs custom block lettering with a chapter pennant. The bottom ticks borrow from a football field. Brand.java draws the artwork directly in Canvas and holds the palette.

| Use | Color |
| --- | --- |
| NAVY (now the deep purple band) and GOLD | #3B1853 and #E0B034, recolored on 2026-12-12 to lean Lambda Chi purple, green and gold |
| PAPER and INK | #FFF8E5 and #051F37 |
| PURPLE, GREEN and YELLOW | #532268, #007448 and #FFCB50 |
| PANEL and SELECTED | #103953 and #174A6B |

Georgia Tech uses original cut corner letterforms. Android serif bold sets the Greek letters, system condensed bold sets the clock and page titles, and bundled Inter Medium and SemiBold handle controls and captions. No font was added.

The lettering stands in for optional official artwork. See app/assets/brand/README.md for PNG names and sizes. No official marks are bundled.

Fresh installs start on North Avenue with the date enabled. Existing wallpaper choices are respected. Under Settings > Background > Wallpaper source, choose North Avenue to keep the pennant or Built-in photos for the original glass look. All lets the picture button cycle through both.

Checked on emulator-5554 with sh dev.sh and D-pad input. The plain Java tests passed. No physical Fire TV, memory profiling, official PNG substitution, folder changes, service takeover, update installation or crash recovery tests were performed.

# Game Night, Party Mode and the idle screen

Two buttons at the top of the home screen (a die and equalizer bars) open Game Night and Party Mode. Both are also in the app list. They run as separate tasks, so Home never covers them.

## Game Night (GamesActivity, Games, Cards, BusRules, Prompts)

Everything works with the remote only: Up and Down choose a game, Left and Right choose 2 to 12 players, OK starts, Back leaves. Games: King's Cup (Ring of Fire rules), Ride the Bus, Never Have I Ever, Most Likely To (3, 2, 1, point) and Wheel of Sips. The cards are drawn in code, with the chapter's purple on the backs. The screen carries a 21 and over reminder. The prompts and rules are written for this app, not copied.

## Party Mode (PartyActivity, NowPlaying, Palette, BeatDetector, CaptureService, WledLink)

Four looks (rings, bars, album, stripes) in the cover's colors or in Tech and Lambda Chi Alpha colors. The song and cover come from the TV's media sessions, so any player works, Spotify included. That needs notification access, which `./fireframe.sh party <tv-ip>` grants over adb.

The Spotify audio analysis API is closed to new apps (November 2024), so the beat is taken from the sound itself. Android 10 and newer (Fire OS 8) give apps no access to the output mix through Visualizer, so Party Mode asks once for audio capture (MediaProjection) and reads the mix from there. A player that blocks capture will not be heard, and the status panel (OK) says so instead of faking a beat. Fire OS 7 and older answer to the Visualizer directly.

Lights: WLED over UDP realtime (DRGB, port 21324), found by mDNS or given as `./fireframe.sh party <tv-ip> <wled-ip>`. Verified against a fake receiver only.

## Idle screen (IdleActivity)

After 5 minutes with no key and no music (Settings > Idle screen: off, 2, 5, 10 or 20 minutes) a twenty minute show starts: ten scenes of two minutes, each a pure function of time. A wipe in the chapter's colors covers every change of scene, the last one included, so the loop has no seam. Any key ends it. Scenes: tilted lettering rows, pennants, sunburst crest, fireworks over a skyline, honeycomb, dot matrix scoreboard, square tunnel, ribbons, slamming letters, a warp through the marks. To check one: `adb shell am start -n com.fireframe.home/.IdleActivity --ei scene 3 --ef offset 40`.

## What was checked

On the Android TV emulator (API 30, x86) with the remote keys: every game, all four Party Mode looks, the beat counter against a 120 BPM test tone (about 2 beats a second through capture), the capture dialog, WLED packets against a fake strip, all ten idle scenes and the automatic start after 5 minutes.

Not checked: a real Fire TV, real Spotify, AirPlay (the receiver app has no 32 bit x86 build), frame rate on a Fire TV Stick, a real WLED strip, the Lambda Chi Alpha colors against the official ones.

## Party Mode visuals, 2026-12-12

Nine looks, Left and Right to change: MILKDROP (Butterchurn 2.6.7 and its preset pack, MIT, bundled in `app/assets/party`), TUNNEL, FRACTAL, SYNTHWAVE and SPECTRUM (GLSL written for FireFrame, in `app/assets/party/index.html`), then the native RINGS, BARS, ALBUM and STRIPES. All of them are driven by the audio Android captures (CaptureService), never by Spotify's API.
The WebView gets one line per frame from the FF bridge (counters, loudness, bass/mid/high, three colours, 24 spectrum bands, waveform). REW and FF on the remote delay the picture in 40 ms steps to line it up with sound that reaches the TV late (HDMI, soundbar, Bluetooth); the value is kept in the "party" preferences. The delay applies to the five WebView looks only.
Measured on the Fire TV (AFTDEC012E): 60 fps in the shader looks, 29 fps in MILKDROP at 960x540.


## Game Night, 2026-12-12

21 games, all played with the remote only. Party: King's Cup, Ride the Bus, Never Have I Ever, Most Likely To,
Wheel of Sips, Fuck the Dealer, Three Man, Perfect Ten, Time Bomb, Categories, Would You Rather, Truth or Dare,
Back to the TV, Heads or Tails. Chance (`ChanceGames.java`): Derby (horse race with bets), Roulette, Slot Machine,
Russian Roulette, Blackjack against the TV dealer, Spin the Bottle, Lucky Seven. The Aztec calendar game is not
in yet: nobody has given me its rules.

GitHub has no popular, licensed drinking game code worth copying (best repos were under 10 stars, most with no
license), so the games follow public tradition rules and all prompt text (`Prompts2.java`) is original.

Every game has a visual tutorial (`Tutorials.java`): an animated picture, two lines of text and a drawing of the
Fire TV remote with the keys that matter pulsing. It opens by itself the first time a game is started (flag
`howto2_<n>` in the "games" preferences) and again with MENU, from the list or in the middle of a game.
BACK skips it. To add a game: add it to `Games.NAMES/BLURBS/create` and give it slides in `Tutorials.slides`.


## Look of the whole app (Chrome.java), 2026-12-12

One design system, taken from gtlambdachi.org: paper, ink, chapter purple, gold and Tech gold, Graduate for
headlines, Barlow Condensed for labels, Figtree for text, ticket buttons with side notches, keycap hints, double
gold rules, hard offset shadows. Everything draws through `Chrome` (background, header, card, panel, ticket,
keycap, hints, tileFace). Fonts and logos are in `app/assets/fonts` and `app/assets/brand/site` (OFL fonts, the
chapter's own marks). Open a game directly with
`adb shell am start -S -n com.fireframe.home/.GamesActivity --ei game N [--ez tut true]`.

## Speed on the Fire TV, 2026-12-12

Measured on the AFTDEC012E (1.7 GB, 4 cores, 60 Hz) moving the focus across the dock with `dumpsys gfxinfo`.
Drawing on the CPU was never the cost (under 1 ms a frame); the GPU was, and background processes. Changes:
the ticket outline (a `Path.op`) is built once per size and reused, the static banner and the dock backdrop are
kept as hardware layers. Median frame went from 28 to 32 ms down to 17 or 18 ms (one vsync), 90th percentile
about 22 to 29 ms. The Amazon Appstore, once opened, keeps a process at 65 to 85% CPU until it is cleared
(`am kill-all`), and that alone doubled the frame time, so measure with it closed.
Nothing about Amazon's own launcher was disabled: with no home activity at all the Home key can leave the TV
without a screen to go to. Everything FireFrame turned off is listed in `debloat.txt` and `fireframe.sh undo` reverts it.


## The deck, 2026-12-12

One custom deck for every card game, drawn by `Cards.draw` (same signature as before) from the pictures in `app/assets/cards`.

Suits: spades are the Ramblin' Wreck (a 1930 sport coupe), hearts the lion with the rose from the Lambda Chi crest, diamonds the hornet, clubs the Saint Bernard. Hearts and diamonds are printed in red ink (b3262d), spades and clubs in black ink (14201b): the emblem pips, the rank, the corner suit shape and the court frame all take the suit ink, so red or black reads at a glance. The corner index is the rank in Graduate over a classic suit shape (vector paths in Cards.java), so the suit is never in doubt even before the emblems are learned.

Faces: 2 to 10 use the classic pip layout with the emblem as the pip (bottom half turned over, like a printed deck). The ace shows a detailed engraving of the emblem in a paper oval with a gold double ring. J, Q and K are double ended portraits: the top half is the picture, the bottom half the same picture turned over, in a ruled panel with an ink and gold band and paper notches behind the indices. Cards narrower than 110 (Derby horses, side cards) switch to a compact layout: big index top left and one emblem (or the top of the portrait) bottom right.

Back: purple field with aligned rows of the official cross and crescent (the path from `brand-src/lca-logo.svg`) in a soft lighter purple over fine engraved hatching, a gold double rule with corner diamonds, and a medallion with ΛΧΑ set in Graduate (Λ is the V turned over) between two gold marks. It is turned 180 degrees symmetric.

Courts: spades J mechanic squire with a big spanner, Q lady in a motoring coat with a brass horn and a checkered flag, K bearded king with goggles on the crown, a steering wheel and a gear sceptre. Hearts: lion knight with sword and rose, lioness queen with roses, lion king with sceptre and rose. Diamonds: hornet knight with rapier, hornet queen with honeycomb sceptre, hornet king with stinger sceptre. Clubs: Saint Bernard squire with lantern and rope, queen with edelweiss, king with cross sceptre and rescue barrel. All are stylised characters, not real people.

Performance: each picture comes in two or three sizes made ahead (pips 120, 64 and 36 px; aces 300 and 140; courts 400x330 and 160x132; back 400x560, 260x364 and 130x182) and `Cards` picks the smallest one that is big enough. The TV draws bitmaps with plain bilinear filtering, so a 400 px picture shrunk to 60 px shimmered; the small pip sizes are also thickened before shrinking so they print as solid ink. Each file is decoded once, on first use, and the draw path allocates nothing. If a file is missing the card falls back to the old vector suits and back. The APK grew from 3.8 MB to 6.9 MB.

Which tool made what:
* Emblems (4 bold pips, 4 ace engravings) and the 12 court portraits: Codex CLI (`codex exec`) with its built in image generation, from the prompts in `brand-src/cards/generated/prompt_*.txt`. Two rerolls: the spades ace (the first car touched the edge) and a chunkier spades pip (the side view car was too thin as a pip).
* Antigravity (Nano Banana) was tried first through `language_server.exe agentapi`; the session worked but its generate_image tool answered HTTP 500 on every attempt, so none of its output is used.
* Back, frames, indices, suit shapes and layout: drawn by hand (SVG rendered with headless Chrome for the back, Java paths and code for the rest).
* Post processing (cut out, recolour to the suit ink, crop, paper colour snapped to f5f1e6, the sizes): Python scripts in `brand-src/cards/tools` (`sh tools/build_assets.sh` rebuilds every file in `app/assets/cards` from `generated/`).

Prompts that worked: a shared style block plus one subject line per picture. For the pips and aces: "bold black linocut and wood engraving print for a premium playing card deck, one single ink colour, solid black #14201b shapes and crisp white cut lines, confident thick outer contour, heraldic and serious, completely flat pure white background, no text, no frame, no grey tones, no gradients, no 3D, no gloss". Pips add "printed as small as 20 pixels, a bold compact silhouette with only a few large white cut lines"; aces add "rich detailed engraving with fine parallel hatching and cross hatching inside, but a strong clear outer silhouette". For the courts: "half length figure from the top of the head down to the waist, cut off by a straight horizontal line like one half of a traditional double ended court card, frontal symmetrical heraldic pose, figure in the central 65 percent of the width; classic engraved court art with bold ink outlines, flat colour fills and fine parallel hatching; strict palette ink #14201b, crimson #b3262d, gold #c9a23a, purple #3c206e, cream #f5f1e6 and white; background flat cream #f5f1e6; no text, frame or indices".

Checked on the Fire TV (AFTDEC012E), screenshots in `out/tv/cards_*.png`: the back in Ride the Bus, King's Cup and Fuck the Dealer, faces of every suit at 400x560 (all aces, all 12 courts, 10, 7, 5, 3 and others), the 290x406, 250x350, 190x266 and 150x210 sizes, all 52 cards at 58x82 and 100x140 (Derby size), Derby, Blackjack, Ride the Bus and King's Cup in play. The proof sheets (`cards_proof*`) came from a temporary page in a build copy only, never in the source.

## Slot machine art, 2026-12-12

Five symbols per reel: a Greek letter that is different on each reel (Λ on the first, Χ on the second, Α on the
third, in Cardo Bold, OFL, `app/assets/fonts`), the real GT logo, a coloured Saint Bernard, Buzz and a 7. The
only way to get the top prize (10 sips) is the line ΛΧΑ across the three reels. Buzz is the official graphic
from brand.gatech.edu (background removed, trademark mark erased); the Saint Bernard is a stock PNG from
wallpapers.com. Both are for personal use only, not for distribution. Files are in `app/assets/slots`.

## Idle screen and system screensaver (2026-12-12)

- The home's "Idle screen" timer only runs while FireFrame has focus. The TV's own screensaver (Amazon photos) used to win
  because it is the system dream. `IdleDream` (a `DreamService`) now plays the same show, and the system is pointed at it with
  `settings put secure screensaver_components com.fireframe.home/.IdleDream` (also `screensaver_default_component`).
  Reapply with those two commands if a Fire OS update puts Amazon's back. Checked with the real timeout: `dumpsys dreams`
  names `IdleDream` after the TV sits idle, and any key returns to FireFrame.
- Scenes (every one a pure function of time, 120 s each, wipe between them): marquee, title (extruded GEORGIA TECH), sunburst,
  crest on a shield, fireworks over the skyline, GT logo under spotlights, tunnel, Buzz flying over a night skyline, GT and
  ΛΧΑ lockup over the drifting pattern, pennants.
- Extruded lettering is drawn once into a bitmap (`extrude` in IdleActivity). Drawing it live while the canvas scales
  re-rasterizes the glyphs every frame and dropped the title scene to about 10 fps. With bitmaps all new scenes sit at 5 ms.
- `Show` calls `Chrome.init`, because the dream can start before any other screen has created a `Ui`.

## Calendario Azteca (game 22, 2026-12-12)

- Rules copied from the house rules at caigo.mx/juegos/calendario-azteca: a row of 6 cards in the middle, the rest of the deck
  face down in three ovals (10, 16, 20 cards). The middle is worth 1 shot, the second oval 2 sips, the outer ovals 1 sip each.
  Pick any face down card, call red (LEFT) or black (RIGHT), the card turns over. Right: it stays up and the turn passes.
  Wrong: drink everything face up plus that card, those cards leave, holes in the inner rings are filled from the next ring out
  (nearest card), holes outside stay empty. With only the middle six left a miss still clears what is face up and play goes on
  with the cards that are left face down (nothing refills the middle now). The game ends when the LAST face down card of the
  middle row is missed, and whoever misses it drinks what is owed with no extra penalty. If every card of the middle row is
  guessed, the six are dealt again from the discard pile and play goes on until someone misses the last one. Our reading of
  one unclear point: if every card on the table is face up before the last round, the table is cleared with no penalty.
- `AztecLogic` is the rules with no Android classes (tests in test/ cover dealing, the cursor reaching all 52 places, penalties,
  refills, 40 random full games, and that no two cards touch and all sit inside the safe area). `AztecCalendar` is the remote
  and the table. `AztecLogic.POS` holds the normalised places, spread by arc length along each oval, the layout numbers (AX, AY,
  RX, RY, CW, CH) came from a grid search for zero overlaps. The cursor moves by screen direction to the nearest face down card.
- The table is a carved sun stone painted once into a bitmap: terracotta rim with bone coloured teeth and twenty day sign
  cartouches, a band for every oval with the colour of its worth (gold shot, turquoise 2 sips, terracotta 1 sip), a dark socket
  under every place, a sunburst behind the row. The stone is warm basalt on purpose so purple backs and cream faces both stand out.
  Measured on the Fire TV: 10 to 11 ms per frame.
- `Mexico.row` is the list entry, a tricolour flag whose cloth ripples, with the eagle and cactus seal on the green, an Aztec sun
  on the red and a stepped fret along the edges. GamesActivity redraws the list while that row is on screen so the flag moves.
- Codex was asked to design this and declined (it would not work on a drinking game). Everything here was done by hand.

## Fuck the Dealer (game 5)

Rules engine in `DealerLogic.java` (pure Java, tested), screen in `Dealer.java`, 5 tutorial slides in `Tutorials.java` (`sceneDealer`).
Rules follow the common table version: a real dealer holds the deck and peeks, the player on their left guesses (ace 1 to king 13, no suits).
Right first time the dealer drinks 4, after a higher or lower hint the dealer drinks 2, miss both and the guesser drinks the gap.
Played cards go face up in one column per value. Three players in a row missing both guesses pass the deck to the next player,
any right guess resets the count. Guessing a value whose four cards are all out costs 5 (the "dumbass rule"). The game ends when the
deck is empty, with a bar chart of who drank what. Sips are constants at the top of `DealerLogic`.

## Dealer holds the remote, and player pieces

Fuck the Dealer: the dealer keeps the remote and keys in the guesser's spoken guess. Dealer powers (DealerLogic): RAISE (UP before the first
guess, every sip in the round counts twice), DEFLECT (DOWN after a dealer win, once per deal, hands the drinks to any other player) and REVENGE
(two double misses in a row, the dealer picks who takes a shot, tallied as 3 sips). `Dealer.key` writes an `FFDealer` info line per key with the
top card, which `dealerplay.sh` style scripts use to test; it is only visible over adb.

Player pieces replace "PLAYER N" in every game: `Tokens.java` (12 names, medallion colours, drawing), images in `app/assets/tokens/t00..t11.png`.
`Games.who(n)` returns the piece name ("THE HAT"), `Games.stage` puts the piece's medallion beside the name in the header, and the Game Night
card shows the pieces that will play. The artwork is drawn in code (`tokens-draw.py`, outside the repo and copied to Alexandria at
`~/projects/firetv-assets/player-tokens/` with the 768px PNGs and a contact sheet).

## Fuck the DealerS (replaces Fuck the Dealer)
- Rules in `DealersLogic.java` (pure Java, tested), screen in `Dealers.java`, look in `Felt.java` (felt panel, pixel dollar, poker chips, menu row and card).
- One player stands with their back to the TV. The dealers (everyone else) see the card and a hint TYPE with no numbers (greater than, lower than, between), agree on one hint and shout it. They may lie.
- The remote holder keys in the bet (x1 to x3, UP and DOWN) and the guess (LEFT and RIGHT). 30 seconds per guess, in both phases; at zero the value on screen is locked in.
- Right first try: each dealer drinks 2 times the bet. Wrong: the screen says HIGHER or LOWER and the dealers must tell the truth, then one more guess: right gives each dealer 1 times the bet, wrong makes the guesser drink the gap times the bet.
- A guess at a value with all four out costs the guesser 5 more. The guesser rotates every round; the game ends when the deck is gone (52 rounds).
- Title art: `app/assets/title/dealers.png`, made by Codex from the user's own prompt. Debug log: `adb logcat -s FFDealers:I`.

## Player pieces
- `app/assets/tokens/t00..t11.png` come from a Codex sheet of 12 pewter Monopoly style pieces (`projects/tokens-codex/tokens.png`), sliced by hand. Order of the seats: hat, battleship, dog, racecar, boot, thimble, iron, wheelbarrow, horse, money bag, telephone, alarm clock.

## Smooth selection
- The game list eases each row's glow and the scroll with time based smoothing (`glow[]` and `scroll` in `GamesActivity`), `Chrome.ticket` and `Chrome.tileFace` take a 0 to 1 amount, and the dock tiles animate theirs with a `ValueAnimator`.
