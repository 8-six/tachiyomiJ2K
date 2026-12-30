# Design review

A page to vote on mockups of Tachi before any of them is built. A round is one JSON file and its pictures, and only the
last round takes answers. The page is in Portuguese.

- `index.html`: the page.
- `build.py`: checks the rounds and builds what is published. Needs Pillow.
- `rounds.json`: the rounds, oldest first. A name is a folder here. An object, with `id` and `label`, is a round from
  before this folder existed, whose files are only in the artifact.
- `<round>/round.json`: the questions.
- `<round>/pics/`: the pictures. Git ignores them, because a round takes 7 to 8 MB: the artifact has the copy that
  lasts.
- `<round>/answers.json`: the answers, once the round is over.

## Make a round

1. Create the folder, `round.json` and `pics/`, and add the folder's name to the end of `rounds.json`.
2. Build into an empty folder, and look at it on a wide window and at 412 px:

   ```sh
   python3 docs/review/build.py build/review
   python3 -m http.server -d build/review 8080
   ```

3. Publish `build/review` as a private artifact that declares `db` and `comments`. To update it, publish over the live
   version and keep the files that the build did not make.
4. An artifact holds 512 files. The build packs the pictures of a round that is over into its `pics.json`, so remove the
   loose ones of that round from the artifact in the same update.
5. "Enviar ao Claude" sends the answers as a comment. Reply in that thread. A comment over 4000 bytes is cut: read the
   rest in the database, at `answers/<round>`.
6. Save that document as `answers.json`, with `came` added: a sentence on what the next round did with it.

A round without `pics/` in this checkout still builds. Its pictures stay as they are in the artifact, so do not remove
them.

## What a mockup keeps

J2K users know their library and their entry page, so both keep the organization of today unless the question is about
changing it.

- The screen is 1272 × 2772 px, which is 452 dp wide, with the font scale at 0.85. Show it whole.
- The page title, the search bar, the headers and the lists have the measures of the app. Take them from the code, not
  from an older mockup.
- The library grid has two columns. Covers have the language flag and no play button.
- Covers and titles are of real works. AniList has them.
- A button has one word at most.
- For the app as it is today, use the image of a test in `src/test/screenshots` instead of drawing it.
- A choice holds in the rounds after it. List it in `decided`, and do not bring back what was refused.

## round.json

```json
{
  "id": "library-1",
  "label": "Biblioteca 1",
  "title": "Biblioteca: o destaque",
  "decided": ["Categorias em fileiras"],
  "questions": [
    {
      "id": "highlight",
      "title": "Destaque",
      "ask": "O que você leu por último, em cima da grade.",
      "options": [
        {
          "id": "D1",
          "title": "Uma obra",
          "why": "Mostra o progresso sem cortar o nome",
          "but": "Só cabe uma por vez",
          "best": true,
          "parts": ["Progresso embaixo do nome"],
          "shots": [{ "name": "No topo", "pic": "d1-top" }, { "name": "Rolando", "pic": "d1-scrolled" }]
        }
      ]
    }
  ]
}
```

A question may also have:

- `kind`: `one`, the default, takes one option. `many` takes several, for things that can live together. `check` is for
  a screen already chosen, and each option gets "Aprovar", "Ajustar" or "Refazer".
- `vary`: what "Incerto" offers to vary, in place of colors, spacing, sizes, order, icons and text.
- `from`: `{"round": "library-1", "question": "highlight"}`, the earlier question that it follows.

An option needs `title`, `why` and `shots`. `now` marks the app of today and `best` the suggestion of whoever made the
round. `parts` are what can be liked or refused apart from the option. When every option of a question has the same shot
names, one row of buttons changes them all.

`pic` is the name of a file in `pics/` without the extension, or a path from the root of the repository. The build turns
PNG into WebP, and copies WebP and GIF as they are: a recording from `tools/motion/record.sh` works as a shot.

## answers.json

```json
{
  "at": 1767225600000,
  "note": "",
  "came": "O destaque ficou com duas obras.",
  "q": {
    "highlight": {
      "pick": ["D2"],
      "none": false,
      "maybe": { "D1": ["Cores"] },
      "check": {},
      "parts": { "D1": { "0": -1 } },
      "note": "Menos espaço em cima"
    }
  }
}
```

`none` is "Nenhuma, quero outra ideia": the next round brings something else, not a variation. `maybe` asks for more
variations of those options before a choice. A `check` is `ok`, `adjust` or `redo`. In `parts`, the key is the position
in the option's list, and the value is 1 for liked, -1 for not liked and 2 for unsure.
