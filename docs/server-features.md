# Server features (optional)

Two parts of the home screen only make sense if you run your own home server. **Both are off by default**, so a plain Fire TV shows neither and never tries to reach a server.

| Feature | What it is | Needs |
| --- | --- | --- |
| Movies and download card | A Movies screen (trending, search, ask for a movie) and a card on the home screen with the download progress | A "movie bridge" HTTP service in front of Jellyseerr and Radarr. Its code is not in this repo. |
| VPN button | A shield button that switches Tailscale on and off | The Tailscale app on the TV and FireFrame's accessibility service turned on |

Everything else (home screen, games, party mode, idle show, night mode) works with no server at all.

## Turn them on

On the TV: Settings > Server features, then OK on a row to switch it.

From a computer, with adb connected to the TV (`adb connect <tv-ip>`):

```sh
adb shell am start -n com.fireframe.home/.MainActivity --es set "srv_movies=on,srv_vpn=on"
```

Use `off` to turn one back off. The same `--es set` works for every other setting.

## Movies and download card

Switching it on is not enough, the TV also needs the bridge's address and token, stored once:

```sh
adb shell am start -n com.fireframe.home/.MoviesActivity --es url bridge.example.com --es token YOUR_TOKEN
```

The bridge must answer `Authorization: Bearer <token>` on these paths: `GET /v1/activity` (what is downloading), plus the browse, search and request paths used in `MoviesApi` calls in `MoviesActivity.java`. Without a token the Movies screen shows "not connected to a server yet" and the card stays hidden.

## VPN button

Install Tailscale on the TV, sign in once, then turn on `srv_vpn`. Press the shield to switch the VPN. The app presses Tailscale's own switch through the accessibility service (Settings > Accessibility > FireFrame), behind a cover so Tailscale's screen never shows.

## For an AI assistant doing the setup

1. Build and install as in the README (`./build.sh`, then `./fireframe.sh install`, or `./fireframe.sh setup` for the guided version).
2. Leave `srv_movies` and `srv_vpn` at their default (`off`) unless the owner has a movie bridge or Tailscale.
3. Never put a token in the repo. It is stored on the TV only, by the adb command above.
4. The home theme (Lambda Chi Alpha and Georgia Tech colours, banner and card art) is the original author's chapter. Restyle it in `Brand.java`, `Chrome.java` and `app/assets/brand` if you want your own.
