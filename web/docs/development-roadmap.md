# Development Roadmap

Future work only. For what the app does now, see
[project-overview-pdr.md](project-overview-pdr.md) and
[codebase-summary.md](codebase-summary.md); near-term tasks are in the
repository's [TODO.md](../../TODO.md).

## Ideas

- **Undo the last mark** on the player card.
- **Export / import a card** as an image or JSON, or print it.
- **Arrow-key movement** between cells of the card.
- **Component tests** for `PlayerBoard` and `MasterPanel`, and **end-to-end
  tests** with Playwright: make a card, mark a row, see Kinh; start a round,
  draw, check the board.

## Considered, not planned

- **Multiplayer sync** between the host's device and the players' phones. It
  needs a server, which a static site does not have.
- **Languages other than Vietnamese.** The players are Vietnamese speakers.
- **Statistics or a leaderboard.** Needs a server as well.

## Out of scope

The variant is fixed to lô tô hội chợ, Tân Tân style: no other number ranges,
card sizes, or two-line and full-house wins.
