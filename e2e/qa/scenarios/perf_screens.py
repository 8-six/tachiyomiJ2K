"""The main screens at a tall phone's size: Portuguese and dark, then English and light, then at full size."""

import sys
import time

sys.path.insert(0, "e2e/qa/frames")
sys.path.insert(0, str(__import__("pathlib").Path(__file__).parent))

import compare  # noqa: E402
from device import TRUE_SCREEN  # noqa: E402
from fixtures import NOVEL, step  # noqa: E402
from seed import seed  # noqa: E402

LIBRARY, RECENTS, BROWSE = "^(Library|Biblioteca)$", "^(Recents|Recentes)$", "^(Browse|Navegar)$"
MORE = "^(More options|Mais opções)$"
READ = "^(Start reading|Continue.*|Começar a ler|Continuar.*)$"


def run(device) -> None:
    seed(device)

    def tab(name: str) -> None:
        compare.restart(device)
        device.tap(name, wait=4)

    def details() -> None:
        tab(LIBRARY)
        device.tap(compare.BLUE, wait=5)

    def library():
        tab(LIBRARY)

    def recents():
        tab(RECENTS)

    def browse():
        tab(BROWSE)

    def folded():
        details()

    def unfolded():
        details()
        device.tap("A synthetic series", wait=3)

    def manga():
        details()
        device.tap(READ, wait=6)
        device.tap_at(0.5, 0.5, wait=2)

    def novel():
        tab(BROWSE)
        device.tap("Local source|Fonte local", wait=5)
        for _ in range(8):
            if device.find(f"^{NOVEL}($|,)"):
                break
            device.swipe(0.5, 0.75, 0.5, 0.2, wait=1)
        device.tap(f"^{NOVEL}($|,)", wait=4)
        device.tap(READ, wait=6)
        device.tap_at(0.5, 0.5, wait=2)

    def settings():
        tab(LIBRARY)
        device.tap(MORE, wait=2)
        device.tap("^(Settings|Configurações|Ajustes)$", wait=4)

    def edit():
        details()
        device.tap(MORE, wait=2)
        device.tap("^(Edit|Editar)$", wait=4)

    screens = (("library", library), ("recents", recents), ("browse", browse), ("details", folded),
               ("details-unfolded", unfolded), ("reader", manga), ("novel", novel), ("settings", settings),
               ("edit-sheet", edit))

    def film_free(prefix: str, names=None) -> None:
        for name, reach in screens:
            if names is None or name in names:
                step(device, f"{prefix}-{name}", reach)

    device.locale("pt-BR")
    film_free("pt-dark")
    device.locale("")
    device.dark(False)
    film_free("en-light")
    device.locale("pt-BR")
    device.dark(True)
    device.size(*TRUE_SCREEN)
    film_free("true", ("library", "recents", "details", "reader", "settings", "edit-sheet"))
